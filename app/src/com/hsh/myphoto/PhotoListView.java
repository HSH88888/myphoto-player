package com.hsh.myphoto;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * 사진 목록 — 도스 감성으로 직접 그리는 한 화면.
 *
 *   ┌──────────────────────────────────────────────┐
 *   │ ┌──────┐  IMG_20261214_210355.jpg           │
 *   │ │  썸네일│  1440 × 1440 · 2.4M · 12-14 21:03  │
 *   │ └──────┘                                     │
 *   ├──────────────────────────────────────────────┤
 *   │ ┌──────┐  Camera                            │  ← [폴더별] 보기
 *   │ │ 128장 │  사진 128장 · 최근 12-14 21:03      │
 *   └──────────────────────────────────────────────┘
 *
 *  · 썸네일은 정사각(54dp) — 가운데를 잘라 넣어 줄마다 높이가 같다(`PhotoList.centerCrop`)
 *  · 한 손가락 위아래 = 스크롤, 한 번 탭 = 열기(폴더면 그 폴더로 들어가기)
 *  · 썸네일은 {@link PhotoThumbs} 가 뒤에서 만들고, 준비되면 그 줄만 다시 그린다(invalidate)
 *  · 자리 계산은 순수 자바 {@link PhotoList} — JVM 시험이 그대로 검사한다
 */
final class PhotoListView extends View {

    /** 한 번 탭 = 사진 열기 / 폴더 들어가기. */
    interface Listener {
        void onPhoto(int index, Photo photo);

        void onFolder(PhotoCatalog.Folder folder);
    }

    /** 보기 — 최근 사진 / 폴더별. */
    static final int MODE_RECENT = 0;
    static final int MODE_FOLDERS = 1;

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF thumb = new RectF();
    private final RectF badge = new RectF();
    private final RectF box = new RectF();
    private final Rect src = new Rect();

    private final Listener listener;
    private final PhotoThumbs thumbs;
    private ArrayList<Photo> items = new ArrayList<Photo>();
    private ArrayList<PhotoCatalog.Folder> folders = new ArrayList<PhotoCatalog.Folder>();
    private int mode = MODE_RECENT;

    private float scroll;
    private boolean moved;
    private float downY;
    private float lastY;
    private int pressed = -1;
    private final int slop;
    private String emptyText = "사진이 없습니다";
    private String footnote = "";

    PhotoListView(Context c, PhotoThumbs thumbs, Listener l) {
        super(c);
        this.thumbs = thumbs;
        this.listener = l;
        setClickable(true);
        pText.setTypeface(Dos.mono());
        pLine.setStyle(Paint.Style.STROKE);
        pLine.setStrokeWidth(Math.max(1f, Dos.dp(c, 1f)));
        pFill.setStyle(Paint.Style.FILL);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    // ────────────────────────────────────── 넣기

    void setPhotos(List<Photo> list) {
        items = list == null ? new ArrayList<Photo>() : new ArrayList<Photo>(list);
        mode = MODE_RECENT;
        scroll = 0f;
        invalidate();
    }

    void setFolders(List<PhotoCatalog.Folder> list) {
        folders = list == null ? new ArrayList<PhotoCatalog.Folder>() : new ArrayList<PhotoCatalog.Folder>(list);
        mode = MODE_FOLDERS;
        scroll = 0f;
        invalidate();
    }

    void setEmptyText(String s) {
        emptyText = s == null ? "" : s;
        invalidate();
    }

    /** 목록 아래 한 줄 안내 (엔진·권한 상태). */
    void setFootnote(String s) {
        footnote = s == null ? "" : s;
        invalidate();
    }

    int count() {
        return mode == MODE_FOLDERS ? folders.size() : items.size();
    }

    int mode() {
        return mode;
    }

    /** 지금 목록의 사진(폴더 보기면 빈 목록). */
    ArrayList<Photo> photos() {
        return items;
    }

    void scrollToTop() {
        scroll = 0f;
        invalidate();
    }

    // ────────────────────────────────────── 그리기

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        float d = getResources().getDisplayMetrics().density;

        c.drawColor(Dos.BG);

        int n = count();
        float rowH = PhotoList.rowHeight(d);
        float contentH = PhotoList.totalHeight(n, d);
        scroll = PhotoList.clampScroll(scroll, contentH, h);

        if (n == 0) {
            drawEmpty(c, w, h, d);
            return;
        }

        int first = PhotoList.firstVisible(scroll, n, d);
        int last = PhotoList.lastVisible(scroll, h, n, d);
        for (int i = first; i <= last; i++) {
            float top = PhotoList.rowTop(i, d) - scroll;
            drawRow(c, i, top, w, d, rowH);
        }
        // 위·아래로 더 있으면 가장자리에 흐린 선
        if (scroll > 0f) {
            pLine.setColor(Dos.CYAN);
            c.drawLine(0, 0, w, 0, pLine);
        }
        if (scroll < PhotoList.maxScroll(contentH, h) - 0.5f) {
            pLine.setColor(Dos.CYAN);
            c.drawLine(0, h - 1, w, h - 1, pLine);
        }
    }

