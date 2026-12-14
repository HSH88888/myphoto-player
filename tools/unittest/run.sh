#!/bin/sh
# 순수 자바 단위 시험 — 안드로이드 없이 JVM 에서 그대로 돈다.
#   사진 목록(정렬·찾기·폴더) · 크기/순번/배율 글자 · 뷰어 계산(회전·맞춤·확대·이동·양 끝 20% 탭) ·
#   두 줄 제어 바 자리 · 자동 넘김 · 장 넘기기 · 버전 표시·업데이트 확인.
set -eu
cd "$(dirname "$0")"
JDK=${JAVA_HOME:-}
if [ -z "$JDK" ] || [ ! -x "$JDK/bin/javac" ]; then
    for c in /workspace/toolchain/jdk-17.0.21+9 /workspace/jdk/jdk-17.0.21.1+2 /workspace/toolchain/jdk17; do
        if [ -x "$c/bin/javac" ]; then JDK=$c; break; fi
    done
fi
SRC=../../app/src/com/hsh/myphoto
T=com/hsh/myphoto
rm -rf out
mkdir -p out

"$JDK/bin/javac" -encoding UTF-8 -d out \
    "$SRC/Photo.java" "$SRC/PhotoNames.java" "$SRC/PhotoFmt.java" "$SRC/PhotoCatalog.java" \
    "$SRC/PhotoList.java" "$SRC/MyPhotoCore.java" "$SRC/PhotoBars.java" "$SRC/PhotoFit.java" \
    "$SRC/GalleryNav.java" "$SRC/Slideshow.java" "$SRC/AppUpdate.java" \
    "$T/PhotoTest.java" "$T/PhotoFmtTest.java" "$T/PhotoCoreTest.java" "$T/PhotoCatalogTest.java" \
    "$T/PhotoListTest.java" "$T/PhotoBarsTest.java" "$T/PhotoFitTest.java" \
    "$T/GalleryNavTest.java" "$T/SlideshowTest.java" "$T/AppUpdateTest.java"

echo "── Photo (이름·폴더·확장자·해상도)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoTest
echo "── PhotoFmt (크기·순번·백분율·배율 — Rust 와 같은 값)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoFmtTest
echo "── MyPhotoCore (자바 폴백 — 정렬·찾기·이동·자동맞춤 각도)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoCoreTest
echo "── PhotoCatalog (목록 다듬기·폴더 묶기)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoCatalogTest
echo "── PhotoList (목록 줄 자리·스크롤·정사각 썸네일)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoListTest
echo "── PhotoBars (아래 두 줄 단추 바 자리)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoBarsTest
echo "── PhotoFit (회전·맞춤·확대·이동·양 끝 20% 탭)"
"$JDK/bin/java" -cp out com.hsh.myphoto.PhotoFitTest
echo "── GalleryNav (장 넘기기·스와이프)"
"$JDK/bin/java" -cp out com.hsh.myphoto.GalleryNavTest
echo "── Slideshow (자동 넘김)"
"$JDK/bin/java" -cp out com.hsh.myphoto.SlideshowTest
echo "── AppUpdate (버전 표시·업데이트 확인)"
"$JDK/bin/java" -cp out com.hsh.myphoto.AppUpdateTest
