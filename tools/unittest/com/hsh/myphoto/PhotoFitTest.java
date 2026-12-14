package com.hsh.myphoto;

/**
 * {@link PhotoFit} 단위 시험 — 회전·맞춤·확대·이동 한계·**양 끝 20% 탭 구역**·자동맞춤 각도.
 */
public class PhotoFitTest {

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

    static void near(String name, double want, double got) {
        if (Math.abs(want - got) < 0.001) {
            pass++;
            System.out.println("  OK   " + name);
        } else {
            fail++;
            System.out.println("  FAIL " + name + "  want=" + want + " got=" + got);
        }
    }

    public static void main(String[] args) {
        System.out.println("[회전]");
        eq("정렬 0", 0, PhotoFit.norm(0));
        eq("정렬 90", 90, PhotoFit.norm(90));
        eq("정렬 450", 90, PhotoFit.norm(450));
        eq("음수는 270", 270, PhotoFit.norm(-90));
        eq("다음 0→90", 90, PhotoFit.next(0));
        eq("다음 90→180", 180, PhotoFit.next(90));
        eq("다음 270→0", 0, PhotoFit.next(270));
        eq("90° 는 가로세로 뒤바뀜", true, PhotoFit.sideways(90));
        eq("270° 도 뒤바뀜", true, PhotoFit.sideways(270));
        eq("180° 는 그대로", false, PhotoFit.sideways(180));
        eq("단추 글자", "회전하기", PhotoFit.rotateBtn());
        eq("각도 글자", "회전 90°", PhotoFit.label(90));

        System.out.println("[맞춤]");
        near("가로 사진을 가로 화면에", 0.25, PhotoFit.fit(4000, 3000, 1000, 1000, 0));
        near("90° 돌리면 세로가 기준", 0.3333, PhotoFit.fit(4000, 3000, 1000, 2000, 90));
        near("크기 0 이면 0", 0.0, PhotoFit.fit(0, 0, 1000, 1000, 0));
        float[] d0 = PhotoFit.drawn(4000, 3000, 0.25f, 0);
        near("그려지는 가로", 1000.0, d0[0]);
        near("그려지는 세로", 750.0, d0[1]);
        float[] d90 = PhotoFit.drawn(4000, 3000, 0.25f, 90);
        near("90° 그려지는 가로", 750.0, d90[0]);
        near("90° 그려지는 세로", 1000.0, d90[1]);

        System.out.println("[이동 한계]");
        float[] pan = PhotoFit.clampPan(5000f, 5000f, 2000f, 1000f, 1000f, 1000f);
        near("가로 한계", 500.0, pan[0]);
        near("세로는 여백 없음", 0.0, pan[1]);
        float[] pan2 = PhotoFit.clampPan(-100f, 0f, 500f, 500f, 1000f, 1000f);
        near("작은 사진은 가운데", 0.0, pan2[0]);

        System.out.println("[양 끝 20% 탭 — 가운데 60% 는 바 토글]");
        float left = 0f, width = 1000f;
        eq("왼쪽 끝 10% 는 이전", -1, PhotoFit.edgeZone(100f, left, width));
        eq("왼쪽 19% 는 이전", -1, PhotoFit.edgeZone(190f, left, width));
        eq("20% 경계는 가운데", 0, PhotoFit.edgeZone(200f, left, width));
        eq("가운데 50% 는 바 토글", 0, PhotoFit.edgeZone(500f, left, width));
        eq("80% 경계는 가운데", 0, PhotoFit.edgeZone(800f, left, width));
        eq("오른쪽 81% 는 다음", 1, PhotoFit.edgeZone(810f, left, width));
        eq("오른쪽 끝 95% 는 다음", 1, PhotoFit.edgeZone(950f, left, width));
        eq("좁은 영역도 같은 비율", -1, PhotoFit.edgeZone(10f, 0f, 100f));
        eq("폭이 0 이면 가운데", 0, PhotoFit.edgeZone(10f, 0f, 0f));
        eq("구역 글자(이전)", "이전", PhotoFit.edgeLabel(-1));
        eq("구역 글자(가운데)", "가운데(바)", PhotoFit.edgeLabel(0));
        eq("구역 글자(다음)", "다음", PhotoFit.edgeLabel(1));

        System.out.println("[자동맞춤 — Rust 와 같은 규칙의 대체 계산]");
        eq("가로 사진·세로 화면 → 90°", 90, PhotoFit.bestDegrees(4000, 3000, 1080, 1920));
        eq("가로 사진·가로 화면 → 0°", 0, PhotoFit.bestDegrees(4000, 3000, 1920, 1080));
        eq("정사각 → 0°", 0, PhotoFit.bestDegrees(1000, 1000, 1080, 1920));
        eq("크기 0 → 0°", 0, PhotoFit.bestDegrees(0, 0, 1080, 1920));
        near("fill 0°", 0.675, PhotoFit.fill(4000, 3000, 2700, 4000, 0));
        near("fill 90°", 0.9, PhotoFit.fill(4000, 3000, 2700, 4000, 90));

        System.out.println("[자르지 않는 맞춤]");
        near("contain 0°", 0.675, PhotoFit.contain(4000, 3000, 2700, 4000, 0));
        eq("contain 각도", 90, PhotoFit.bestContainDegrees(4000, 3000, 1080, 1920));
        int[] sz = PhotoFit.containSize(4000, 3000, 1080, 1920, 90);
        eq("contain 크기 가로", 1080, sz[0]);
        eq("contain 크기 세로", 1440, sz[1]);

        System.out.println("[단추·배율 글자]");
        eq("고정 꺼짐", "고정", PhotoFit.lockLabel(false));
        eq("고정 켜짐", "고정 ON", PhotoFit.lockLabel(true));
        eq("자동맞춤 꺼짐", "자동맞춤", PhotoFit.autoFitLabel(false));
        eq("자동맞춤 켜짐", "자동맞춤 ON", PhotoFit.autoFitLabel(true));
        eq("배율", "확대 2.5×", PhotoFit.zoomLabel(2.5f, 1f));

        System.out.println();
        System.out.println("PhotoFitTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
