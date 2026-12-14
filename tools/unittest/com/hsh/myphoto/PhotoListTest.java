package com.hsh.myphoto;

/**
 * {@link PhotoList} 단위 시험 — 줄 자리·스크롤·손가락이 짚은 줄·정사각 썸네일 자르기.
 */
public class PhotoListTest {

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
        float dp = 2.75f;     // 1080p 폰의 밀도

        System.out.println("[줄 자리]");
        near("한 줄 높이", PhotoList.ROW_DP * dp, PhotoList.rowHeight(dp));
        near("3번째 줄 위", 3 * PhotoList.ROW_DP * dp, PhotoList.rowTop(3, dp));
        near("목록 전체 높이", 5 * PhotoList.ROW_DP * dp, PhotoList.totalHeight(5, dp));
        near("썸네일 왼쪽", PhotoList.PAD_DP * dp, PhotoList.thumbLeft(dp));
        near("썸네일 위", (PhotoList.ROW_DP - PhotoList.THUMB_DP) / 2f * dp, PhotoList.thumbTop(dp));
        eq("썸네일은 정사각", PhotoList.THUMB_W_DP, PhotoList.THUMB_H_DP);

        System.out.println("[손가락이 짚은 줄]");
        eq("첫 줄", 0, PhotoList.indexAt(1f, 0f, 5, dp));
        eq("둘째 줄", 1, PhotoList.indexAt(PhotoList.rowHeight(dp) + 1f, 0f, 5, dp));
        eq("스크롤 반영", 2, PhotoList.indexAt(1f, PhotoList.rowHeight(dp) * 2f, 5, dp));
        eq("목록 밖", -1, PhotoList.indexAt(PhotoList.totalHeight(5, dp) + 10f, 0f, 5, dp));
        eq("빈 목록", -1, PhotoList.indexAt(5f, 0f, 0, dp));

        System.out.println("[스크롤]");
        near("짧은 목록은 안 밀림", 0f, PhotoList.maxScroll(100f, 500f));
        near("넘치는 만큼", 300f, PhotoList.maxScroll(800f, 500f));
        near("위로 넘김 막기", 0f, PhotoList.clampScroll(-50f, 800f, 500f));
        near("아래로 넘김 막기", 300f, PhotoList.clampScroll(900f, 800f, 500f));
        near("그대로", 120f, PhotoList.clampScroll(120f, 800f, 500f));

        System.out.println("[보이는 줄]");
        eq("첫 보이는 줄", 0, PhotoList.firstVisible(0f, 100, dp));
        eq("스크롤 뒤 첫 줄", 2, PhotoList.firstVisible(PhotoList.rowHeight(dp) * 2f + 1f, 100, dp));
        eq("마지막 걸치는 줄", 10, PhotoList.lastVisible(0f, PhotoList.rowHeight(dp) * 10f, 100, dp));
        eq("끝을 넘지 않는다", 9, PhotoList.lastVisible(PhotoList.totalHeight(10, dp), 500f, 10, dp));

        System.out.println("[정사각 썸네일 자르기]");
        eq("정사각", "0,0,500,500", join(PhotoList.centerCrop(500, 500)));
        eq("가로로 긴 사진은 좌우를 자른다", "500,0,1500,1000", join(PhotoList.centerCrop(2000, 1000)));
        eq("세로로 긴 사진은 위아래를 자른다", "0,500,1000,1500", join(PhotoList.centerCrop(1000, 2000)));
        eq("크기 0", "0,0,0,0", join(PhotoList.centerCrop(0, 0)));

        System.out.println("[한 줄 둘째 칸]");
        eq("해상도·크기·날짜", true,
                PhotoList.metaOf(new Photo("content://x", "/a/b.jpg", "b.jpg", 1024, 1765800000L, 800, 600))
                        .startsWith("800 × 600 · 1K · "));
        eq("크기를 모르면 날짜만", true,
                PhotoList.metaOf(new Photo("content://x", "/a/b.jpg", "b.jpg", 0, 0, 0, 0)).isEmpty());

        System.out.println();
        System.out.println("PhotoListTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }

    static String join(int[] a) {
        return a[0] + "," + a[1] + "," + a[2] + "," + a[3];
    }
}
