package com.hsh.myphoto;

/**
 * 사진 한 장 — 목록에 보여 주고 뷰어에 넘기는 데 필요한 것만 담는다.
 *
 *  · {@link #uri}  여는 데 쓰는 주소. MediaStore 에서 얻은 `content://media/external/images/media/123` 이거나,
 *    다른 앱이 파일 경로로 넘겨 준 `/storage/…/a.jpg` 다. `PhotoViewer` 가 이 값으로 그림을 읽는다.
 *  · {@link #path} 목록 정렬·폴더 묶기·이름에 쓰는 실제 파일 경로(모르면 "") — EXIF 를 읽을 때도 쓴다.
 *  · {@link #width}·{@link #height} 그림 크기(px). MediaStore 가 알려 주고, 모르면 0 —
 *    목록에는 `1440 × 1440` 처럼, 뷰어 정보 줄에는 읽은 그림 크기로 보여 준다.
 *  · {@link #mtime} 은 유닉스 초(MediaStore `DATE_MODIFIED`).
 *
 * 안드로이드에 기대지 않는 순수 자바라 JVM 단위 시험(`PhotoTest`·`PhotoCatalogTest`)이 그대로 만든다.
 */
final class Photo {

    /** 여는 주소 — `content://…` 또는 `/storage/…`. 비어 있으면 열 수 없다. */
    final String uri;
    /** 실제 파일 경로 — 모르면 "". */
    final String path;
    /** 보여 줄 이름 (`IMG_0421.jpg`). */
    final String name;
    /** 바이트. 모르면 0. */
    final long size;
    /** 유닉스 초. 모르면 0. */
    final long mtime;
    /** 그림 가로(px). 모르면 0. */
    final int width;
    /** 그림 세로(px). 모르면 0. */
    final int height;

    Photo(String uri, String path, String name, long size, long mtime, int width, int height) {
        this.uri = uri == null ? "" : uri;
        this.path = path == null ? "" : path;
        String p = this.path.isEmpty() ? this.uri : this.path;
        this.name = (name == null || name.isEmpty()) ? nameOf(p) : name;
        this.size = size < 0 ? 0 : size;
        this.mtime = mtime < 0 ? 0 : mtime;
        this.width = width < 0 ? 0 : width;
        this.height = height < 0 ? 0 : height;
    }

    /** 크기를 모르는 옛 호출 — 시험·대체용. */
    Photo(String uri, String path, String name, long size, long mtime) {
        this(uri, path, name, size, mtime, 0, 0);
    }

    /** 이 사진을 폴더로 묶을 때 쓰는 부모 경로 — 경로를 모르면 "". */
    String folder() {
        String p = path.isEmpty() ? uri : path;
        if (p.startsWith("content://")) return "";
        int end = p.length();
        while (end > 0 && p.charAt(end - 1) == '/') end--;
        int slash = p.lastIndexOf('/', end - 1);
        if (slash <= 0) return "";
        return p.substring(0, slash);
    }

    /** 폴더 이름 (`/storage/…/DCIM/Camera` → `Camera`). */
    String folderName() {
        String f = folder();
        if (f.isEmpty()) return "";
        int slash = f.lastIndexOf('/');
        String n = slash < 0 ? f : f.substring(slash + 1);
        return n.isEmpty() ? f : n;
    }

    /** 확장자(점 없이 소문자). */
    String ext() {
        return PhotoNames.extOf(name.isEmpty() ? uri : name);
    }

    /** 그림 크기를 아는가. */
    boolean hasSize() {
        return width > 0 && height > 0;
    }

    /** `1440 × 1440` — 크기를 모르면 "". */
    String sizeLabel() {
        if (!hasSize()) return "";
        return width + " × " + height;
    }

    /** 경로의 마지막 이름 — `/a/b/c.jpg` → `c.jpg`. */
    static String nameOf(String pathOrUri) {
        if (pathOrUri == null) return "";
        String p = pathOrUri;
        int q = p.indexOf('?');
        if (q >= 0) p = p.substring(0, q);
        int end = p.length();
        while (end > 0 && p.charAt(end - 1) == '/') end--;
        int slash = p.lastIndexOf('/', end - 1);
        return end <= 0 ? "" : p.substring(slash + 1, end);
    }

    @Override
    public String toString() {
        return name + " (" + uri + ")";
    }
}
