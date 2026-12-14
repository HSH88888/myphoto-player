package com.hsh.myphoto;

/**
 * {@link AppUpdate} 단위 시험 — GitHub 릴리스 JSON 읽기·버전 견주기·변경 요약 줄·파일 이름.
 *
 * 안드로이드 없이 도는 순수 계산만 검사한다(실제 접속·내려받기·설치는 `MainActivity`).
 */
public class AppUpdateTest {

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

    /** HSH88888/myphoto-player 가 실제로 주는 모양 — 이스케이프된 줄바꿈·유니코드·여러 자산. */
    static final String RELEASE = "{"
            + "\"url\":\"https://api.github.com/repos/HSH88888/myphoto-player/releases/1\","
            + "\"assets_url\":\"https://api.github.com/repos/HSH88888/myphoto-player/releases/1/assets\","
            + "\"html_url\":\"https://github.com/HSH88888/myphoto-player/releases/tag/v1.0.0\","
            + "\"id\":1,"
            + "\"author\":{\"login\":\"HSH88888\",\"name\":\"황세환\"},"
            + "\"tag_name\":\"v1.0.0\","
            + "\"name\":\"MyPhoto Player v1.0.0 — 첫 릴리스\","
            + "\"draft\":false,\"prerelease\":false,"
            + "\"body\":\"### v1.0.0 에서 바뀐 것\\n\\n- MDIR 사진 뷰어 그대로\\n- \\uD55C\\uAE00 \\uC774\\uC2A4\\uCF00\\uC774\\uD504\\n\\n## 내려받기\\n`myphoto-player-1.0.0.apk`\\n\","
            + "\"assets\":["
            + "{\"name\":\"checksums.txt\",\"browser_download_url\":\"https://x/checksums.txt\"},"
            + "{\"name\":\"myphoto-player-1.0.0.apk\",\"content_type\":\"application/vnd.android.package-archive\","
            + "\"browser_download_url\":\"https://github.com/HSH88888/myphoto-player/releases/download/v1.0.0/myphoto-player-1.0.0.apk\"}"
            + "]}";

    public static void main(String[] args) {
        System.out.println("[API 주소]");
        eq("최신 릴리스 API", "https://api.github.com/repos/HSH88888/myphoto-player/releases/latest", AppUpdate.API);
        eq("릴리스 페이지", "https://github.com/HSH88888/myphoto-player/releases/latest", AppUpdate.PAGE);

        System.out.println("[릴리스 JSON]");
        AppUpdate.Release r = AppUpdate.parse(RELEASE);
        eq("읽었다", true, r != null);
        eq("태그", "v1.0.0", r == null ? null : r.tag);
        eq("태그(v 붙임)", "v1.0.0", r == null ? null : r.tagV());
        eq("이름", "MyPhoto Player v1.0.0 — 첫 릴리스", r == null ? null : r.name);
        eq("apk 주소", "https://github.com/HSH88888/myphoto-player/releases/download/v1.0.0/myphoto-player-1.0.0.apk",
                r == null ? null : r.apkUrl);
        eq("안쪽 author.name 을 집지 않는다", false, r == null || r.name.equals("황세환"));
        eq("tag_name 없음 → null", null, AppUpdate.parse("{\"name\":\"MyPhoto\"}"));
        eq("JSON 이 아님 → null", null, AppUpdate.parse("not json"));
        eq("null → null", null, AppUpdate.parse(null));

        AppUpdate.Release noV = AppUpdate.parse("{\"tag_name\":\"1.0.1\",\"name\":\"MyPhoto\"}");
        eq("v 없는 태그", "v1.0.1", noV == null ? null : noV.tagV());
        eq("name 그대로", "MyPhoto", noV == null ? null : noV.name);
        eq("apk 없음", null, noV == null ? null : noV.apkUrl);

        System.out.println("[버전 견주기]");
        eq("1.0.1 > 1.0.0", true, AppUpdate.isNewer("v1.0.1", "1.0.0"));
        eq("1.0.0 == 1.0.0", false, AppUpdate.isNewer("v1.0.0", "1.0.0"));
        eq("1.0.0 < 1.0.1", false, AppUpdate.isNewer("v1.0.0", "1.0.1"));
        eq("1.1 > 1.0.9", true, AppUpdate.isNewer("1.1", "1.0.9"));
        eq("1.0 == 1.0.0", 0, AppUpdate.compare("1.0", "1.0.0"));
        eq("2.0.0 > 1.9.9", 1, AppUpdate.compare("2.0.0", "1.9.9"));
        eq("1.0.32-beta 도 숫자만", 1, AppUpdate.compare("1.0.32-beta", "1.0.31"));
        eq("이상한 태그는 새 버전 아님", false, AppUpdate.isNewer("최신", "1.0.0"));
        eq("withV", "v1.0.0", AppUpdate.withV("1.0.0"));
        eq("withV 이미 있음", "v1.0.0", AppUpdate.withV("v1.0.0"));

        System.out.println("[변경 요약 줄]");
        String[] notes = AppUpdate.noteLines(RELEASE.contains("body") ? r.notes : "", 4, 44);
        eq("줄 수", 4, notes.length);
        eq("머리표·목록 기호를 뗀다", "v1.0.0 에서 바뀐 것", notes.length > 0 ? notes[0] : null);
        eq("한글 이스케이프를 푼다", "MDIR 사진 뷰어 그대로", notes.length > 1 ? notes[1] : null);
        eq("빈 본문", 0, AppUpdate.noteLines("", 4, 44).length);
        String[] cut = AppUpdate.noteLines("아주 긴 줄 " + repeat("가", 60), 1, 12);
        eq("길면 자른다", true, cut.length == 1 && cut[0].endsWith("…") && cut[0].length() <= 12);

        System.out.println("[파일 이름]");
        eq("이름", "myphoto-player-1.0.0.apk",
                AppUpdate.fileName("https://github.com/x/releases/download/v1.0.0/myphoto-player-1.0.0.apk"));
        eq("질의 문자열을 뗀다", "a.apk", AppUpdate.fileName("https://x/a.apk?token=1"));
        eq("이상한 글자를 거른다", "apk.apk", AppUpdate.fileName("https://x/apk"));
        eq("빈 주소", "update.apk", AppUpdate.fileName(null));

        System.out.println();
        System.out.println("AppUpdateTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }

    static String repeat(String s, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(s);
        return b.toString();
    }
}
