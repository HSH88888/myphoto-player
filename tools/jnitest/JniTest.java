package com.hsh.myphoto;

import java.util.Arrays;

/**
 * JNI 통합 시험 — 호스트 JVM 에서 `libmyphoto.so` 를 실제로 불러 Java↔Rust 경계를 검사한다.
 *
 * `tools/unittest` 는 Rust 를 못 읽는 자리에서 자바 폴백이 도는지 보고, 이 시험은 반대로
 * **Rust 가 켜졌을 때 값이 자바와 똑같은지**를 본다(둘 다 통과해야 화면이 기기와 시험에서 같다).
 */
public class JniTest {

    static int pass = 0;
    static int fail = 0;

    static void eq(String name, Object want, Object got) {
        boolean ok = want == null ? got == null : want.equals(got);
        if (ok) {
            pass++;
            System.out.println("  OK   " + name + "  " + got);
        } else {
            fail++;
            System.out.println("  FAIL " + name + "  want=" + want + " got=" + got);
        }
    }

    public static void main(String[] args) {
        System.out.println("[엔진]");
        eq("Rust 라이브러리를 읽었다", true, MyPhotoCore.nativeReady());
        eq("엔진 이름", "myphoto-core 1.0.0 (Rust)", MyPhotoCore.engineLabel());
        eq("Rust version()", "myphoto-core 1.0.0", MyPhotoCore.nativeVersion());

        System.out.println("[글자 — Rust == Java]");
        long[] sizes = {0, 812, 1023, 1024, 130000, 1048576, 1468006, 3435973837L, -5};
        for (long b : sizes) {
            eq("size(" + b + ")", PhotoFmt.size(b), MyPhotoCore.size(b));
        }
        eq("count", PhotoFmt.count(2, 12), MyPhotoCore.count(2, 12));
        eq("count 빈 목록", PhotoFmt.count(0, 0), MyPhotoCore.count(0, 0));
        eq("count 넘는 번호", PhotoFmt.count(99, 3), MyPhotoCore.count(99, 3));
        eq("percent", PhotoFmt.percent(0.5f), MyPhotoCore.percent(0.5f));
        eq("percent 넘는 값", PhotoFmt.percent(1.7f), MyPhotoCore.percent(1.7f));
        eq("zoom", PhotoFmt.zoom(2.5f, 1f), MyPhotoCore.zoom(2.5f, 1f));
        eq("zoom 맞춤", PhotoFmt.zoom(0.25f, 0.5f), MyPhotoCore.zoom(0.25f, 0.5f));
        eq("zoom 맞춤 0", PhotoFmt.zoom(3f, 0f), MyPhotoCore.zoom(3f, 0f));

        System.out.println("[목록 — Rust == Java]");
        long[] mt = {100, 300, 300, 50, 300};
        String[] names = {"c.jpg", "b.jpg", "a.jpg", "d.jpg", "B.jpg"};
        String[] paths = {"/x/c.jpg", "/x/b.jpg", "/x/a.jpg", "/x/d.jpg", "/y/B.jpg"};
        eq("sortRecent", Arrays.toString(MyPhotoCore.sortRecentJava(mt, names, paths)),
                Arrays.toString(MyPhotoCore.sortRecentOrder(mt, names, paths)));
        String[] pool = {"IMG_0421.jpg", "Screenshot_20261214.png", "Trip.JPG"};
        eq("filter img", Arrays.toString(MyPhotoCore.filterJava(pool, "img")),
                Arrays.toString(MyPhotoCore.filterOrder(pool, "img")));
        eq("filter jpg", Arrays.toString(MyPhotoCore.filterJava(pool, "jpg")),
                Arrays.toString(MyPhotoCore.filterOrder(pool, "jpg")));
        eq("filter 빈 검색어", 3, MyPhotoCore.filterOrder(pool, "  ").length);
        eq("step", 1, MyPhotoCore.step(0, 3, 1));
        eq("step 끝", -1, MyPhotoCore.step(2, 3, 1));
        eq("clamp", 2, MyPhotoCore.clamp(9, 3));

        System.out.println("[자동맞춤 — Rust == Java]");
        int[][] cases = {
                {4000, 3000, 1080, 1920},
                {4000, 3000, 1920, 1080},
                {1000, 1000, 1080, 1920},
                {3000, 4000, 1080, 1920},
                {0, 0, 1080, 1920},
                {1080, 1920, 1080, 1920},
        };
        for (int[] c : cases) {
            eq("bestRotation(" + Arrays.toString(c) + ")",
                    MyPhotoCore.bestRotationJava(c[0], c[1], c[2], c[3]),
                    MyPhotoCore.bestRotation(c[0], c[1], c[2], c[3]));
        }
        for (int deg : new int[]{0, 90, 180, 270}) {
            double jv = MyPhotoCore.fillScaleJava(4000, 3000, 2700, 4000, deg);
            double rs = MyPhotoCore.fillScale(4000, 3000, 2700, 4000, deg);
            eq("fillScale 4000x3000 화면2700x4000 " + deg + "°",
                    String.format(java.util.Locale.US, "%.6f", jv),
                    String.format(java.util.Locale.US, "%.6f", rs));
        }

        System.out.println();
        System.out.println("JniTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
