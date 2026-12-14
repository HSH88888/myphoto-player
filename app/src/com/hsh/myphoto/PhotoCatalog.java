package com.hsh.myphoto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * 목록 다듬기 — 최신순 정렬·이름 찾기·폴더 묶기. 안드로이드에 기대지 않는 순수 자바.
 *
 * `PhotoQuery` 가 MediaStore 에서 받아 온 `Photo` 목록을 화면에 담을 모양으로 바꾼다:
 *
 *   · {@link #sortRecent(List)}        최근 사진 — 수정 시각 내림차순(같으면 이름순)
 *   · {@link #filter(List, String)}    이름에 그 글자가 든 것만 (대소문자 무시)
 *   · {@link #folders(List)}           사진이 든 폴더만, 폴더 안 가장 최신 사진 순
 *   · {@link #inFolder(List, String)}  한 폴더의 사진만, 최신순
 *
 * 정렬·찾기는 순수 Rust(`myphoto-core/src/photo.rs`)와 같은 규칙이고, JNI 가 있으면
 * {@link MyPhotoCore} 를 거쳐 Rust 가 답한다 — 결과는 두 쪽이 같아야 한다.
 * JVM 시험(`PhotoCatalogTest`)이 이 규칙을 그대로 검사한다.
 */
final class PhotoCatalog {

    /** 한 번에 담는 사진 수 — MediaStore 조회 상한과 같다(요구 사양 20,000+). */
    static final int MAX_ITEMS = 20_000;
    /** 한 번에 담는 폴더 수. */
    static final int MAX_FOLDERS = 2_000;

    /** 폴더 한 줄 — 폴더 안 사진 수와 가장 최신 시각. */
    static final class Folder {
        final String path;
        final String name;
        int count;
        long mtime;

        Folder(String path, String name, int count, long mtime) {
            this.path = path;
            this.name = name;
            this.count = count;
            this.mtime = mtime;
        }
    }

    private PhotoCatalog() {
    }

    /** 최근 사진 — 수정 시각 내림차순, 같으면 이름(소문자→원문), 마지막은 경로순. */
    static ArrayList<Photo> sortRecent(List<Photo> items) {
        ArrayList<Photo> rows = new ArrayList<Photo>();
        if (items == null) return rows;
        for (Photo c : items) {
            if (c != null && !c.uri.isEmpty()) rows.add(c);
        }
        int[] order = MyPhotoCore.sortRecentOrder(mtimes(rows), names(rows), paths(rows));
        ArrayList<Photo> out = new ArrayList<Photo>(rows.size());
        for (int i = 0; i < order.length && i < rows.size(); i++) {
            int k = order[i];
            if (k >= 0 && k < rows.size()) out.add(rows.get(k));
        }
        if (out.size() < rows.size()) {          // 방어 — 순서 배열이 모자라면 남은 것을 뒤에 붙인다
            for (Photo c : rows) if (!out.contains(c)) out.add(c);
        }
        if (out.size() > MAX_ITEMS) out.subList(MAX_ITEMS, out.size()).clear();
        return out;
    }

    /** 이름에 `query` 가 든 것만(대소문자 무시). 빈 검색어면 그대로. 순서는 원래 순서. */
    static ArrayList<Photo> filter(List<Photo> items, String query) {
        ArrayList<Photo> out = new ArrayList<Photo>();
        if (items == null) return out;
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            out.addAll(items);
            return out;
        }
        int[] keep = MyPhotoCore.filterOrder(names(items), q);
        for (int i = 0; i < keep.length; i++) {
            int k = keep[i];
            if (k >= 0 && k < items.size()) out.add(items.get(k));
        }
        return out;
    }

    /**
     * 폴더 묶기 — 사진이 1장 이상 든 폴더만, 폴더 안 가장 최신 사진 시각 내림차순.
     * 경로를 모르는 항목(`content://` 만 있는 경우)은 묶을 폴더가 없어 `[기타]` 한 칸으로 모은다.
     */
    static ArrayList<Folder> folders(List<Photo> items) {
        ArrayList<Folder> rows = new ArrayList<Folder>();
        if (items == null) return rows;
        LinkedHashMap<String, Folder> agg = new LinkedHashMap<String, Folder>();
        for (Photo c : items) {
            if (c == null || c.uri.isEmpty()) continue;
            String parent = c.folder();
            String key = parent.isEmpty() ? "" : parent;
            Folder f = agg.get(key);
            if (f == null) {
                String name = parent.isEmpty() ? "기타" : c.folderName();
                agg.put(key, new Folder(parent, name, 1, c.mtime));
            } else {
                f.count++;
                if (c.mtime > f.mtime) f.mtime = c.mtime;
            }
        }
        rows.addAll(agg.values());
        java.util.Collections.sort(rows, new java.util.Comparator<Folder>() {
            public int compare(Folder a, Folder b) {
                if (a.mtime != b.mtime) return a.mtime > b.mtime ? -1 : 1;
                int c = lower(a.name).compareTo(lower(b.name));
                if (c != 0) return c;
                c = a.name.compareTo(b.name);
                if (c != 0) return c;
                return a.path.compareTo(b.path);
            }
        });
        if (rows.size() > MAX_FOLDERS) rows.subList(MAX_FOLDERS, rows.size()).clear();
        return rows;
    }

    /** 한 폴더(빈 문자열이면 폴더를 모르는 것)의 사진만 최신순으로. */
    static ArrayList<Photo> inFolder(List<Photo> items, String folder) {
        ArrayList<Photo> keep = new ArrayList<Photo>();
        if (items == null) return keep;
        String want = folder == null ? "" : folder;
        for (Photo c : items) {
            if (c == null) continue;
            if (c.folder().equals(want)) keep.add(c);
        }
        return sortRecent(keep);
    }

    /** 목록에서 지금 사진의 자리 — 없으면 -1. 주소가 다르면 이름으로 한 번 더 찾는다. */
    static int indexOf(List<Photo> items, Photo current) {
        if (items == null || current == null) return -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).uri.equals(current.uri)) return i;
        }
        String name = lower(current.name);
        if (name.isEmpty()) return -1;
        for (int i = 0; i < items.size(); i++) {
            if (lower(items.get(i).name).equals(name)) return i;
        }
        return -1;
    }

    /** 목록 전체 용량. */
    static long totalSize(List<Photo> items) {
        long sum = 0;
        if (items == null) return 0;
        for (Photo c : items) if (c != null) sum += c.size;
        return sum;
    }

    private static long[] mtimes(List<Photo> rows) {
        long[] a = new long[rows.size()];
        for (int i = 0; i < a.length; i++) a[i] = rows.get(i).mtime;
        return a;
    }

    private static String[] names(List<Photo> rows) {
        String[] a = new String[rows.size()];
        for (int i = 0; i < a.length; i++) a[i] = rows.get(i).name;
        return a;
    }

    private static String[] paths(List<Photo> rows) {
        String[] a = new String[rows.size()];
        for (int i = 0; i < a.length; i++) a[i] = rows.get(i).path;
        return a;
    }

    private static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
