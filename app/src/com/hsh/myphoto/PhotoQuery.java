package com.hsh.myphoto;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import java.util.ArrayList;

/**
 * 기기 안 사진 목록 — `MediaStore.Images` 를 한 번에 읽는다(안드로이드 의존).
 *
 *  · `SIZE > 0` 만 — 열 수 없는 0바이트 항목을 거른다.
 *  · 정렬은 `DATE_MODIFIED DESC` 로 받아 오고, 실제 순서는 Rust/Java 엔진(`PhotoCatalog`)이 잡는다.
 *  · 여는 주소는 `content://media/external/images/media/<id>` — 파일 경로(`_data`)는 정렬·폴더 묶기·
 *    EXIF 읽기에만 쓴다(Android 10+ 범위 저장소에서도 이 주소로 그림을 읽는다).
 *  · `WIDTH`·`HEIGHT` 로 해상도를 함께 받아 온다 — 목록 줄에 `1440 × 1440` 으로 보여 준다.
 *
 * 다른 앱이 `ACTION_VIEW`·`ACTION_SEND` 로 넘긴 사진 하나는 {@link #one}, 그 폴더의 이웃은
 * {@link #siblings} 가 읽는다.
 */
final class PhotoQuery {

    private PhotoQuery() {
    }

    /** 기기 전체 사진 — 최신순으로 정렬된 원본 목록(정렬은 부르는 쪽이 다시 잡는다). */
    static ArrayList<Photo> all(ContentResolver cr) {
        ArrayList<Photo> out = new ArrayList<Photo>();
        if (cr == null) return out;
        String[] proj = {
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.DATA,
                MediaStore.Images.Media.RELATIVE_PATH,
        };
        Cursor c = null;
        try {
            c = cr.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj,
                    MediaStore.Images.Media.SIZE + " > 0", null,
                    MediaStore.Images.Media.DATE_MODIFIED + " DESC");
            if (c == null) return out;
            int idCol = c.getColumnIndex(MediaStore.Images.Media._ID);
            int nameCol = c.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME);
            int sizeCol = c.getColumnIndex(MediaStore.Images.Media.SIZE);
            int timeCol = c.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED);
            int wCol = c.getColumnIndex(MediaStore.Images.Media.WIDTH);
            int hCol = c.getColumnIndex(MediaStore.Images.Media.HEIGHT);
            int dataCol = c.getColumnIndex(MediaStore.Images.Media.DATA);
            int relCol = c.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH);
            while (c.moveToNext() && out.size() < PhotoCatalog.MAX_ITEMS) {
                long id = idCol >= 0 ? c.getLong(idCol) : -1;
                String name = nameCol >= 0 ? c.getString(nameCol) : null;
                long size = sizeCol >= 0 ? c.getLong(sizeCol) : 0;
                long mtime = timeCol >= 0 ? c.getLong(timeCol) : 0;
                int w = wCol >= 0 ? c.getInt(wCol) : 0;
                int h = hCol >= 0 ? c.getInt(hCol) : 0;
                String path = dataCol >= 0 ? c.getString(dataCol) : "";
                if (path == null) path = "";
                if (path.isEmpty() && relCol >= 0) {
                    // DATA 가 비는 기기(Android 13+ 일부) — RELATIVE_PATH 로 폴더를 살린다
                    String rel = c.getString(relCol);
                    if (rel != null && !rel.isEmpty()) {
                        path = "/storage/emulated/0/" + rel.replaceAll("/+$", "") + "/"
                                + (name == null ? "" : name);
                    }
                }
                String uri = id >= 0
                        ? ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString()
                        : (path.isEmpty() ? "" : path);
                if (uri.isEmpty()) continue;
                Photo photo = new Photo(uri, path, name, size, mtime, w, h);
                // MediaStore.Images 에도 앱이 열지 않는 형식이 섞인다 — 여는 확장자만 남긴다.
                if (!PhotoNames.isImage(photo.name) && !PhotoNames.isImage(path)) continue;
                out.add(photo);
            }
        } catch (RuntimeException e) {
            return out;         // 권한이 없거나 MediaStore 가 응답하지 않으면 빈 목록
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (RuntimeException ignored) {
                }
            }
        }
        return out;
    }

    /**
     * 다른 앱이 넘긴 사진 하나 — `content://`·`file://`·파일 경로 모두 받는다.
     * 이름·크기·해상도를 MediaStore(또는 OpenableColumns)에서 읽고, 못 읽으면 주소로 만든다.
     */
    static Photo one(ContentResolver cr, Uri uri) {
        if (uri == null) return null;
        String scheme = uri.getScheme();
        String path = "";
        String name = null;
        long size = 0;
        long mtime = 0;
        int w = 0;
        int h = 0;
        if ("file".equals(scheme)) {
            path = uri.getPath() == null ? "" : uri.getPath();
            name = Photo.nameOf(path);
        } else if (scheme == null || scheme.isEmpty()) {
            path = uri.toString();
            name = Photo.nameOf(path);
        }
        if (cr != null && "content".equals(scheme)) {
            String[] proj = {
                    MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.SIZE,
                    MediaStore.Images.Media.DATE_MODIFIED,
                    MediaStore.Images.Media.WIDTH,
                    MediaStore.Images.Media.HEIGHT,
                    MediaStore.Images.Media.DATA,
            };
            Cursor c = null;
            try {
                c = cr.query(uri, proj, null, null, null);
                if (c != null && c.moveToFirst()) {
                    int nameCol = c.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME);
                    int sizeCol = c.getColumnIndex(MediaStore.Images.Media.SIZE);
                    int timeCol = c.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED);
                    int wCol = c.getColumnIndex(MediaStore.Images.Media.WIDTH);
                    int hCol = c.getColumnIndex(MediaStore.Images.Media.HEIGHT);
                    int dataCol = c.getColumnIndex(MediaStore.Images.Media.DATA);
                    if (nameCol >= 0) name = c.getString(nameCol);
                    if (sizeCol >= 0) size = c.getLong(sizeCol);
                    if (timeCol >= 0) mtime = c.getLong(timeCol);
                    if (wCol >= 0) w = c.getInt(wCol);
                    if (hCol >= 0) h = c.getInt(hCol);
                    if (dataCol >= 0) {
                        String d = c.getString(dataCol);
                        if (d != null) path = d;
                    }
                }
            } catch (RuntimeException ignored) {
            } finally {
                if (c != null) {
                    try {
                        c.close();
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            if (name == null) {
                // MediaStore 가 모르는 주소(다운로드·클라우드 앱이 넘긴 것) — 이름만 물어본다
                Cursor n = null;
                try {
                    n = cr.query(uri, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
                            null, null, null);
                    if (n != null && n.moveToFirst()) {
                        int nc = n.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        int sc = n.getColumnIndex(OpenableColumns.SIZE);
                        if (nc >= 0) name = n.getString(nc);
                        if (sc >= 0) size = n.getLong(sc);
                    }
                } catch (RuntimeException ignored) {
                } finally {
                    if (n != null) {
                        try {
                            n.close();
                        } catch (RuntimeException ignored) {
                        }
                    }
                }
            }
        }
        if (name == null || name.isEmpty()) name = Photo.nameOf(uri.toString());
        // file:// 은 그림 읽기가 파일 경로로만 된다 — 순수 경로로 바꿔 둔다.
        String openUri = ("file".equals(scheme) || scheme == null || scheme.isEmpty()) && !path.isEmpty()
                ? path : uri.toString();
        return new Photo(openUri, path, name, size, mtime, w, h);
    }

    /**
     * 같은 폴더의 사진들 — 넘겨받은 사진이 그 안에 있으면 그 목록으로 ◀ ▶ 를 넘길 수 있다.
     * 폴더를 모르면(경로가 없으면) 그 한 장만 담은 목록을 돌려준다.
     */
    static ArrayList<Photo> siblings(ContentResolver cr, Photo target) {
        ArrayList<Photo> out = new ArrayList<Photo>();
        if (target == null) return out;
        out.add(target);
        String folder = target.folder();
        if (folder.isEmpty() || cr == null) return out;
        ArrayList<Photo> all = all(cr);
        ArrayList<Photo> same = new ArrayList<Photo>();
        for (Photo c : all) {
            if (c.folder().equals(folder)) same.add(c);
        }
        if (same.isEmpty()) return out;
        ArrayList<Photo> sorted = PhotoCatalog.sortRecent(same);
        if (PhotoCatalog.indexOf(sorted, target) < 0) sorted.add(0, target);
        return sorted;
    }
}
