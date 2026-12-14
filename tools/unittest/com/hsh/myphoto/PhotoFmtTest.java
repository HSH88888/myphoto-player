package com.hsh.myphoto;

/**
 * {@link PhotoFmt} 단위 시험 — Rust `myphoto-core::format` 과 **같은 값**을 확인한다.
 */
public class PhotoFmtTest {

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
        System.out.println("[크기]");
        eq("0B", "0B", PhotoFmt.size(0));
        eq("812B", "812B", PhotoFmt.size(812));
        eq("1023B", "1023B", PhotoFmt.size(1023));
        eq("1K", "1K", PhotoFmt.size(1024));
        eq("127K", "127K", PhotoFmt.size(130000));
        eq("1.0M", "1.0M", PhotoFmt.size(1024 * 1024));
        eq("1.4M", "1.4M", PhotoFmt.size(1468006));
        eq("3.2G", "3.2G", PhotoFmt.size(3435973837L));
        eq("음수는 0B", "0B", PhotoFmt.size(-5));

        System.out.println("[순번]");
        eq("1 / 12", "1 / 12", PhotoFmt.count(0, 12));
        eq("12 / 12", "12 / 12", PhotoFmt.count(11, 12));
        eq("음수 번호", "1 / 12", PhotoFmt.count(-3, 12));
        eq("넘는 번호", "12 / 12", PhotoFmt.count(99, 12));
        eq("빈 목록", "0 / 0", PhotoFmt.count(0, 0));

        System.out.println("[백분율]");
        eq("50%", "50%", PhotoFmt.percent(0.5f));
        eq("0%", "0%", PhotoFmt.percent(0f));
        eq("100%", "100%", PhotoFmt.percent(1f));
        eq("넘는 값", "100%", PhotoFmt.percent(1.7f));
        eq("음수", "0%", PhotoFmt.percent(-0.2f));

        System.out.println("[배율]");
        eq("맞춤", "확대 1.0×", PhotoFmt.zoom(1f, 1f));
        eq("2.5배", "확대 2.5×", PhotoFmt.zoom(2.5f, 1f));
        eq("0.5배", "확대 0.5×", PhotoFmt.zoom(0.25f, 0.5f));
        eq("맞춤 0", "확대 1.0×", PhotoFmt.zoom(3f, 0f));

        System.out.println("[해상도·날짜]");
        eq("해상도", "1440 × 1440", PhotoFmt.resolution(1440, 1440));
        eq("해상도 모름", "", PhotoFmt.resolution(0, 0));
        eq("날짜 없음", "", PhotoFmt.date(0, null));
        eq("날짜 모양", true, PhotoFmt.date(1765800000L, java.util.TimeZone.getTimeZone("Asia/Seoul"))
                .matches("\\d\\d-\\d\\d \\d\\d:\\d\\d"));

        System.out.println();
        System.out.println("PhotoFmtTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
