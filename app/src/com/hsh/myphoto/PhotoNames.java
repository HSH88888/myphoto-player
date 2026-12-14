package com.hsh.myphoto;

/**
 * 사진 이름 규칙 — 확장자·MIME.
 *
 * 앱이 여는 확장자는 MDIR v1.0.33 의 `GalleryNav.IMAGE_EXTS`·`gallery.rs` 와 같다:
 * `jpg jpeg png gif webp bmp heic heif`. 그 밖의 파일은 목록에 넣지 않고, 다른 앱이 그런 파일을
 * 넘겨 주면 "열 수 없는 형식" 안내를 띄운 뒤 [다른 앱으로 열기] 를 권한다.
 *
 * 안드로이드에 기대지 않는 순수 자바(JVM 시험 `PhotoCatalogTest`).
 */
final class PhotoNames {

    /** 앱이 사진으로 여는 확장자. */
    static final String[] IMAGE_EXTS = {
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif",
    };

    private PhotoNames() {
    }

    /** 경로·이름의 확장자(점 없이, 소문자). 없거나 `.bashrc` 처럼 점으로 시작하면 "". */
    static String extOf(String pathOrName) {
        if (pathOrName == null) return "";
        String base = pathOrName;
        int q = base.indexOf('?');
        if (q >= 0) base = base.substring(0, q);
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        if (dot <= 0 || dot + 1 >= base.length()) return "";
        return base.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
    }

    /** 이 이름이 사진인가. */
    static boolean isImage(String pathOrName) {
        String e = extOf(pathOrName);
        if (e.isEmpty()) return false;
        for (String x : IMAGE_EXTS) {
            if (x.equals(e)) return true;
        }
        return false;
    }

    /** 확장자 → MIME. 모르면 `image/*` (목록의 사진은 모두 여는 대상이다). */
    static String mimeOf(String pathOrName) {
        switch (extOf(pathOrName)) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "bmp":
                return "image/bmp";
            case "heic":
                return "image/heic";
            case "heif":
                return "image/heif";
            default:
                return "image/*";
        }
    }

    /** 목록에 걸러 낼 확장자 목록 — 이름 찾기 안내에 쓴다. */
    static String extList() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < IMAGE_EXTS.length; i++) {
            if (i > 0) b.append(' ');
            b.append(IMAGE_EXTS[i]);
        }
        return b.toString();
    }
}
