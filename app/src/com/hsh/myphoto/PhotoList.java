package com.hsh.myphoto;

/**
 * 목록 한 줄의 자리 계산 (순수 자바) — 직접-그림 목록이 쓴다.
 *
 *   ┌──────────────────────────────────────────────┐
 *   │ ┌──────┐  IMG_20261214_210355.jpg           │  ← 이름 (흰색/노랑)
 *   │ │ 썸네일│  1440 × 1440 · 2.4M · 12-14 21:03   │  ← 둘째 줄 (연한 청록)
 *   │ └──────┘                                     │
 *   └──────────────────────────────────────────────┘
 *
 * 줄 높이는 58dp 고정(정사각 썸네일 54×54dp + 위아래 2dp), 목록은 한 손가락으로 민다.
 * 시험(`PhotoListTest`)이 줄 자리·손가락이 짚은 줄·스크롤 한계를 그대로 검사한다.
 */
final class PhotoList {

    /** 한 줄 높이 (dp) — 썸네일 54dp + 위아래 2dp. */
    static final float ROW_DP = 58f;
    /** 목록 좌우 여백 (dp). */
    static final float PAD_DP = 5f;
    /** 썸네일 크기 (dp) — 사진은 정사각으로 잘라 보여 준다(`[폴더별]` 타일과 같은 모양). */
    static final float THUMB_DP = 54f;
    /** 옛 이름 — 썸네일 가로. */
    static final float THUMB_W_DP = THUMB_DP;
    /** 옛 이름 — 썸네일 세로. */
    static final float THUMB_H_DP = THUMB_DP;

    private PhotoList() {
    }

    /** 한 줄 높이 (px). */
    static float rowHeight(float dp) {
        return ROW_DP * dp;
    }

    /** i번째 줄의 위 (px, 스크롤 반영 전). */
    static float rowTop(int i, float dp) {
        return Math.max(0, i) * rowHeight(dp);
    }

    /** 목록 전체 높이 (px). */
    static float totalHeight(int count, float dp) {
        return Math.max(0, count) * rowHeight(dp);
    }

    /**
     * 손가락이 짚은 줄 번호 — 없으면 -1.
     * `y` 는 화면 기준, `scroll` 은 목록이 위로 밀린 거리(px).
     */
    static int indexAt(float y, float scroll, int count, float dp) {
        float h = rowHeight(dp);
        if (h <= 0f || count <= 0) return -1;
        float content = y + Math.max(0f, scroll);
        if (content < 0f) return -1;
        int i = (int) (content / h);
        if (i < 0 || i >= count) return -1;
        return i;
    }

    /** 목록을 밀 수 있는 최대 거리 (px) — 목록이 화면보다 짧으면 0. */
    static float maxScroll(float contentH, float viewH) {
        float m = contentH - viewH;
        return m > 0f ? m : 0f;
    }

    /** 스크롤 값을 0 ~ maxScroll 로 가둔다. */
    static float clampScroll(float scroll, float contentH, float viewH) {
        float max = maxScroll(contentH, viewH);
        if (scroll < 0f) return 0f;
        return scroll > max ? max : scroll;
    }

    /** 화면에 처음 보이는 줄 번호. */
    static int firstVisible(float scroll, int count, float dp) {
        float h = rowHeight(dp);
        if (h <= 0f || count <= 0) return 0;
        int i = (int) (Math.max(0f, scroll) / h);
        return Math.min(count - 1, Math.max(0, i));
    }

    /** 화면에 마지막으로 걸치는 줄 번호. */
    static int lastVisible(float scroll, float viewH, int count, float dp) {
        float h = rowHeight(dp);
        if (h <= 0f || count <= 0) return 0;
        int i = (int) ((Math.max(0f, scroll) + Math.max(0f, viewH)) / h);
        return Math.min(count - 1, Math.max(0, i));
    }

    /** 썸네일이 놓이는 x (px) — 화면 왼쪽에서. */
    static float thumbLeft(float dp) {
        return PAD_DP * dp;
    }

    /** 썸네일이 놓이는 y (px) — 줄 위에서. */
    static float thumbTop(float dp) {
        return (ROW_DP - THUMB_DP) / 2f * dp;
    }

    /**
     * 목록 한 줄 둘째 칸 — `1440 × 1440 · 2.4M · 12-14 21:03`.
     * 아는 값만 이어 붙이고, 모두 모르면 빈 글자다(안드로이드에 기대지 않아 시험이 그대로 본다).
     */
    static String metaOf(Photo p) {
        if (p == null) return "";
        StringBuilder b = new StringBuilder();
        if (p.hasSize()) b.append(p.width).append(" × ").append(p.height);
        if (p.size > 0) {
            if (b.length() > 0) b.append(" · ");
            b.append(MyPhotoCore.size(p.size));
        }
        if (p.mtime > 0) {
            if (b.length() > 0) b.append(" · ");
            b.append(PhotoFmt.date(p.mtime, null));
        }
        return b.toString();
    }

    /**
     * 그림을 정사각 칸에 **가운데를 잘라** 넣을 때의 원본 영역 `{left, top, right, bottom}`.
     * 원본이 정사각이면 그대로, 가로로 길면 좌우를, 세로로 길면 위아래를 잘라 낸다.
     */
    static int[] centerCrop(int w, int h) {
        if (w <= 0 || h <= 0) return new int[]{0, 0, 0, 0};
        if (w == h) return new int[]{0, 0, w, h};
        if (w > h) {
            int side = h;
            int left = (w - side) / 2;
            return new int[]{left, 0, left + side, h};
        }
        int side = w;
        int top = (h - side) / 2;
        return new int[]{0, top, w, top + side};
    }
}
