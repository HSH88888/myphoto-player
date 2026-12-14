package com.hsh.myphoto;

/**
 * {@link PhotoBars} 단위 시험 — 사진 뷰어 아래 **두 줄** 단추 바의 자리.
 *
 * 검사하는 것: 11칸이 모두 나오는가 · 칸이 서로 겹치지 않는가 · 바 밖으로 나가지 않는가 ·
 * [◀]·[▶] 가 최소 폭(22dp)을 지키는가 · 긴 글자 칸이 넓은가 · 바 높이가 두 줄 + 안내 한 줄인가.
 */
public class PhotoBarsTest {

    static int pass = 0, fail = 0;

    static void ok(String name, boolean cond) {
        if (cond) {
            pass++;
            System.out.println("  OK   " + name);
        } else {
            fail++;
            System.out.println("  FAIL " + name);
        }
    }

    static void eq(String name, Object want, Object got) {
        ok(name + " (want=" + want + " got=" + got + ")", want == null ? got == null : want.equals(got));
    }

    static void near(String name, double want, double got) {
        ok(name + " (want=" + want + " got=" + got + ")", Math.abs(want - got) < 0.001);
    }

    public static void main(String[] args) {
        float dp = 2.75f;
        float left = 0f;
        float top = 1000f;
        float width = 1080f;

        System.out.println("[바 높이]");
        near("두 줄 + 안내", (44f * 2 + 4f + 14f) * dp, PhotoBars.footH(dp));

        System.out.println("[칸 수·자리]");
        float[][] s = PhotoBars.slots(left, top, width, dp);
        eq("칸 수", 11, s.length);
        for (int i = 0; i < s.length; i++) {
            ok("칸 " + i + " 크기가 양수", s[i][2] > 0f && s[i][3] > 0f);
        }

        System.out.println("[1줄 — 이전 / 위치 / 다음]");
        ok("이전이 가장 왼쪽", s[PhotoBars.PREV][0] >= left);
        ok("이전 → 위치 → 다음 순서",
                s[PhotoBars.PREV][0] + s[PhotoBars.PREV][2] <= s[PhotoBars.PAGE][0] + 0.001f
                        && s[PhotoBars.PAGE][0] + s[PhotoBars.PAGE][2] <= s[PhotoBars.NEXT][0] + 0.001f);
        ok("1줄은 위쪽", s[PhotoBars.PREV][1] == top && s[PhotoBars.NEXT][1] == top);
        ok("위치 칸이 가장 넓다", s[PhotoBars.PAGE][2] > s[PhotoBars.PREV][2]
                && s[PhotoBars.PAGE][2] > s[PhotoBars.NEXT][2]);
        ok("위치 칸은 `2906 / 2906` 이 들어갈 만큼 넓다", s[PhotoBars.PAGE][2] > 70f * dp);
        ok("바 안에서 끝난다", s[PhotoBars.NEXT][0] + s[PhotoBars.NEXT][2] <= left + width + 0.001f);

        System.out.println("[2줄 — 여덟 칸]");
        for (int i = PhotoBars.ROTATE; i < PhotoBars.ROTATE + PhotoBars.ROW2_COUNT; i++) {
            ok("2줄 칸 " + i + " 은 1줄 아래", s[i][1] > top + 44f * dp);
        }
        ok("2줄도 바 안에서 끝난다",
                s[PhotoBars.CLOSE][0] + s[PhotoBars.CLOSE][2] <= left + width + 0.001f);
        // 겹침 없음 — 2줄 여덟 칸
        boolean noOverlap = true;
        for (int i = PhotoBars.ROTATE; i < PhotoBars.CLOSE; i++) {
            if (s[i][0] + s[i][2] > s[i + 1][0] + 0.001f) noOverlap = false;
        }
        ok("2줄 칸이 겹치지 않는다", noOverlap);
        // 겹침 없음 — 1줄 세 칸
        ok("1줄 칸이 겹치지 않는다",
                s[PhotoBars.PREV][0] + s[PhotoBars.PREV][2] <= s[PhotoBars.PAGE][0] + 0.001f
                        && s[PhotoBars.PAGE][0] + s[PhotoBars.PAGE][2] <= s[PhotoBars.NEXT][0] + 0.001f);

        System.out.println("[◀] [▶] 최소 폭]");
        ok("[◀] 는 22dp 이상", s[PhotoBars.AUTO_MINUS][2] >= PhotoBars.ARROW_MIN_DP * dp - 0.001f);
        ok("[▶] 는 22dp 이상", s[PhotoBars.AUTO_PLUS][2] >= PhotoBars.ARROW_MIN_DP * dp - 0.001f);
        ok("화살표는 글자 칸보다 좁다", s[PhotoBars.AUTO_MINUS][2] < s[PhotoBars.AUTO][2]);

        System.out.println("[글자 길이에 따른 폭]");
        float[] longLabel = PhotoBars.row2Weights(new String[]{
                "회전하기", "고정 ON", "자동맞춤 ON", "\u25C0", "자동 넘김 30초", "\u25B6", "전체", "종료"});
        float sum = 0f;
        for (float w : longLabel) sum += w;
        near("비율 합은 1", 1.0, sum);
        ok("`자동 넘김 30초` 가 `전체` 보다 넓다", longLabel[4] > longLabel[6]);
        ok("`고정 ON` 이 `고정` 보다 넓다",
                longLabel[1] > PhotoBars.row2Weights(
                        new String[]{"회전하기", "고정", "자동맞춤", "\u25C0", "자동 넘김", "\u25B6", "전체", "종료"})[1]);

        System.out.println("[글자 폭 세기]");
        near("한글 1em", 2f, PhotoBars.emWidth("사진"));
        near("영문 0.6em", 0.6f, PhotoBars.emWidth("a"));
        near("빈칸 0.5em", 0.5f, PhotoBars.emWidth(" "));
        eq("빈 글자", 0f, PhotoBars.emWidth(null));

        System.out.println("[좁은 화면(접은 폴드 374dp)]");
        float narrow = 374f * dp;
        float[][] n2 = PhotoBars.slots(0f, 0f, narrow, dp,
                new String[]{"회전하기", "고정 ON", "자동맞춤 ON", "\u25C0", "자동 넘김 30초", "\u25B6", "전체", "종료"});
        ok("좁아도 바 안에서 끝난다", n2[PhotoBars.CLOSE][0] + n2[PhotoBars.CLOSE][2] <= narrow + 0.001f);
        boolean narrowOk = true;
        for (int i = PhotoBars.ROTATE; i < PhotoBars.CLOSE; i++) {
            if (n2[i][0] + n2[i][2] > n2[i + 1][0] + 0.001f) narrowOk = false;
            if (n2[i][2] <= 0f) narrowOk = false;
        }
        ok("좁아도 겹치지 않고 모두 양수", narrowOk);

        System.out.println();
        System.out.println("PhotoBarsTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
