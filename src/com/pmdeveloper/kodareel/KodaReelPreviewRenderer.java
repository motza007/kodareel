package com.pmdeveloper.kodareel;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.MediaMetadataRetriever;
import android.net.Uri;

import com.pmdeveloper.kodareel.ReelModels.ReelConfig;
import com.pmdeveloper.kodareel.ReelModels.VideoFrame;
import com.pmdeveloper.kodareel.ReelModels.VideoLook;

import java.util.Random;

/**
 * Extracts representative video frames and renders an interactive CPU preview matching
 * the GPU Media3 shader (Skin-Tone Bilateral Smoothing + Soft Glow + Film Look + Border + Date Stamp).
 */
public final class KodaReelPreviewRenderer {

    public static final class LoadedVideo {
        public Uri uri;
        public Bitmap previewFrame;
        public long durationMs;
        public int width;
        public int height;
    }

    private KodaReelPreviewRenderer() {}

    public static LoadedVideo loadVideoPreview(Context ctx, Uri uri) throws Exception {
        LoadedVideo out = new LoadedVideo();
        out.uri = uri;
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(ctx, uri);
            String durStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String wStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String hStr = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            out.durationMs = durStr != null ? Long.parseLong(durStr) : 0L;
            out.width = wStr != null ? Integer.parseInt(wStr) : 1080;
            out.height = hStr != null ? Integer.parseInt(hStr) : 1920;

            long sampleUs = out.durationMs > 800L ? Math.min(1_200_000L, out.durationMs * 350L) : 0L;
            Bitmap frame = mmr.getFrameAtTime(sampleUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (frame == null) {
                frame = mmr.getFrameAtTime(0L);
            }
            if (frame == null) throw new IllegalStateException("Cannot decode video frame");
            out.previewFrame = scaleMaxEdge(frame, 640);
            if (out.previewFrame != frame) frame.recycle();
        } finally {
            try { mmr.release(); } catch (Throwable ignored) {}
        }
        return out;
    }

