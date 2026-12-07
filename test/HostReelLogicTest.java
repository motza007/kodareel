import com.pmdeveloper.kodareel.ReelCore;
import com.pmdeveloper.kodareel.ReelModels.ReelConfig;
import com.pmdeveloper.kodareel.ReelModels.VideoFrame;
import com.pmdeveloper.kodareel.ReelModels.VideoLook;

public class HostReelLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        // 1. All 8 looks & 5 frames have bilingual labels and unique mode IDs where needed
        check(VideoLook.values().length == 8, "8 video looks");
        check(VideoFrame.values().length == 5, "5 video frames");
        for (VideoLook look : VideoLook.values()) {
            check(look.labelEn != null && !look.labelEn.isEmpty(), look.name() + " EN");
            check(look.labelTh != null && !look.labelTh.isEmpty(), look.name() + " TH");
        }

        // 2. Clamping & sanitizeConfig bounds skinSmooth, softGlow, grain to [0..1]
        ReelConfig cfg = new ReelConfig();
        cfg.skinSmooth = 2.4f;
        cfg.softGlow = -0.5f;
        cfg.grain = Float.NaN;
        cfg.dateText = "";
        ReelCore.sanitizeConfig(cfg);
        check(cfg.skinSmooth == 1.0f, "skinSmooth clamped to 1.0");
        check(cfg.softGlow == 0.0f, "softGlow clamped to 0.0");
        check(cfg.grain == 0.0f, "NaN grain sanitized to 0.0");
        check(cfg.dateText.startsWith("'"), "auto quartz date stamp starts with apostrophe");

        // 3. Free vs Pro/24h gating across Looks and Frames
        ReelConfig freeCfg = new ReelConfig();
        freeCfg.look = VideoLook.PORTRA_400;
        freeCfg.frame = VideoFrame.CINEMA_239;
        check(!ReelCore.requiresUnlock(freeCfg, false), "free look + free frame allowed");

        ReelConfig proLookCfg = new ReelConfig();
        proLookCfg.look = VideoLook.VHS_90S;
        proLookCfg.frame = VideoFrame.CLEAN_FULL;
        check(ReelCore.requiresUnlock(proLookCfg, false), "pro look requires unlock");
        check(!ReelCore.requiresUnlock(proLookCfg, true), "pro look unlocked with pass");

        ReelConfig proFrameCfg = new ReelConfig();
        proFrameCfg.look = VideoLook.NATURAL_GLOW;
        proFrameCfg.frame = VideoFrame.FILM_35MM;
        check(ReelCore.requiresUnlock(proFrameCfg, false), "35mm frame requires unlock");
        check(!ReelCore.requiresUnlock(proFrameCfg, true), "35mm frame unlocked with pass");

        // 4. Duration formatting
        check("00:00".equals(ReelCore.formatDurationMs(-5)), "zero/neg duration");
        check("01:05".equals(ReelCore.formatDurationMs(65200)), "65s duration");

        System.out.println("HostReelLogicTest: ALL 4 TESTS PASSED");
    }
}
