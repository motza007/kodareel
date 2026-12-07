package com.pmdeveloper.kodareel;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 2.5D Satin Slab Frosted Liquid Glass design tokens for KodaReel
 * (Champagne Rose & Obsidian Charcoal / Soft Pearl theme).
 */
public final class KodaReelTheme {

    public final boolean dark;
    public final int surfaceBg;
    public final int frostedCard;
    public final int pillBg;
    public final int rimColor;
    public final int ink;
    public final int muted;
    public final int accentStart;
    public final int accentEnd;
    public final int accentLip;
    public final int neutralStart;
    public final int neutralEnd;
    public final int neutralLip;

    public KodaReelTheme(boolean dark) {
        this.dark = dark;
        if (dark) {
            surfaceBg = 0xFF140F12;
            frostedCard = 0xDC241B20;
            pillBg = 0xCC33262C;
            rimColor = 0x33F9D6DC;
            ink = 0xFFFBF5F6;
            muted = 0xFFC5AEB4;
            accentStart = 0xFFE5738A;
            accentEnd = 0xFFC24D66;
            accentLip = 0xFF832A3E;
            neutralStart = 0xFF33262C;
            neutralEnd = 0xFF231A1E;
            neutralLip = 0xFF130D10;
        } else {
            surfaceBg = 0xFFFCF6F5;
            frostedCard = 0xE2FFFFFF;
            pillBg = 0xEBFFFFFF;
            rimColor = 0xFFFFFFFF;
            ink = 0xFF23191D;
            muted = 0xFF7B676D;
            accentStart = 0xFFE5738A;
            accentEnd = 0xFFC24D66;
            accentLip = 0xFF8A2D42;
            neutralStart = 0xFFFFFFFF;
            neutralEnd = 0xFFF7EAEB;
            neutralLip = 0xFFE2C9CD;
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    public Drawable cardDrawable(Context ctx, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(ctx, radiusDp));
        d.setColor(frostedCard);
        d.setStroke(dp(ctx, 1f), rimColor);
        return d;
    }

    public Drawable satinSlabDrawable(Context ctx, boolean primary, float radiusDp) {
        int r = dp(ctx, radiusDp);
        int lipPx = dp(ctx, 2f);

        GradientDrawable lip = new GradientDrawable();
        lip.setShape(GradientDrawable.RECTANGLE);
        lip.setCornerRadius(r);
        lip.setColor(primary ? accentLip : neutralLip);

        GradientDrawable face = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{primary ? accentStart : neutralStart, primary ? accentEnd : neutralEnd}
        );
        face.setShape(GradientDrawable.RECTANGLE);
        face.setCornerRadius(r);
        face.setStroke(dp(ctx, 0.75f), primary ? 0x44FFFFFF : (dark ? 0x29FFFFFF : 0xCCFFFFFF));

        LayerDrawable layers = new LayerDrawable(new Drawable[]{lip, face});
        layers.setLayerInset(1, 0, 0, 0, lipPx);
        return layers;
    }

    public Drawable pillDrawable(Context ctx, boolean active) {
        if (active) return satinSlabDrawable(ctx, true, 20f);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(ctx, 20f));
        d.setColor(pillBg);
        d.setStroke(dp(ctx, 0.75f), rimColor);
        return d;
    }

    public LinearLayout buildSatinButton(Context ctx, int iconRes, String label, boolean primary) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(satinSlabDrawable(ctx, primary, 14f));
        int pxH = dp(ctx, 10f);
        int pxV = dp(ctx, 10f);
        btn.setPadding(pxH, pxV, pxH, pxV + dp(ctx, 1.5f));
        btn.setMinimumHeight(dp(ctx, 48f));
        btn.setClickable(true);
        btn.setFocusable(true);

        int fg = primary ? Color.WHITE : ink;
        if (iconRes != 0) {
            ImageView iv = new ImageView(ctx);
            iv.setImageResource(iconRes);
            iv.setColorFilter(fg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 17f), dp(ctx, 17f));
            lp.rightMargin = dp(ctx, 6f);
            btn.addView(iv, lp);
        }

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(13f);
        tv.setMaxLines(1);
        tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        btn.addView(tv);
        return btn;
    }
}