    public static Bitmap buildSamplePreviewFrame() {
        int w = 480, h = 640;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Warm film studio bokeh backdrop
        p.setShader(new LinearGradient(0f, 0f, w, h, 0xFF3E2930, 0xFF1E1418, Shader.TileMode.CLAMP));
        c.drawRect(0f, 0f, w, h, p);

        p.setShader(new RadialGradient(w * 0.25f, h * 0.24f, 180f, 0x77F3A882, 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(w * 0.25f, h * 0.24f, 180f, p);
        p.setShader(new RadialGradient(w * 0.78f, h * 0.68f, 210f, 0x66D97A94, 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(w * 0.78f, h * 0.68f, 210f, p);
        p.setShader(null);

        // Warm golden-hour specular bokeh discs
        p.setColor(0x44FFD6B8);
        c.drawCircle(110f, 150f, 38f, p);
        c.drawCircle(370f, 210f, 52f, p);
        c.drawCircle(320f, 470f, 42f, p);

        // Portrait silhouette card in skin-warm tones to preview Skin Smooth & Glow clearly
        p.setShader(new RadialGradient(w * 0.50f, h * 0.42f, 118f, 0xFFF2C2AD, 0xFFC88770, Shader.TileMode.CLAMP));
        c.drawCircle(w * 0.50f, h * 0.40f, 88f, p);
        p.setShader(new LinearGradient(0f, h * 0.52f, 0f, h, 0xFFDF9D8A, 0xFF9C5462, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(w * 0.22f, h * 0.55f, w * 0.78f, h * 0.96f), 96f, 96f, p);
        p.setShader(null);

        Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        txt.setColor(0xD8FFF5F6);
        txt.setTextSize(22f);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        c.drawText("KODAREEL PREVIEW", w * 0.5f, h * 0.88f, txt);
        return bmp;
    }

    public static Bitmap renderPreview(Bitmap src, ReelConfig cfg) {
        if (src == null) return null;
        ReelConfig c = cfg != null ? cfg : new ReelConfig();
        ReelCore.sanitizeConfig(c);

        int sw = src.getWidth();
        int sh = src.getHeight();
        Bitmap graded = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);

        // Step 1: Skin-tone-aware edge-preserving smoothing + soft glow + grain
        int[] px = new int[sw * sh];
        src.getPixels(px, 0, sw, 0, 0, sw, sh);
        int[] outPx = applySkinSmoothAndGlow(px, sw, sh, c.skinSmooth, c.softGlow, c.grain);
        graded.setPixels(outPx, 0, sw, 0, 0, sw, sh);

        // Step 2: Apply VideoLook color grade via ColorMatrix
        Bitmap colored = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(colored);
        Paint gradePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        gradePaint.setColorFilter(new ColorMatrixColorFilter(buildColorMatrix(c.look)));
        cv.drawBitmap(graded, 0f, 0f, gradePaint);
        graded.recycle();

        // Look-specific vignette / VHS scanline accents
        drawLookOverlays(cv, sw, sh, c.look);

        // Date Stamp overlay
        if (c.dateStamp && c.dateText != null && !c.dateText.isEmpty()) {
            Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
            dp.setColor(0xFFFF9138);
            dp.setShadowLayer(4f, 0f, 1f, 0xCC7A2800);
            dp.setTextSize(Math.max(16f, sh * 0.042f));
            dp.setTypeface(android.graphics.Typeface.MONOSPACE);
            dp.setTextAlign(Paint.Align.RIGHT);
            cv.drawText(c.dateText, sw * 0.93f, sh * 0.93f, dp);
        }

        // Step 3: Video Frame Border composition
        Bitmap framed = composeFrame(colored, c.frame);
        colored.recycle();
        return framed;
    }

    private static int[] applySkinSmoothAndGlow(int[] src, int w, int h, float skinSmooth, float softGlow, float grain) {
        if (skinSmooth < 0.02f && softGlow < 0.02f && grain < 0.02f) {
            return src.clone();
        }
        int[] out = new int[src.length];
        Random rng = new Random(1337L);
        int radius = 2;
        float rangeSigma = 18f + skinSmooth * 28f;
        float glowBoost = softGlow * 26f;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                int c0 = src[idx];
                int r0 = (c0 >> 16) & 0xFF;
                int g0 = (c0 >> 8) & 0xFF;
                int b0 = c0 & 0xFF;

                // YCbCr skin detector
                float luma0 = 0.299f * r0 + 0.587f * g0 + 0.114f * b0;
                float cb = 128f - 0.168736f * r0 - 0.331264f * g0 + 0.5f * b0;
                float cr = 128f + 0.5f * r0 - 0.418688f * g0 - 0.081312f * b0;
                boolean isSkin = (cb >= 77f && cb <= 129f && cr >= 132f && cr <= 176f);

                float fr = r0, fg = g0, fb = b0;
                if (skinSmooth > 0.02f && isSkin) {
                    float sumW = 0f, accR = 0f, accG = 0f, accB = 0f;
                    for (int dy = -radius; dy <= radius; dy += 2) {
                        int yy = Math.max(0, Math.min(h - 1, y + dy));
                        for (int dx = -radius; dx <= radius; dx += 2) {
                            int xx = Math.max(0, Math.min(w - 1, x + dx));
                            int nc = src[yy * w + xx];
                            int nr = (nc >> 16) & 0xFF;
                            int ng = (nc >> 8) & 0xFF;
                            int nb = nc & 0xFF;
                            float nl = 0.299f * nr + 0.587f * ng + 0.114f * nb;
                            float diff = Math.abs(nl - luma0);
                            float wt = Math.max(0f, 1f - diff / rangeSigma);
                            sumW += wt;
                            accR += nr * wt;
                            accG += ng * wt;
                            accB += nb * wt;
                        }
                    }
                    if (sumW > 0.001f) {
                        float sr = accR / sumW;
                        float sg = accG / sumW;
                        float sb = accB / sumW;
                        float k = skinSmooth * 0.85f;
                        fr = r0 + (sr - r0) * k;
                        fg = g0 + (sg - g0) * k;
                        fb = b0 + (sb - b0) * k;
                    }
                }

                // Soft glow + slight skin luminosity lift
                if (softGlow > 0.02f) {
                    float glowFactor = (luma0 > 125f ? glowBoost : glowBoost * 0.45f);
                    fr += glowFactor * 1.02f;
                    fg += glowFactor * 0.98f;
                    fb += glowFactor * 0.96f;
                }

                // Organic film grain
                if (grain > 0.02f) {
                    float n = (rng.nextFloat() - 0.5f) * grain * 34f;
                    fr += n;
                    fg += n;
                    fb += n;
                }

                int ir = Math.max(0, Math.min(255, Math.round(fr)));
                int ig = Math.max(0, Math.min(255, Math.round(fg)));
                int ib = Math.max(0, Math.min(255, Math.round(fb)));
                out[idx] = 0xFF000000 | (ir << 16) | (ig << 8) | ib;
            }
        }
        return out;
    }

    private static ColorMatrix buildColorMatrix(VideoLook look) {
        ColorMatrix m = new ColorMatrix();
        m.setSaturation(look.saturation);

        float c = look.contrast;
        float t = 128f * (1f - c) + look.fade * 255f;
        float rShift = look.warmth * 26f + (look.modeFlag == 3 ? -8f : 0f);
        float gShift = look.tint * 18f;
        float bShift = -look.warmth * 26f + (look.modeFlag == 3 ? 14f : 0f);

        ColorMatrix adj = new ColorMatrix(new float[]{
                c, 0, 0, 0, t + rShift,
                0, c, 0, 0, t + gShift,
                0, 0, c, 0, t + bShift,
                0, 0, 0, 1, 0
        });
        m.postConcat(adj);
        return m;
    }

    private static void drawLookOverlays(Canvas c, int w, int h, VideoLook look) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (look.modeFlag == 2) {
            p.setColor(0x26000000);
            for (int y = 0; y < h; y += 6) {
                c.drawLine(0f, y, w, y, p);
            }
        }
        if (look.vignette > 0.05f) {
            int alpha = Math.min(180, Math.round(look.vignette * 220f));
            p.setShader(new RadialGradient(
                    w * 0.5f, h * 0.5f, Math.max(w, h) * 0.68f,
                    0x00000000, Color.argb(alpha, 8, 5, 7), Shader.TileMode.CLAMP));
            c.drawRect(0f, 0f, w, h, p);
            p.setShader(null);
        }
    }

    private static Bitmap composeFrame(Bitmap content, VideoFrame frame) {
        int cw = content.getWidth();
        int ch = content.getHeight();
        if (frame == VideoFrame.CLEAN_FULL) {
            return content.copy(Bitmap.Config.ARGB_8888, false);
        }

        if (frame == VideoFrame.CINEMA_239) {
            Bitmap out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            c.drawBitmap(content, 0f, 0f, null);
            Paint bar = new Paint();
            bar.setColor(0xFF0A090B);
            float barH = ch * 0.11f;
            c.drawRect(0f, 0f, cw, barH, bar);
            c.drawRect(0f, ch - barH, cw, ch, bar);
            return out;
        }

        int padX = Math.round(cw * 0.055f);
        int padTop = Math.round(ch * 0.055f);
        int padBot = frame == VideoFrame.POLAROID_RETRO ? Math.round(ch * 0.16f) : Math.round(ch * 0.075f);
        int ow = cw + padX * 2;
        int oh = ch + padTop + padBot;
        Bitmap out = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        if (frame == VideoFrame.FILM_35MM) {
            c.drawColor(0xFF141113);
            c.drawBitmap(content, padX, padTop, null);
            Paint hole = new Paint(Paint.ANTI_ALIAS_FLAG);
            hole.setColor(0xFFE9DEE0);
            int step = Math.max(24, ow / 14);
            int hw = Math.round(step * 0.48f);
            int hh = Math.max(8, Math.round(padTop * 0.45f));
            for (int x = padX; x < ow - padX; x += step) {
                c.drawRoundRect(new RectF(x, padTop * 0.25f, x + hw, padTop * 0.25f + hh), 4f, 4f, hole);
                c.drawRoundRect(new RectF(x, oh - padBot * 0.65f, x + hw, oh - padBot * 0.65f + hh), 4f, 4f, hole);
            }
        } else {
            c.drawColor(0xFFFDFBF9);
            c.drawBitmap(content, padX, padTop, null);
        }
        return out;
    }

    private static Bitmap scaleMaxEdge(Bitmap src, int maxEdge) {
        int w = src.getWidth();
        int h = src.getHeight();
        int max = Math.max(w, h);
        if (max <= maxEdge) return src;
        float ratio = (float) maxEdge / max;
        return Bitmap.createScaledBitmap(src, Math.max(2, Math.round(w * ratio)), Math.max(2, Math.round(h * ratio)), true);
    }
}
