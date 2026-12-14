//! 사진 목록·뷰어 규칙 — 확장자, 최신순 정렬, 이름 찾기, 목록 이동, [자동맞춤] 각도.
//!
//! Java 쪽 `PhotoNames.java`·`MyPhotoCore.java`·`PhotoCatalog.java`·`PhotoFit.java` 와 같은 규칙이다.
//!
//!   · 여는 확장자 : `jpg jpeg png gif webp bmp heic heif` (MDIR v1.0.33 과 같다)
//!   · 최신순      : 수정 시각 내림차순 → 이름(소문자) 오름차순 → 이름 → 경로
//!   · 이름 찾기   : 이름에 그 글자가 들어 있으면(대소문자 무시) 원래 순서대로
//!   · 목록 이동   : `step` 은 목록 밖으로 나가면 -1(끝에서 멈춘다), `clamp` 는 안으로 붙잡는다
//!   · 자동맞춤    : 0° 와 90° 중 화면에 더 크게 차는 쪽. 배율이 같으면 0° (괜히 돌리지 않는다)

/// 앱이 사진으로 여는 확장자 — `PhotoNames.IMAGE_EXTS` 와 같다.
pub const IMAGE_EXTS: [&str; 8] = ["jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif"];

/// 경로·이름의 확장자(점 없이, 소문자). 없으면 "".
pub fn ext_of(path_or_name: &str) -> String {
    let no_query = match path_or_name.find('?') {
        Some(i) => &path_or_name[..i],
        None => path_or_name,
    };
    let base = match no_query.rfind('/') {
        Some(i) => &no_query[i + 1..],
        None => no_query,
    };
    match base.rfind('.') {
        Some(i) if i > 0 && i + 1 < base.len() => base[i + 1..].to_lowercase(),
        _ => String::new(),
    }
}

/// 이 이름이 사진인가.
pub fn is_image(path_or_name: &str) -> bool {
    let e = ext_of(path_or_name);
    IMAGE_EXTS.iter().any(|x| *x == e)
}

/// 최신순 정렬 — 돌려주는 값은 **원래 목록의 번호**를 새 순서대로 늘어놓은 것이다.
///
/// 세 배열의 길이가 다르면 짧은 쪽에 맞춘다(빠진 값은 빈 문자열·0 으로 본다).
pub fn sort_recent(mtime: &[i64], names: &[&str], paths: &[&str]) -> Vec<usize> {
    let n = mtime.len();
    let mut idx: Vec<usize> = (0..n).collect();
    let name_at = |i: usize| -> &str { names.get(i).copied().unwrap_or("") };
    let path_at = |i: usize| -> &str { paths.get(i).copied().unwrap_or("") };
    idx.sort_by(|&a, &b| {
        let ma = mtime.get(a).copied().unwrap_or(0);
        let mb = mtime.get(b).copied().unwrap_or(0);
        if ma != mb {
            return mb.cmp(&ma); // 시각 내림차순
        }
        let na = name_at(a);
        let nb = name_at(b);
        let la = na.to_lowercase();
        let lb = nb.to_lowercase();
        la.cmp(&lb)
            .then_with(|| na.cmp(nb))
            .then_with(|| path_at(a).cmp(path_at(b)))
    });
    idx
}

/// 이름에 `query` 가 든 번호만, 원래 순서대로. 빈 검색어면 전부.
pub fn filter(names: &[&str], query: &str) -> Vec<usize> {
    let q = query.trim().to_lowercase();
    if q.is_empty() {
        return (0..names.len()).collect();
    }
    names
        .iter()
        .enumerate()
        .filter(|(_, n)| n.to_lowercase().contains(&q))
        .map(|(i, _)| i)
        .collect()
}

/// 목록에서 `delta` 칸 — 목록 밖이면 -1.
pub fn step(index: i32, count: i32, delta: i32) -> i32 {
    if count <= 0 || index < 0 {
        return -1;
    }
    let i = index + delta;
    if i < 0 || i >= count {
        -1
    } else {
        i
    }
}

/// 0 ~ count-1 로 붙잡기 (빈 목록이면 0).
pub fn clamp(index: i32, count: i32) -> i32 {
    if count <= 0 {
        return 0;
    }
    if index < 0 {
        return 0;
    }
    if index > count - 1 {
        return count - 1;
    }
    index
}

/// 사진을 `deg`(0 또는 90)로 돌렸을 때 화면에 차는 배율 — `min(vw/w, vh/h)`. 크기가 0 이면 0.
pub fn fill_scale(pw: i32, ph: i32, vw: i32, vh: i32, deg: i32) -> f64 {
    if pw <= 0 || ph <= 0 || vw <= 0 || vh <= 0 {
        return 0.0;
    }
    let side = matches!(((deg % 360) + 360) % 360, 90 | 270);
    let (w, h) = if side { (ph, pw) } else { (pw, ph) };
    let sx = vw as f64 / w as f64;
    let sy = vh as f64 / h as f64;
    if sx < sy {
        sx
    } else {
        sy
    }
}

