package com.hsh.myphoto;

import java.util.ArrayList;

/**
 * {@link PhotoCatalog} 단위 시험 — 최신순 정렬·이름 찾기·폴더 묶기·순번 찾기.
 */
public class PhotoCatalogTest {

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

    static Photo p(String path, long mtime) {
        return new Photo("content://media/external/images/media/" + Math.abs(path.hashCode()),
                path, null, 1000, mtime, 100, 100);
    }

    static String names(ArrayList<Photo> list) {
        StringBuilder b = new StringBuilder();
        for (Photo x : list) {
            if (b.length() > 0) b.append(',');
            b.append(x.name);
        }
        return b.toString();
    }

    public static void main(String[] args) {
        System.setProperty("myphoto.engine", "java");

        ArrayList<Photo> all = new ArrayList<Photo>();
        all.add(p("/storage/emulated/0/DCIM/Camera/a.jpg", 100));
        all.add(p("/storage/emulated/0/DCIM/Camera/b.jpg", 300));
        all.add(p("/storage/emulated/0/DCIM/Screenshots/c.png", 200));
        all.add(p("/storage/emulated/0/Download/d.jpg", 400));

        System.out.println("[최근 사진]");
        ArrayList<Photo> recent = PhotoCatalog.sortRecent(all);
        eq("최신순", "d.jpg,b.jpg,c.png,a.jpg", names(recent));
        eq("개수", 4, recent.size());

        System.out.println("[찾기]");
        eq("jpg 만", "d.jpg,b.jpg,a.jpg", names(PhotoCatalog.filter(recent, "jpg")));
        eq("빈 검색어는 전부", 4, PhotoCatalog.filter(recent, " ").size());
        eq("없는 이름", 0, PhotoCatalog.filter(recent, "zzz").size());

        System.out.println("[폴더]");
        ArrayList<PhotoCatalog.Folder> folders = PhotoCatalog.folders(recent);
        eq("폴더 수", 3, folders.size());
        eq("가장 최신 폴더가 먼저", "Download", folders.get(0).name);
        eq("그다음 Camera", "Camera", folders.get(1).name);
        eq("Camera 사진 수", 2, folders.get(1).count);
        eq("Camera 최신 시각", 300L, folders.get(1).mtime);

        System.out.println("[폴더 안]");
        eq("Camera 안", "b.jpg,a.jpg", names(PhotoCatalog.inFolder(all, "/storage/emulated/0/DCIM/Camera")));
        eq("없는 폴더", 0, PhotoCatalog.inFolder(all, "/없는/폴더").size());

        System.out.println("[순번·용량]");
        eq("주소로 찾기", 1, PhotoCatalog.indexOf(recent, recent.get(1)));
        eq("이름으로 찾기", 0,
                PhotoCatalog.indexOf(recent, p("/storage/emulated/0/Download/d.jpg", 400)));
        eq("없는 사진", -1,
                PhotoCatalog.indexOf(recent, p("/storage/emulated/0/기타/zz.jpg", 1)));
        eq("전체 용량", 4000L, PhotoCatalog.totalSize(all));

        System.out.println("[경로를 모르는 사진]");
        ArrayList<Photo> noPath = new ArrayList<Photo>();
        noPath.add(new Photo("content://x/1", "", "x.jpg", 10, 5, 0, 0));
        noPath.add(new Photo("content://x/2", "", "y.jpg", 10, 6, 0, 0));
        ArrayList<PhotoCatalog.Folder> f2 = PhotoCatalog.folders(noPath);
        eq("기타 한 칸", 1, f2.size());
        eq("기타 이름", "기타", f2.get(0).name);
        eq("기타 개수", 2, f2.get(0).count);

        System.out.println();
        System.out.println("PhotoCatalogTest: " + pass + " OK, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}
