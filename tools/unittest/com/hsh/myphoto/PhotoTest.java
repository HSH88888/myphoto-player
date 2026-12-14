package com.hsh.myphoto;

/**
 * {@link Photo}·{@link PhotoNames} 단위 시험 — 이름·폴더·확장자·해상도 글자.
 */
public class PhotoTest {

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
        System.out.println("[Photo — 이름·폴더·해상도]");
        Photo a = new Photo("content://media/external/images/media/42",
                "/storage/emulated/0/DCIM/Camera/IMG_20261214.jpg",
                null, 1024, 1765800000L, 4000, 3000);
        eq("이름은 경로에서", "IMG_20261214.jpg", a.name);
        eq("폴더", "/storage/emulated/0/DCIM/Camera", a.folder());
        eq("폴더 이름", "Camera", a.folderName());
        eq("확장자", "jpg", a.ext());
        eq("해상도 있음", true, a.hasSize());
        eq("해상도 글자", "4000 × 3000", a.sizeLabel());

        Photo noPath = new Photo("content://media/external/images/media/7", "", "a.png", 10, 20, 0, 0);
        eq("경로를 모르면 폴더 없음", "", noPath.folder());
        eq("경로를 모르면 폴더 이름 없음", "", noPath.folderName());
        eq("크기를 모르면 해상도 없음", false, noPath.hasSize());
        eq("크기를 모르면 해상도 글자 빈 값", "", noPath.sizeLabel());

        Photo file = new Photo("/storage/emulated/0/Download/x.JPEG", "", null, 0, 0, 800, 600);
        eq("파일 경로 이름", "x.JPEG", file.name);
        eq("대문자 확장자", "jpeg", file.ext());
        eq("파일 폴더", "/storage/emulated/0/Download", file.folder());

        eq("이름: 뒤 슬래시는 뗀다", "b", Photo.nameOf("/a/b/"));
        eq("이름: 질의 문자열 제거", "c.jpg", Photo.nameOf("/a/b/c.jpg?x=1"));
        eq("이름: 빈 값", "", Photo.nameOf(null));

        System.out.println("[PhotoNames — 확장자·MIME]");
        eq("jpg", true, PhotoNames.isImage("a.jpg"));
        eq("JPG 대문자", true, PhotoNames.isImage("/s/DCIM/IMG.JPG"));
        eq("jpeg", true, PhotoNames.isImage("b.jpeg"));
        eq("png", true, PhotoNames.isImage("c.png"));
        eq("gif", true, PhotoNames.isImage("d.gif"));
        eq("webp", true, PhotoNames.isImage("e.webp"));
        eq("bmp", true, PhotoNames.isImage("f.bmp"));
        eq("heic", true, PhotoNames.isImage("g.heic"));
        eq("heif", true, PhotoNames.isImage("h.heif"));
        eq("mp4 는 사진이 아니다", false, PhotoNames.isImage("i.mp4"));
        eq("확장자 없음", false, PhotoNames.isImage("j"));
        eq("점으로 시작", false, PhotoNames.isImage(".jpg"));
        eq("content 주소", "", PhotoNames.extOf("content://media/external/images/media/42"));
        eq("MIME jpg", "image/jpeg", PhotoNames.mimeOf("a.JPG"));
        eq("MIME png", "image/png", PhotoNames.mimeOf("a.png"));
        eq("MIME heic", "image/heic", PhotoNames.mimeOf("a.heic"));
        eq("MIME 모름", "image/*", PhotoNames.mimeOf("a.xyz"));
        eq("확장자 목록", "jpg jpeg png gif webp bmp heic heif", PhotoNames.extList());

        System.out.println();
        System.out.println("PhotoTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