    private void drawEmpty(Canvas c, int w, int h, float d) {
        pText.setTextAlign(Paint.Align.CENTER);
        pText.setTextSize(Dos.sp(getContext(), 13f));
        pText.setColor(Dos.YELLOW);
        c.drawText(emptyText, w / 2f, h * 0.42f, pText);
        pText.setTextSize(Dos.sp(getContext(), 11f));
        pText.setColor(Dos.PALE);
        String[] notes = footnote.isEmpty() ? new String[0] : footnote.split("\n");
        float y = h * 0.42f + 22f * d;
        for (String line : notes) {
            y += 17f * d;
            c.drawText(line, w / 2f, y, pText);
        }
        pText.setTextAlign(Paint.Align.LEFT);
    }

    private void drawRow(Canvas c, int i, float top, int w, float d, float rowH) {
        boolean on = i == pressed;
        if (on) {
            pFill.setColor(Dos.CURSOR_BG);
            c.drawRect(0, top, w, top + rowH, pFill);
        }
        // 줄 구분선 — 얇은 청록
        pLine.setColor(on ? Dos.YELLOW : Dos.DIM);
        c.drawLine(0, top + rowH - 1, w, top + rowH - 1, pLine);

        if (mode == MODE_FOLDERS) {
            drawFolderRow(c, i, top, w, d, on);
            return;
        }

        Photo photo = items.get(i);
        Bitmap bmp = thumbs == null ? null : thumbs.get(getContext(), photo, new PhotoThumbs.OnReady() {
            public void onReady(String key) {
                invalidate();
            }
        });
        placeThumb(d, top);

        // 썸네일 바탕 — 그림이 없으면 도스식 상자
        pFill.setColor(0xFF07161B);
        c.drawRect(thumb, pFill);
        if (bmp != null && !bmp.isRecycled()) {
            // 정사각 칸에 가운데를 잘라 넣는다 — 세로·가로 사진이 찌그러지지 않게
            int[] crop = PhotoList.centerCrop(bmp.getWidth(), bmp.getHeight());
            if (crop[2] > crop[0] && crop[3] > crop[1]) {
                src.set(crop[0], crop[1], crop[2], crop[3]);
                c.drawBitmap(bmp, src, thumb, null);
            }
        } else {
            drawPhotoIcon(c, d);
        }
        pLine.setColor(on ? Dos.YELLOW : Dos.DIM);
        c.drawRect(thumb, pLine);

        // 해상도 — 썸네일 오른쪽 아래 작은 검정 띠 (아는 경우만)
        if (photo.hasSize()) {
            String res = photo.width + "×" + photo.height;
            pText.setTextSize(Dos.sp(getContext(), 8f));
            float bw = pText.measureText(res) + 5f * d;
            badge.set(thumb.right - bw - 1f, thumb.bottom - 12f * d, thumb.right - 1f, thumb.bottom - 1f);
            pFill.setColor(0xC0000000);
            c.drawRect(badge, pFill);
            pText.setTextAlign(Paint.Align.CENTER);
            pText.setColor(Dos.WHITE);
            c.drawText(res, badge.centerX(), badge.centerY() + pText.getTextSize() * 0.36f, pText);
            pText.setTextAlign(Paint.Align.LEFT);
        }

        float tx = thumb.right + 8f * d;
        float room = Math.max(10f, w - tx - 6f * d);
        pText.setTextSize(Dos.sp(getContext(), 12.5f));
        pText.setColor(on ? Dos.BLACK : Dos.WHITE);
        c.drawText(fit(photo.name, room, 12.5f), tx, top + 20f * d, pText);

        pText.setTextSize(Dos.sp(getContext(), 10.5f));
        pText.setColor(on ? 0xCC000000 : Dos.PALE);
        String meta = PhotoList.metaOf(photo);
        c.drawText(fit(meta, room, 10.5f), tx, top + 38f * d, pText);
    }

