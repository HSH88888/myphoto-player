package com.hsh.myphoto;

import java.util.Arrays;

/**
 * {@link MyPhotoCore} 자바 폴백 시험 — Rust(`myphoto-core`)와 같은 값을 내는지 본다.
 *
 * `-Dmyphoto.engine=java` 로 강제해 라이브러리가 있어도 자바 쪽 계산을 검사한다
 * (Rust 쪽 값은 `cargo test` 와 `tools/jnitest` 가 확인한다).
 */
public class PhotoCoreTest {

    static int pass = 0, fail = 0;

    static void eq(String name, Object want, Object got) {
        boolean ok = want == null ? got == null : want.equals(got);
        if (ok) {
            pass++;
            System.out.println("  OK   " + name);
        } else {
            fail++;
            System.out.println("  FAIL " + name + "  want=" + want + " got=" + got);
        }
    }

    public static void main(String[] args) {
        System.setProperty("myphoto.engine", "java");

        System.out.println("[엔진]");
        eq("자바 폴백", false, MyPhotoCore.nativeReady());
        eq("엔진 이름", "myphoto-core 1.0.0 (Java)", MyPhotoCore.engineLabel());

        System.out.println("[정렬]");
        long[] mt = {100, 300, 300, 50};
        String[] names = {"c.jpg", "b.jpg", "a.jpg", "d.jpg"};
        String[] paths = {"/x/c.jpg", "/x/b.jpg", "/x/a.jpg", "/x/d.jpg"};
        eq("최신순 + 이름순", "[2, 1, 0, 3]",
                Arrays.toString(MyPhotoCore.sortRecentOrder(mt, names, paths)));
        eq("같은 이름은 경로순", "[1, 0]", Arrays.toString(MyPhotoCore.sortRecentOrder(
                new long[]{10, 10}, new String[]{"a.jpg", "a.jpg"},
                new String[]{"/b/a.jpg", "/a/a.jpg"})));
        eq("빈 목록", "[]", Arrays.toString(MyPhotoCore.sortRecentOrder(new long[0], new String[0], new String[0])));

        System.out.println("[찾기]");
        String[] pool = {"IMG_0421.jpg", "Screenshot_20261214.png", "Trip.JPG"};
        eq("img", "[0]", Arrays.toString(MyPhotoCore.filterOrder(pool, "img")));
        eq("jpg", "[0, 2]", Arrays.toString(MyPhotoCore.filterOrder(pool, "jpg")));
        eq("빈 검색어", "[0, 1, 2]", Arrays.toString(MyPhotoCore.filterOrder(pool, "  ")));
        eq("없는 이름", "[]", Arrays.toString(MyPhotoCore.filterOrder(pool, "없는이름")));

        System.out.println("[이동]");
        eq("다음", 1, MyPhotoCore.step(0, 3, 1));
        eq("끝에서 멈춤", -1, MyPhotoCore.step(2, 3, 1));
        eq("처음에서 이전 없음", -1, MyPhotoCore.step(0, 3, -1));
        eq("빈 목록", -1, MyPhotoCore.step(0, 0, 1));
        eq("clamp 위", 2, MyPhotoCore.clamp(9, 3));
        eq("clamp 아래", 0, MyPhotoCore.clamp(-5, 3));
        eq("clamp 그대로", 1, MyPhotoCore.clamp(1, 3));

        System.out.println("[자동맞춤 각도]");
        eq("가로 사진 → 세로 화면은 90°", 90, MyPhotoCore.bestRotation(4000, 3000, 1080, 1920));
        eq("가로 사진 → 가로 화면은 0°", 0, MyPhotoCore.bestRotation(4000, 3000, 1920, 1080));
        eq("정사각은 0°", 0, MyPhotoCore.bestRotation(1000, 1000, 1080, 1920));
        eq("크기 0 이면 0°", 0, MyPhotoCore.bestRotation(0, 0, 1080, 1920));
        eq("fill 0°", "0.675", String.format(java.util.Locale.US, "%.3f",
                MyPhotoCore.fillScale(4000, 3000, 2700, 4000, 0)));
        eq("fill 90°", "0.900", String.format(java.util.Locale.US, "%.3f",
                MyPhotoCore.fillScale(4000, 3000, 2700, 4000, 90)));

        System.out.println("[글자]");
        eq("크기", "1.4M", MyPhotoCore.size(1468006));
        eq("순번", "3 / 12", MyPhotoCore.count(2, 12));
        eq("백분율", "50%", MyPhotoCore.percent(0.5f));
        eq("배율", "확대 2.5×", MyPhotoCore.zoom(2.5f, 1f));

        System.out.println();
        System.out.println("PhotoCoreTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
