package com.pmdeveloper.kodareel;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Custom Canvas views for KodaReel: pastel champagne-rose aurora ambient backdrop
 * and fitted video-frame preview with live film look & skin smoothing render.
 */
public final class KodaReelCanvasViews {

    private KodaReelCanvasViews() {}

    public static final class ReelBackdropView extends View {
        private final boolean dark;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public ReelBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(dark ? 0xFF140F12 : 0xFFFCF6F5);

            paint.setShader(new RadialGradient(
                    w * 0.16f, h * 0.14f, Math.max(1f, w * 0.72f),
                    dark ? 0x4D9D3A52 : 0x66FAD0C4, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(w * 0.16f, h * 0.14f, w * 0.72f, paint);

            paint.setShader(new RadialGradient(
                    w * 0.86f, h * 0.36f, Math.max(1f, w * 0.68f),
                    dark ? 0x3DB8895C : 0x55FCE0B8, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(w * 0.86f, h * 0.36f, w * 0.68f, paint);

            paint.setShader(new RadialGradient(
                    w * 0.50f, h * 0.88f, Math.max(1f, w * 0.75f),
                    dark ? 0x3D5E3A6E : 0x44E6B8D6, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawCircle(w * 0.50f, h * 0.88f, w * 0.75f, paint);
            paint.setShader(null);
        }
    }

    public static final class ReelPreviewView extends View {
        private Bitmap previewBitmap;
        private String placeholderText = "";
        private final boolean dark;
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF dstRect = new RectF();

        public ReelPreviewView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
            textPaint.setTextSize(KodaReelTheme.dp(ctx, 13.5f));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setColor(dark ? 0xFFE6D4D9 : 0xFF5A494F);
        }

        public void setPreview(Bitmap bmp, String placeholder) {
            this.previewBitmap = bmp;
            this.placeholderText = placeholder != null ? placeholder : "";
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 2f || h <= 2f) return;

            if (previewBitmap == null || previewBitmap.isRecycled()) {
                canvas.drawText(placeholderText, w * 0.5f, h * 0.5f, textPaint);
                return;
            }

            float bw = previewBitmap.getWidth();
            float bh = previewBitmap.getHeight();
            float pad = KodaReelTheme.dp(getContext(), 6f);
            float availW = Math.max(1f, w - pad * 2f);
            float availH = Math.max(1f, h - pad * 2f);
            float scale = Math.min(availW / bw, availH / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            float left = (w - dw) * 0.5f;
            float top = (h - dh) * 0.5f;
            dstRect.set(left, top, left + dw, top + dh);
            canvas.drawBitmap(previewBitmap, null, dstRect, bmpPaint);
        }
    }
}