/// 여백 없이 가장 크게 꽉 차는 각도 — 0 또는 90. 배율이 같으면 0(괜히 돌리지 않는다).
///
/// 90°·270° 는 사진의 가로·세로가 뒤바뀐 것이라 크기가 같다 → 0° 와 90° 만 따지면 된다.
/// 부동소수 오차로 같은 값이 미세하게 갈리는 것을 막으려 1e-9 만큼 여유를 둔다.
pub fn best_rotation(pw: i32, ph: i32, vw: i32, vh: i32) -> i32 {
    let f0 = fill_scale(pw, ph, vw, vh, 0);
    let f90 = fill_scale(pw, ph, vw, vh, 90);
    if f90 > f0 * (1.0 + 1e-9) {
        90
    } else {
        0
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn extensions() {
        assert!(is_image("a.jpg"));
        assert!(is_image("/storage/emulated/0/DCIM/Camera/IMG_0421.JPG"));
        assert!(is_image("b.jpeg"));
        assert!(is_image("c.png"));
        assert!(is_image("d.gif"));
        assert!(is_image("e.webp"));
        assert!(is_image("f.bmp"));
        assert!(is_image("g.heic"));
        assert!(is_image("h.heif"));
        assert!(!is_image("i.mp4"));
        assert!(!is_image("j"));
        assert!(!is_image(".jpg"));
        assert_eq!(ext_of("/a/b/c.JPG"), "jpg");
        assert_eq!(ext_of("content://media/external/images/media/42"), "");
    }

    #[test]
    fn newest_first_then_name() {
        let mtime = [100, 300, 300, 50];
        let names = ["c.jpg", "b.jpg", "a.jpg", "d.jpg"];
        let paths = ["/x/c.jpg", "/x/b.jpg", "/x/a.jpg", "/x/d.jpg"];
        // 300 두 개는 이름순(a, b), 그다음 100(c), 50(d)
        assert_eq!(sort_recent(&mtime, &names, &paths), vec![2, 1, 0, 3]);
    }

    #[test]
    fn same_name_falls_back_to_path() {
        let mtime = [10, 10];
        let names = ["a.jpg", "a.jpg"];
        let paths = ["/b/a.jpg", "/a/a.jpg"];
        assert_eq!(sort_recent(&mtime, &names, &paths), vec![1, 0]);
    }

    #[test]
    fn search_by_name() {
        let names = ["IMG_0421.jpg", "Screenshot_20261214.png", "Trip.JPG"];
        assert_eq!(filter(&names, "img"), vec![0]);
        assert_eq!(filter(&names, "jpg"), vec![0, 2]);
        assert_eq!(filter(&names, "  "), vec![0, 1, 2]);
        assert_eq!(filter(&names, "없는이름"), Vec::<usize>::new());
    }

    #[test]
    fn list_navigation() {
        assert_eq!(step(0, 3, 1), 1);
        assert_eq!(step(2, 3, 1), -1); // 끝에서 멈춘다
        assert_eq!(step(0, 3, -1), -1);
        assert_eq!(step(-1, 3, 1), -1);
        assert_eq!(step(0, 0, 1), -1);
        assert_eq!(clamp(-5, 3), 0);
        assert_eq!(clamp(9, 3), 2);
        assert_eq!(clamp(1, 3), 1);
        assert_eq!(clamp(0, 0), 0);
    }

    #[test]
    fn auto_fit_rotation() {
        // 가로 사진을 세로 화면에 — 어느 쪽이 더 큰가
        let r = best_rotation(4000, 3000, 1080, 1920);
        assert_eq!(r, 90);                       // 돌려야 세로를 채운다
        assert_eq!(best_rotation(4000, 3000, 1920, 1080), 0);
        // 정사각은 돌리지 않는다
        assert_eq!(best_rotation(1000, 1000, 1080, 1920), 0);
        // 한 쪽이라도 0 이면 판단하지 않는다
        assert_eq!(best_rotation(0, 0, 1080, 1920), 0);
        assert_eq!(fill_scale(0, 0, 1080, 1920, 0), 0.0);
    }

    #[test]
    fn fill_scale_values() {
        // 4000×3000 → 1080 폭에 맞추면 0.27
        assert!((fill_scale(4000, 3000, 2700, 4000, 0) - 0.675).abs() < 1e-9);
        // 90° 로 돌리면 3000×4000 → 2700/3000 = 0.9
        assert!((fill_scale(4000, 3000, 2700, 4000, 90) - 0.9).abs() < 1e-9);
    }
}
