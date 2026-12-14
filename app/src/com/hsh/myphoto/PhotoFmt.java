package com.hsh.myphoto;

import java.util.Locale;

/**
 * 목록·뷰어에 보여 주는 글자 — 크기·순번·백분율·배율·날짜.
 *
 * 같은 계산이 순수 Rust(`myphoto-core/src/format.rs`)에도 있고, JNI(`MyPhotoCore`)가 있으면
 * Rust 가, 없으면 이 클래스가 답한다. **두 곳의 규칙은 같아야 한다** — 단위 시험
 * (`PhotoFmtTest` · `cargo test`)이 같은 값을 확인한다.
 *
 *   · 크기   `812B` · `128K` · `1.4G` (MDIR 의 Dos.size 와 같은 규칙)
 *   · 순번   `3 / 12`
 *   · 백분율 `50%`
 *   · 배율   `확대 1.0×`
 *
 * 날짜만 Java 가 만든다(기기 시간대가 필요하다) — `12-14 21:03`.
 */
final class PhotoFmt {

    private PhotoFmt() {
    }

    /**
     * 크기 — 1024 단위, 소수점은 M·G·T 에서 한 자리.
     *   `812B` `128K` `1.4M` `3.2G` `1.0T`
     */
    static String size(long bytes) {
        if (bytes < 0) bytes = 0;
        if (bytes < 1024) return bytes + "B";
        double v = bytes / 1024.0;
        if (v < 1024) return String.format(Locale.US, "%.0fK", v);
        v /= 1024.0;
        if (v < 1024) return String.format(Locale.US, "%.1fM", v);
        v /= 1024.0;
        if (v < 1024) return String.format(Locale.US, "%.1fG", v);
        return String.format(Locale.US, "%.1fT", v / 1024.0);
    }

    /** `3 / 12` — 범위 밖 번호는 목록 안으로 붙잡는다. 빈 목록은 `0 / 0`. */
    static String count(int index, int count) {
        if (count <= 0) return "0 / 0";
        int i = index < 0 ? 0 : (index > count - 1 ? count - 1 : index);
        return (i + 1) + " / " + count;
    }

    /** `50%` — 0~1 을 반올림해 백분율로. */
    static String percent(float f) {
        if (f < 0f) f = 0f;
        if (f > 1f) f = 1f;
        return Math.round(f * 100f) + "%";
    }

    /** `확대 1.0×` — 맞춤 배율에 대한 지금 배율. */
    static String zoom(float scale, float fit) {
        if (fit <= 0f) return "확대 1.0\u00D7";
        return String.format(Locale.US, "확대 %.1f\u00D7", scale / fit);
    }

    /** `1440 × 1440` — 크기를 모르면 "". */
    static String resolution(int w, int h) {
        if (w <= 0 || h <= 0) return "";
        return w + " × " + h;
    }

    /** 목록 한 줄에 쓰는 날짜 — `12-14 21:03` (유닉스 초). 없으면 "". */
    static String date(long secs, java.util.TimeZone tz) {
        if (secs <= 0) return "";
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm", Locale.KOREA);
        if (tz != null) f.setTimeZone(tz);
        return f.format(new java.util.Date(secs * 1000L));
    }
}
