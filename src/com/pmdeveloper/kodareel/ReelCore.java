package com.pmdeveloper.kodareel;

import com.pmdeveloper.kodareel.ReelModels.ReelConfig;
import com.pmdeveloper.kodareel.ReelModels.VideoFrame;
import com.pmdeveloper.kodareel.ReelModels.VideoLook;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Pure-Java business logic helpers for KodaReel configuration clamping,
 * Pro/24h entitlement gating, and retro quartz date stamps.
 */
public final class ReelCore {

    private ReelCore() {}

    public static float clamp01(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    public static void sanitizeConfig(ReelConfig cfg) {
        if (cfg == null) return;
        if (cfg.look == null) cfg.look = VideoLook.NATURAL_GLOW;
        if (cfg.frame == null) cfg.frame = VideoFrame.CLEAN_FULL;
        cfg.skinSmooth = clamp01(cfg.skinSmooth);
        cfg.softGlow = clamp01(cfg.softGlow);
        cfg.grain = clamp01(cfg.grain);
        if (cfg.dateText == null || cfg.dateText.trim().isEmpty()) {
            cfg.dateText = defaultDateStamp();
        }
    }

    public static boolean requiresUnlock(ReelConfig cfg, boolean hasProOrPass) {
        if (cfg == null || hasProOrPass) return false;
        return (cfg.look != null && cfg.look.proOnly)
                || (cfg.frame != null && cfg.frame.proOnly);
    }

    public static String defaultDateStamp() {
        return "'" + new SimpleDateFormat("yy MM dd", Locale.US).format(new Date());
    }

    public static String formatDurationMs(long durationMs) {
        if (durationMs <= 0L) return "00:00";
        long totalSec = durationMs / 1000L;
        long mins = totalSec / 60L;
        long secs = totalSec % 60L;
        return String.format(Locale.US, "%02d:%02d", mins, secs);
    }
}
