package com.hsh.myphoto;

import java.util.Locale;

/**
 * 사진 회전·맞춤·가장자리 탭 계산 — `PhotoViewer` 가 쓰는 순수 자바 부분.
 *
 *  · 회전: 0° → 90° → 180° → 270° → 0° (장을 넘기면 0° 로 돌아간다)
 *  · 맞춤: 90°/270° 에서는 사진의 가로·세로가 뒤바뀐 것으로 보고 화면에 맞춘다
 *    (그래서 세로 사진을 90° 돌리면 화면을 가로로 꽉 채운다)
 *  · 확대·패닝: 화면에 그려진 크기(회전 반영)로 미는 한계를 잡는다 — 회전해도 넘치지 않는다
 *  · 한 번 탭 구역 — 사진은 **양 끝 20%** = 이전/다음, 가운데 60% = 상·하단 바 토글(두 번 탭 = 확대)
 *    (MDIR v1.0.27 사용자 확정안)
 *
 * 화면(px)과 손가락 좌표는 모두 화면 기준이다. 회전은 사진을 그릴 때만 canvas 회전으로 얹고,
 * 옮긴 거리(tx·ty)는 화면 기준으로 다뤄 회전 상태에서도 손가락을 그대로 따라간다.
 *
 * 자동맞춤 각도의 실제 판단은 순수 Rust(`myphoto-core::photo`, JNI `MyPhotoCore.bestRotation`)가 하고,
 * {@link #bestDegrees} 는 엔진을 못 부를 때 쓰는 **같은 규칙의 대체 계산**이다.
 */
class PhotoFit {

    /** 회전 한 번에 더하는 각도. */
    static final int STEP_DEG = 90;

    /**
     * 사진 뷰어 한 번 탭의 가장자리 구역 (v1.0.27) — 양 끝 이 비율만 이전/다음,
     * 가운데 60% 는 바 토글·두 번 탭 확대에 남긴다. 손가락으로 밀어 넘기는 것은 그대로다.
     */
    static final float PHOTO_EDGE = 0.20f;

    private PhotoFit() {
    }

    /** 0·90·180·270 으로 맞춘 각도. */
    static int norm(int deg) {
        int d = deg % 360;
        if (d < 0) d += 360;
        return (d / STEP_DEG) * STEP_DEG;
    }

    /** [회전하기] 를 한 번 눌렀을 때의 각도. */
    static int next(int deg) {
        return norm(norm(deg) + STEP_DEG);
    }

    /** 90°·270° — 사진의 가로·세로가 뒤바뀌는 각도인가. */
    static boolean sideways(int deg) {
        return norm(deg) % 180 == STEP_DEG;
    }

    /** 버튼에 그릴 글자 — `회전 90°`. */
    static String label(int deg) {
        return "회전 " + norm(deg) + "\u00B0";
    }

    /**
     * 사진 크게 보기의 [회전하기] 단추 글자 (MDIR v1.0.31) — 각도 숫자는 단추에 쓰지 않는다.
     * 지금 각도는 제목줄 아래 정보 줄(`회전 90°`)이 보여 준다.
     */
    static String rotateBtn() {
        return "회전하기";
    }

    /**
     * 맞춤 배율(화면 px / 사진 px). 90°·270° 에서는 사진의 가로·세로를 바꿔 계산한다.
     * 사진이나 영역 크기가 0 이면 0.
     */
    static float fit(int bw, int bh, float areaW, float areaH, int deg) {
        if (bw <= 0 || bh <= 0 || areaW <= 0f || areaH <= 0f) return 0f;
        float w = sideways(deg) ? bh : bw;
        float h = sideways(deg) ? bw : bh;
        return Math.min(areaW / w, areaH / h);
    }

    /** 화면에 실제로 그려지는 사진 크기 {가로, 세로} — 회전을 반영한다. */
    static float[] drawn(int bw, int bh, float scale, int deg) {
        float w = bw * scale;
        float h = bh * scale;
        if (sideways(deg)) return new float[]{h, w};
        return new float[]{w, h};
    }

    /**
     * 미는 거리를 한계 안으로 — 사진이 영역보다 작으면 0(가운데), 크면 넘치는 만큼까지.
     * dw·dh 는 {@link #drawn} 이 준 화면 크기다.
     */
    static float[] clampPan(float tx, float ty, float dw, float dh, float areaW, float areaH) {
        float lx = Math.max(0f, (dw - areaW) / 2f);
        float ly = Math.max(0f, (dh - areaH) / 2f);
        float nx = Math.max(-lx, Math.min(lx, tx));
        float ny = Math.max(-ly, Math.min(ly, ty));
        return new float[]{nx, ny};
    }

