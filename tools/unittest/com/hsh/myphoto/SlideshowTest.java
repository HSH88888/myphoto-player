package com.hsh.myphoto;

/**
 * {@link Slideshow} 단위 시험 — 자동 넘김 켜고 끄기·1초 조절·마지막 장에서 멈춤·단추 글자.
 */
public class SlideshowTest {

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
        System.out.println("[기본값]");
        eq("처음엔 꺼져 있다", false, new Slideshow().on());
        eq("기본 3초", 3000, Slideshow.DEFAULT_MS);
        eq("최소 1초", 1000, Slideshow.MIN_MS);
        eq("최대 30초", 30000, Slideshow.MAX_MS);

        System.out.println("[켜고 끄기]");
        Slideshow s = new Slideshow();
        eq("켜면 3초", 3000, s.toggle());
        eq("켜졌다", true, s.on());
        eq("화면 꺼짐 방지", true, s.keepScreenOn());
        eq("다시 누르면 꺼짐", 0, s.toggle());
        eq("꺼졌다", false, s.on());
        eq("꺼지면 화면 꺼짐 방지 해제", false, s.keepScreenOn());

        System.out.println("[간격 조절]");
        s.toggle();                       // 3초
        eq("1초 늘리면 4초", 4000, s.bump(1));
        eq("1초 줄이면 3초", 3000, s.bump(-1));
        s.bump(-1);
        s.bump(-1);
        eq("1초 아래로는 못 간다", 1000, s.bump(-1));
        for (int i = 0; i < 40; i++) s.bump(1);
        eq("30초 위로는 못 간다", 30000, s.bump(1));
        eq("꺼진 뒤에는 조절 없음", 0, new Slideshow().bump(1));

        System.out.println("[넘김]");
        Slideshow t = new Slideshow();
        eq("꺼져 있으면 넘기지 않는다", -1, t.advance(0, 5));
        t.toggle();
        eq("켜지면 다음 장", 1, t.advance(0, 5));
        eq("마지막 장에서는 멈춤", -1, t.advance(4, 5));
        eq("마지막 장 판정", true, Slideshow.atEnd(4, 5));
        eq("첫 장은 끝이 아니다", false, Slideshow.atEnd(0, 5));
        eq("빈 목록은 끝", true, Slideshow.atEnd(0, 0));

        System.out.println("[단추 글자]");
        eq("꺼짐", "자동 넘김", Slideshow.label(0));
        eq("3초", "자동 넘김 3초", Slideshow.label(3000));
        eq("30초", "자동 넘김 30초", Slideshow.label(30000));
        Slideshow u = new Slideshow();
        u.toggle();
        eq("지금 간격 글자", "자동 넘김 3초", u.label());

        System.out.println("[멈춤]");
        Slideshow v = new Slideshow();
        v.toggle();
        v.bump(1);
        v.stop();
        eq("멈추면 꺼진다", false, v.on());
        eq("다시 켜면 3초부터", 3000, v.toggle());

        System.out.println();
        System.out.println("SlideshowTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
