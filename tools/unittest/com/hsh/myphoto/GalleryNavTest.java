package com.hsh.myphoto;

/**
 * {@link GalleryNav} 단위 시험 — 장 넘기기 경계·위치 글자·스와이프 임계값·맞춤 판정.
 */
public class GalleryNavTest {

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
        System.out.println("[장 넘기기]");
        eq("다음", 1, GalleryNav.next(0, 3));
        eq("마지막에서 멈춤", -1, GalleryNav.next(2, 3));
        eq("이전", 1, GalleryNav.prev(2, 3));
        eq("첫 장에서 멈춤", -1, GalleryNav.prev(0, 3));
        eq("빈 목록", -1, GalleryNav.next(0, 0));
        eq("clamp 위", 2, GalleryNav.clamp(9, 3));
        eq("clamp 아래", 0, GalleryNav.clamp(-4, 3));
        eq("clamp 그대로", 1, GalleryNav.clamp(1, 3));
        eq("빈 목록 clamp", 0, GalleryNav.clamp(5, 0));

        System.out.println("[위치 글자]");
        eq("1 / 12", "1 / 12", GalleryNav.label(0, 12));
        eq("12 / 12", "12 / 12", GalleryNav.label(11, 12));
        eq("빈 목록", "0 / 0", GalleryNav.label(0, 0));
        eq("넘는 번호는 붙잡는다", "3 / 3", GalleryNav.label(9, 3));

        System.out.println("[스와이프]");
        eq("왼쪽으로 크게 밀면 다음", 1, GalleryNav.swipeStep(-200f, 1000, 0f));
        eq("오른쪽으로 크게 밀면 이전", -1, GalleryNav.swipeStep(200f, 1000, 0f));
        eq("조금 밀면 그대로", 0, GalleryNav.swipeStep(50f, 1000, 0f));
        eq("빠르게 튕기면 넘어간다", 1, GalleryNav.swipeStep(-10f, 1000, -900f));
        eq("반대로 빠르게 튕기면 이전", -1, GalleryNav.swipeStep(10f, 1000, 900f));
        eq("폭이 0", 0, GalleryNav.swipeStep(-500f, 0, -2000f));

        System.out.println("[맞춤 판정]");
        eq("맞춤이면 참", true, GalleryNav.atFit(0.25f, 0.25f));
        eq("살짝 커도 맞춤", true, GalleryNav.atFit(0.253f, 0.25f));
        eq("확대하면 거짓", false, GalleryNav.atFit(0.5f, 0.25f));
        eq("맞춤을 모르면 참", true, GalleryNav.atFit(1f, 0f));

        System.out.println("[사진 확장자]");
        eq("jpg", true, GalleryNav.isImage("a.jpg"));
        eq("경로에서도", true, GalleryNav.isImage("/s/DCIM/IMG.JPG"));
        eq("heic", true, GalleryNav.isImage("a.heic"));
        eq("동영상은 아니다", false, GalleryNav.isImage("a.mp4"));
        eq("확장자 없음", false, GalleryNav.isImage("a"));

        System.out.println();
        System.out.println("GalleryNavTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