    /** 그림을 아직 못 읽었을 때의 도스식 사진 아이콘 — 액자·해·산을 선으로 그린다(글꼴에 기대지 않는다). */
    private void drawPhotoIcon(Canvas c, float d) {
        pLine.setColor(Dos.CYAN);
        float in = 9f * d;
        rect.set(thumb.left + in, thumb.top + in, thumb.right - in, thumb.bottom - in);
        c.drawRect(rect, pLine);
        pFill.setColor(Dos.CYAN);
        c.drawCircle(rect.left + rect.width() * 0.28f, rect.top + rect.height() * 0.3f,
                Math.max(1.5f, 2.5f * d), pFill);
        android.graphics.Path p = new android.graphics.Path();
        p.moveTo(rect.left + rect.width() * 0.10f, rect.bottom - rect.height() * 0.10f);
        p.lineTo(rect.left + rect.width() * 0.45f, rect.top + rect.height() * 0.50f);
        p.lineTo(rect.right - rect.width() * 0.10f, rect.bottom - rect.height() * 0.10f);
        p.close();
        c.drawPath(p, pFill);
    }

    private void placeThumb(float d, float top) {
        float left = PhotoList.thumbLeft(d);
        float tTop = top + PhotoList.thumbTop(d);
        float tw = PhotoList.THUMB_DP * d;
        float th = PhotoList.THUMB_DP * d;
        thumb.set(left, tTop, left + tw, tTop + th);
    }

    private void drawFolderRow(Canvas c, int i, float top, int w, float d, boolean on) {
        PhotoCatalog.Folder f = folders.get(i);
        placeThumb(d, top);

        pFill.setColor(on ? Dos.YELLOW : 0xFF07161B);
        c.drawRect(thumb, pFill);
        pLine.setColor(on ? Dos.BLACK : Dos.CYAN);
        c.drawRect(thumb, pLine);
        // 폴더 표시 — 위쪽에 탭 하나
        box.set(thumb.left + 6f * d, thumb.top + 6f * d,
                thumb.left + 30f * d, thumb.top + 12f * d);
        c.drawRect(box, pFill);
        pText.setTextAlign(Paint.Align.CENTER);
        pText.setTextSize(Dos.sp(getContext(), 15f));
        pText.setColor(on ? Dos.BLACK : Dos.CYAN);
        c.drawText(String.valueOf(f.count), thumb.centerX(), thumb.centerY() + pText.getTextSize() * 0.4f, pText);
        pText.setTextSize(Dos.sp(getContext(), 8.5f));
        c.drawText("장", thumb.centerX(), thumb.bottom - 4f * d, pText);
        pText.setTextAlign(Paint.Align.LEFT);

        float tx = thumb.right + 8f * d;
        float room = Math.max(10f, w - tx - 6f * d);
        pText.setTextSize(Dos.sp(getContext(), 12.5f));
        pText.setColor(on ? Dos.BLACK : Dos.WHITE);
        c.drawText(fit(f.name, room, 12.5f), tx, top + 20f * d, pText);
        pText.setTextSize(Dos.sp(getContext(), 10.5f));
        pText.setColor(on ? 0xCC000000 : Dos.PALE);
        String meta = "사진 " + f.count + "장"
                + (f.mtime > 0 ? " · 최근 " + PhotoFmt.date(f.mtime, null) : "");
        c.drawText(fit(meta, room, 10.5f), tx, top + 38f * d, pText);
    }

    /** 칸보다 넓으면 `…` 로 줄인다. */
    private String fit(String s, float maxW, float sizeSp) {
        if (s == null || s.isEmpty()) return "";
        pText.setTextSize(Dos.sp(getContext(), sizeSp));
        if (pText.measureText(s) <= maxW) return s;
        int n = s.length();
        while (n > 1) {
            String t = s.substring(0, n) + "…";
            if (pText.measureText(t) <= maxW) return t;
            n--;
        }
        return "…";
    }

    // ────────────────────────────────────── 손가락

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        float d = getResources().getDisplayMetrics().density;
        int n = count();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downY = ev.getY();
                lastY = downY;
                moved = false;
                pressed = PhotoList.indexAt(ev.getY(), scroll, n, d);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dy = ev.getY() - downY;
                if (!moved && Math.abs(dy) > slop) {
                    moved = true;
                    pressed = -1;
                }
                if (moved) {
                    float contentH = PhotoList.totalHeight(n, d);
                    scroll = PhotoList.clampScroll(scroll - (ev.getY() - lastY), contentH, getHeight());
                    invalidate();
                }
                lastY = ev.getY();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                int i = pressed;
                pressed = -1;
                invalidate();
                if (!moved && i >= 0 && i < n) {
                    if (mode == MODE_FOLDERS) {
                        if (listener != null) listener.onFolder(folders.get(i));
                    } else {
                        if (listener != null) listener.onPhoto(i, items.get(i));
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                pressed = -1;
                moved = false;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(ev);
        }
    }
}