    /**
     * 사진 한 번 탭한 자리 — -1 이전, 0 가운데(바 토글), +1 다음.
     * 경계는 **양 끝 20%**(`0.2` · `0.8`)다 — 가운데 60% 는 바 토글·두 번 탭 확대에 넉넉히 남는다.
     * 좌우로 밀어 넘기는 스와이프는 이 구역과 상관없이 가운데에서도 그대로 된다.
     */
    static int edgeZone(float x, float left, float width) {
        if (width <= 0f) return 0;
        float f = (x - left) / width;
        if (f < PHOTO_EDGE) return -1;
        if (f > 1f - PHOTO_EDGE) return 1;
        return 0;
    }

    /** 탭 구역의 글자 — 시험·안내에 쓴다. */
    static String edgeLabel(int step) {
        if (step < 0) return "이전";
        if (step > 0) return "다음";
        return "가운데(바)";
    }

    // ─────────────────────────────────────────── 자동맞춤

    /**
     * 0°·90° 로 돌렸을 때 화면에 차는 배율 — {@link #fit} 과 같은 계산이다.
     * Rust `myphoto_core::photo::fill_scale` 과 같은 규칙(둘 중 큰 쪽이 여백 없이 꽉 차는 각도).
     */
    static float fill(int bw, int bh, float areaW, float areaH, int deg) {
        return fit(bw, bh, areaW, areaH, deg);
    }

    /**
     * 여백 없이 가장 크게 꽉 차는 각도 — 0 또는 90. 배율이 같으면 0(괜히 돌리지 않는다).
     * 실제 판단은 순수 Rust(`MyPhotoCore.bestRotation`)가 하고, 이 함수는 그 호출이 실패했을 때만 쓴다.
     */
    static int bestDegrees(int bw, int bh, float areaW, float areaH) {
        if (bw <= 0 || bh <= 0 || areaW <= 0f || areaH <= 0f) return 0;
        float f0 = fill(bw, bh, areaW, areaH, 0);
        float f90 = fill(bw, bh, areaW, areaH, 90);
        return f90 > f0 * (1f + 1e-6f) ? STEP_DEG : 0;
    }

    // ─────────────────────────────────────────── 자르지 않는 맞춤

    /**
     * 사진을 `deg` 로 돌렸을 때 **자르지 않고** 영역에 들어가는 배율 — `min(vw/w, vh/h)`.
     */
    static float contain(int bw, int bh, float areaW, float areaH, int deg) {
        return fit(bw, bh, areaW, areaH, deg);
    }

    /** 자르지 않고 **가장 넓게(면적 최대)** 들어가는 각도 — 0 또는 90, 같으면 0. */
    static int bestContainDegrees(int bw, int bh, float areaW, float areaH) {
        if (bw <= 0 || bh <= 0 || areaW <= 0f || areaH <= 0f) return 0;
        float k0 = contain(bw, bh, areaW, areaH, 0);
        float k90 = contain(bw, bh, areaW, areaH, 90);
        return k90 > k0 * (1f + 1e-6f) ? STEP_DEG : 0;
    }

    /** `deg` 로 돌린 뒤 화면에 차지하는 크기 `{가로, 세로}` (px 반올림, 최소 1) — 자리가 없으면 `{0, 0}`. */
    static int[] containSize(int bw, int bh, float areaW, float areaH, int deg) {
        float k = contain(bw, bh, areaW, areaH, deg);
        if (k <= 0f) return new int[]{0, 0};
        float w = sideways(deg) ? bh : bw;
        float h = sideways(deg) ? bw : bh;
        int dw = Math.round(w * k);
        int dh = Math.round(h * k);
        return new int[]{Math.max(1, dw), Math.max(1, dh)};
    }

    /** [고정] 단추 글자 — 켜져 있으면 ON. */
    static String lockLabel(boolean on) {
        return on ? "고정 ON" : "고정";
    }

    /** [자동맞춤] 단추 글자. */
    static String autoFitLabel(boolean on) {
        return on ? "자동맞춤 ON" : "자동맞춤";
    }

    /** 배율 글자 — `확대 1.0×`. */
    static String zoomLabel(float scale, float fit) {
        if (fit <= 0f) return String.format(Locale.US, "확대 %.1f\u00D7", 1.0f);
        return String.format(Locale.US, "확대 %.1f\u00D7", scale / fit);
    }
}
