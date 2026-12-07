package com.pmdeveloper.kodareel;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;

import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.BitmapOverlay;
import androidx.media3.effect.OverlayEffect;
import androidx.media3.effect.OverlaySettings;
import androidx.media3.effect.TextureOverlay;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;

import com.google.common.collect.ImmutableList;
import com.pmdeveloper.kodareel.ReelModels.ReelConfig;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hardware-accelerated Media3 Transformer exporter applying Skin Smooth + Film Look + Frame +
 * Quartz Date Stamp overlay and persisting output MP4 into MediaStore + FileProvider cache.
 */
@UnstableApi
public final class KodaReelExporter {

    public interface Callback {
        void onProgress(int percent);
        void onCompleted(Uri shareUri, String displayName);
        void onError(String message);
    }

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Transformer activeTransformer;
    private boolean cancelled;

    public KodaReelExporter(Context ctx) {
        this.appContext = ctx.getApplicationContext();
    }

    public void exportVideo(Uri inputUri, ReelConfig cfg, Callback callback) {
        cancelled = false;
        ReelConfig safeCfg = new ReelConfig();
        if (cfg != null) {
            safeCfg.look = cfg.look;
            safeCfg.frame = cfg.frame;
            safeCfg.skinSmooth = cfg.skinSmooth;
            safeCfg.softGlow = cfg.softGlow;
            safeCfg.grain = cfg.grain;
            safeCfg.dateStamp = cfg.dateStamp;
            safeCfg.dateText = cfg.dateText;
        }
        ReelCore.sanitizeConfig(safeCfg);

        String fileName = "KodaReel_" + System.currentTimeMillis() + ".mp4";
        File outDir = KodaReelShareProvider.getExportsDir(appContext);
        File outFile = new File(outDir, fileName);

        List<Effect> videoEffects = new ArrayList<>();
        videoEffects.add(new KodaReelGlEffect(safeCfg));
        if (safeCfg.dateStamp && safeCfg.dateText != null && !safeCfg.dateText.isEmpty()) {
            Bitmap stampBmp = createDateStampBitmap(safeCfg.dateText);
            OverlaySettings settings = new OverlaySettings.Builder()
                    .setBackgroundFrameAnchor(0.84f, -0.78f)
                    .setOverlayFrameAnchor(1.0f, -1.0f)
                    .setScale(0.28f, 0.28f)
                    .build();
            TextureOverlay overlay = BitmapOverlay.createStaticBitmapOverlay(stampBmp, settings);
            videoEffects.add(new OverlayEffect(ImmutableList.of(overlay)));
        }

        Effects effects = new Effects(Collections.emptyList(), videoEffects);
        EditedMediaItem editedItem = new EditedMediaItem.Builder(MediaItem.fromUri(inputUri))
                .setEffects(effects)
                .build();

        Transformer transformer = new Transformer.Builder(appContext)
                .setLooper(Looper.getMainLooper())
                .addListener(new Transformer.Listener() {
                    @Override
                    public void onCompleted(Composition composition, ExportResult exportResult) {
                        if (cancelled) return;
                        copyToMediaStoreAsync(outFile, fileName, callback);
                    }

                    @Override
                    public void onError(Composition composition, ExportResult exportResult, ExportException exportException) {
                        if (cancelled) return;
                        if (callback != null) {
                            callback.onError(exportException.getMessage() != null
                                    ? exportException.getMessage()
                                    : "Export error");
                        }
                    }
                })
                .build();

        this.activeTransformer = transformer;
        mainHandler.post(() -> {
            try {
                transformer.start(editedItem, outFile.getAbsolutePath());
                pollProgress(transformer, callback);
            } catch (Throwable t) {
                if (callback != null) callback.onError(String.valueOf(t.getMessage()));
            }
        });
    }

    private void pollProgress(Transformer transformer, Callback callback) {
        ProgressHolder holder = new ProgressHolder();
        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (cancelled || activeTransformer != transformer) return;
                int state = transformer.getProgress(holder);
                if (state == Transformer.PROGRESS_STATE_AVAILABLE && callback != null) {
                    callback.onProgress(holder.progress);
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 180L);
                }
            }
        }, 180L);
    }

    public void cancel() {
        cancelled = true;
        if (activeTransformer != null) {
            try { activeTransformer.cancel(); } catch (Throwable ignored) {}
            activeTransformer = null;
        }
    }

    private void copyToMediaStoreAsync(File srcFile, String fileName, Callback callback) {
        new Thread(() -> {
            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
                cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                cv.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/KodaReel");
                cv.put(MediaStore.Video.Media.IS_PENDING, 1);

                Uri msUri = appContext.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
                if (msUri != null) {
                    try (InputStream in = new FileInputStream(srcFile);
                         OutputStream out = appContext.getContentResolver().openOutputStream(msUri)) {
                        if (out != null) {
                            byte[] buf = new byte[16384];
                            int r;
                            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
                        }
                    }
                    cv.clear();
                    cv.put(MediaStore.Video.Media.IS_PENDING, 0);
                    appContext.getContentResolver().update(msUri, cv, null, null);
                }
                Uri shareUri = KodaReelShareProvider.buildUri(fileName);
                mainHandler.post(() -> {
                    activeTransformer = null;
                    if (callback != null) callback.onCompleted(shareUri, fileName);
                });
            } catch (Throwable t) {
                mainHandler.post(() -> {
                    activeTransformer = null;
                    if (callback != null) callback.onCompleted(KodaReelShareProvider.buildUri(fileName), fileName);
                });
            }
        }, "KodaReelMediaStore").start();
    }

    private Bitmap createDateStampBitmap(String text) {
        int bw = 380, bh = 88;
        Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.TRANSPARENT);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFFF9138);
        p.setShadowLayer(6f, 0f, 1.5f, 0xCC7A2800);
        p.setTextSize(48f);
        p.setTypeface(android.graphics.Typeface.MONOSPACE);
        p.setTextAlign(Paint.Align.RIGHT);
        c.drawText(text, bw - 14f, bh - 20f, p);
        return bmp;
    }
}
