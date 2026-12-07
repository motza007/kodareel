package com.pmdeveloper.kodareel;

/**
 * Immutable data models for KodaReel video looks, retro film frames, skin smoothing,
 * and Pro/24h unlock state. Pure Java with zero Android dependencies for host unit testing.
 */
public final class ReelModels {

    public enum VideoLook {
        NATURAL_GLOW("Natural Glow", "ผิวใสธรรมชาติ", false,
                0.04f, 0.02f, 1.04f, 1.05f, 0.02f, 0.14f, 0),
        PORTRA_400("Portra 400", "พอร์ตเทรตฟิล์ม", false,
                0.10f, -0.02f, 1.06f, 0.96f, 0.05f, 0.22f, 0),
        FUJI_PRO("Fuji Cool", "ฟูจิโทนเย็น", false,
                -0.06f, 0.07f, 1.08f, 0.95f, 0.04f, 0.24f, 0),
        SOFT_PEACH("Peach Glow", "พีชละมุน", false,
                0.11f, 0.03f, 1.02f, 1.08f, 0.06f, 0.18f, 0),
        SUPER_8MM("Super 8mm", "ฟิล์ม 8 มม.", true,
                0.14f, -0.04f, 1.12f, 0.88f, 0.08f, 0.36f, 1),
        VHS_90S("VHS 90s", "วิดีโอเทป 90s", true,
                -0.03f, 0.05f, 1.05f, 0.90f, 0.07f, 0.32f, 2),
        CINEMA_TEAL("Cinema Teal", "ซีเนมาโทนหนัง", true,
                -0.08f, 0.04f, 1.18f, 1.10f, 0.03f, 0.30f, 3),
        NOIR_MONO("Noir B&W", "ขาวดำคลาสสิก", true,
                0.00f, 0.00f, 1.24f, 0.00f, 0.04f, 0.34f, 4);

        public final String labelEn;
        public final String labelTh;
        public final boolean proOnly;
        public final float warmth;
        public final float tint;
        public final float contrast;
        public final float saturation;
        public final float fade;
        public final float vignette;
        public final int modeFlag; // 0=none, 1=8mm warm gate, 2=VHS scanlines/split, 3=cinema teal, 4=mono

        VideoLook(String labelEn, String labelTh, boolean proOnly,
                  float warmth, float tint, float contrast, float saturation,
                  float fade, float vignette, int modeFlag) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
            this.proOnly = proOnly;
            this.warmth = warmth;
            this.tint = tint;
            this.contrast = contrast;
            this.saturation = saturation;
            this.fade = fade;
            this.vignette = vignette;
            this.modeFlag = modeFlag;
        }
    }

    public enum VideoFrame {
        CLEAN_FULL("Full Frame", "เต็มจอคลีน", false, 0),
        GALLERY_WHITE("Gallery Border", "กรอบขาวแกลเลอรี", false, 1),
        CINEMA_239("Cinema 2.39:1", "ขอบดำซีเนมา", false, 2),
        FILM_35MM("35mm Sprocket", "ฟิล์ม 35mm มีรูหนามเตย", true, 3),
        POLAROID_RETRO("Polaroid Reel", "โพลารอยด์เรโทร", true, 4);

        public final String labelEn;
        public final String labelTh;
        public final boolean proOnly;
        public final int modeId;

        VideoFrame(String labelEn, String labelTh, boolean proOnly, int modeId) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
            this.proOnly = proOnly;
            this.modeId = modeId;
        }
    }

    public static final class ReelConfig {
        public VideoLook look = VideoLook.NATURAL_GLOW;
        public VideoFrame frame = VideoFrame.CLEAN_FULL;
        public float skinSmooth = 0.35f;
        public float softGlow = 0.20f;
        public float grain = 0.15f;
        public boolean dateStamp = true;
        public String dateText = "'26 12 07";
    }

    private ReelModels() {}
}
