package com.pmdeveloper.kodareel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.util.UnstableApi;

import com.pmdeveloper.kodareel.KodaReelCanvasViews.ReelBackdropView;
import com.pmdeveloper.kodareel.KodaReelCanvasViews.ReelPreviewView;
import com.pmdeveloper.kodareel.KodaReelPreviewRenderer.LoadedVideo;
import com.pmdeveloper.kodareel.ReelModels.ReelConfig;
import com.pmdeveloper.kodareel.ReelModels.VideoFrame;
import com.pmdeveloper.kodareel.ReelModels.VideoLook;

/**
 * KodaReel: Retro Film Video Looks, 35mm Borders & Skin Smoothing + Soft Glow.
 * Compact 1-viewport 2.5D Satin Slab Frosted Liquid Glass UI.
 */
@UnstableApi
public class MainActivity extends Activity {

    private static final int REQ_PICK_VIDEO = 601;

    private KodaReelTheme theme;
    private boolean isThai;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;
    private KodaReelExporter exporter;

    private Uri activeVideoUri;
    private long activeDurationMs = 0L;
    private Bitmap sampleOrVideoFrame;
    private Bitmap renderedPreview;
    private final ReelConfig config = new ReelConfig();
    private int activeTab = 0; // 0=Look, 1=Frame, 2=Skin & Glow

    private ReelPreviewView previewView;
    private TextView statusPill;
    private TextView metaBadge;
    private LinearLayout controlHost;
    private AlertDialog unlockDialog;
    private AlertDialog exportDialog;
    private long lastUnlockPromptMs = 0L;
    private Uri lastExportShareUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        exporter = new KodaReelExporter(this);
        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, price, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopPill();
        });
        adManager.initAndRequestConsent(this);

        sampleOrVideoFrame = KodaReelPreviewRenderer.buildSamplePreviewFrame();
        handleIncoming(getIntent());
        rebuildUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIncoming(intent);
    }

    private void handleIncoming(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) loadVideoUri(uri);
        }
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new KodaReelTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new ReelBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        int pad = KodaReelTheme.dp(this, 14f);
        outer.setPadding(pad, KodaReelTheme.dp(this, 12f), pad, KodaReelTheme.dp(this, 12f));

        outer.addView(buildTopBar());
        outer.addView(buildPreviewCard(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(buildTabStrip());
        controlHost = new LinearLayout(this);
        controlHost.setOrientation(LinearLayout.VERTICAL);
        outer.addView(controlHost);
        rebuildControlStrip();
        outer.addView(buildActionDock());

        root.addView(outer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        refreshTopPill();
        refreshPreviewFrame();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = KodaReelTheme.dp(this, 8f);
        bar.setLayoutParams(lp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(KodaReelTheme.dp(this, 36f), KodaReelTheme.dp(this, 36f));
        lLp.rightMargin = KodaReelTheme.dp(this, 9f);
        bar.addView(logo, lLp);

        TextView title = new TextView(this);
        title.setText("KodaReel");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        statusPill.setPadding(KodaReelTheme.dp(this, 10f), KodaReelTheme.dp(this, 5f), KodaReelTheme.dp(this, 10f), KodaReelTheme.dp(this, 5f));
        statusPill.setOnClickListener(v -> showUnlockDialog());
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.rightMargin = KodaReelTheme.dp(this, 8f);
        bar.addView(statusPill, sLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = KodaReelTheme.dp(this, 42f);
        ImageView mIc = new ImageView(this);
        mIc.setImageResource(R.drawable.ic_menu);
        mIc.setColorFilter(theme.ink);
        menuBtn.addView(mIc, new FrameLayout.LayoutParams(KodaReelTheme.dp(this, 22f), KodaReelTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildPreviewCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = KodaReelTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.bottomMargin = KodaReelTheme.dp(this, 8f);
        card.setLayoutParams(lp);

        previewView = new ReelPreviewView(this, theme.dark);
        previewView.setOnClickListener(v -> pickVideo());
        card.addView(previewView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        metaBadge = new TextView(this);
        metaBadge.setTextColor(theme.muted);
        metaBadge.setTextSize(11.5f);
        metaBadge.setGravity(Gravity.CENTER);
        metaBadge.setPadding(0, KodaReelTheme.dp(this, 4f), 0, 0);
        card.addView(metaBadge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private LinearLayout buildTabStrip() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = KodaReelTheme.dp(this, 6f);
        row.setLayoutParams(rLp);

        String[] titles = isThai
                ? new String[]{"สีฟิล์ม", "กรอบวิดีโอ", "ผิวเนียน & โกลว์"}
                : new String[]{"Film Look", "Frame", "Skin & Glow"};
        for (int i = 0; i < titles.length; i++) {
            final int idx = i;
            boolean sel = activeTab == i;
            TextView tv = new TextView(this);
            tv.setText(titles[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(12f);
            tv.setTextColor(sel ? 0xFFFFFFFF : theme.ink);
            tv.setBackground(theme.pillDrawable(this, sel));
            tv.setPadding(KodaReelTheme.dp(this, 8f), KodaReelTheme.dp(this, 7f), KodaReelTheme.dp(this, 8f), KodaReelTheme.dp(this, 7f));
            tv.setOnClickListener(v -> {
                activeTab = idx;
                rebuildUi();
            });
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < titles.length - 1) tLp.rightMargin = KodaReelTheme.dp(this, 6f);
            row.addView(tv, tLp);
        }
        return row;
    }

    private void rebuildControlStrip() {
        controlHost.removeAllViews();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 14f));
        int cp = KodaReelTheme.dp(this, 10f);
        card.setPadding(cp, cp, cp, cp);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.bottomMargin = KodaReelTheme.dp(this, 8f);
        card.setLayoutParams(cLp);

        if (activeTab == 0) {
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            for (VideoLook look : VideoLook.values()) {
                boolean sel = config.look == look;
                String lbl = isThai ? look.labelTh : look.labelEn;
                if (look.proOnly && !proManager.canUseProLooksOrFrames()) lbl += " [PRO]";
                TextView chip = makeChip(lbl, sel);
                chip.setOnClickListener(v -> {
                    config.look = look;
                    rebuildControlStrip();
                    refreshPreviewFrame();
                });
                chips.addView(chip);
            }
            hsv.addView(chips);
            card.addView(hsv);
        } else if (activeTab == 1) {
            HorizontalScrollView hsv = new HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(this);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            for (VideoFrame frame : VideoFrame.values()) {
                boolean sel = config.frame == frame;
                String lbl = isThai ? frame.labelTh : frame.labelEn;
                if (frame.proOnly && !proManager.canUseProLooksOrFrames()) lbl += " [PRO]";
                TextView chip = makeChip(lbl, sel);
                chip.setOnClickListener(v -> {
                    config.frame = frame;
                    rebuildControlStrip();
                    refreshPreviewFrame();
                });
                chips.addView(chip);
            }
            hsv.addView(chips);
            card.addView(hsv);
        } else {
            card.addView(makeSliderRow(
                    AppLang.t(isThai, "ปรับความเนียนผิว (Skin Smooth)", "Skin Smoothing"),
                    Math.round(config.skinSmooth * 100f),
                    pct -> {
                        config.skinSmooth = pct / 100f;
                        refreshPreviewFrame();
                    }));
            card.addView(makeSliderRow(
                    AppLang.t(isThai, "ออร่าผิวโกลว์ (Soft Glow)", "Soft Beauty Glow"),
                    Math.round(config.softGlow * 100f),
                    pct -> {
                        config.softGlow = pct / 100f;
                        refreshPreviewFrame();
                    }));
            card.addView(makeSliderRow(
                    AppLang.t(isThai, "เม็ดเกรนฟิล์ม (Film Grain)", "Film Grain"),
                    Math.round(config.grain * 100f),
                    pct -> {
                        config.grain = pct / 100f;
                        refreshPreviewFrame();
                    }));
            TextView dateToggle = makeChip(
                    (config.dateStamp ? "ON  " : "OFF ") + AppLang.t(isThai, "ตราประทับวันที่ " + config.dateText, "Quartz Date " + config.dateText),
                    config.dateStamp);
            dateToggle.setOnClickListener(v -> {
                config.dateStamp = !config.dateStamp;
                rebuildControlStrip();
                refreshPreviewFrame();
            });
            card.addView(dateToggle);
        }
        controlHost.addView(card);
    }

    private TextView makeChip(String text, boolean active) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(active ? 0xFFFFFFFF : theme.ink);
        tv.setBackground(theme.pillDrawable(this, active));
        tv.setPadding(KodaReelTheme.dp(this, 12f), KodaReelTheme.dp(this, 8f), KodaReelTheme.dp(this, 12f), KodaReelTheme.dp(this, 8f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = KodaReelTheme.dp(this, 7f);
        lp.topMargin = KodaReelTheme.dp(this, 2f);
        tv.setLayoutParams(lp);
        return tv;
    }

    private interface IntConsumer { void accept(int val); }

    private LinearLayout makeSliderRow(String title, int initialPct, IntConsumer onChange) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        TextView tTv = new TextView(this);
        tTv.setText(title);
        tTv.setTextColor(theme.ink);
        tTv.setTextSize(12f);
        hdr.addView(tTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView pTv = new TextView(this);
        pTv.setText(initialPct + "%");
        pTv.setTextColor(theme.accentStart);
        pTv.setTextSize(12f);
        hdr.addView(pTv);
        box.addView(hdr);

        SeekBar sb = new SeekBar(this);
        sb.setMax(100);
        sb.setProgress(initialPct);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                pTv.setText(progress + "%");
                onChange.accept(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(sb);
        return box;
    }

    private LinearLayout buildActionDock() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout pickBtn = theme.buildSatinButton(this, R.drawable.ic_photo,
                AppLang.t(isThai, "เลือกคลิป", "Pick Video"), false);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f);
        lp1.rightMargin = KodaReelTheme.dp(this, 6f);
        pickBtn.setOnClickListener(v -> pickVideo());
        row.addView(pickBtn, lp1);

        LinearLayout saveBtn = theme.buildSatinButton(this, R.drawable.ic_save,
                AppLang.t(isThai, "บันทึก MP4", "Save MP4"), true);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        lp2.rightMargin = KodaReelTheme.dp(this, 6f);
        saveBtn.setOnClickListener(v -> startExportMp4(false));
        row.addView(saveBtn, lp2);

        LinearLayout shareBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "แชร์", "Share"), false);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.85f);
        shareBtn.setOnClickListener(v -> {
            if (lastExportShareUri != null) shareVideoUri(lastExportShareUri);
            else startExportMp4(true);
        });
        row.addView(shareBtn, lp3);

        return row;
    }

    private void pickVideo() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("video/*");
        startActivityForResult(i, REQ_PICK_VIDEO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_VIDEO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            loadVideoUri(data.getData());
        }
    }

    private void loadVideoUri(Uri uri) {
        this.activeVideoUri = uri;
        this.lastExportShareUri = null;
        new Thread(() -> {
            try {
                LoadedVideo lv = KodaReelPreviewRenderer.loadVideoPreview(this, uri);
                runOnUiThread(() -> {
                    activeDurationMs = lv.durationMs;
                    sampleOrVideoFrame = lv.previewFrame;
                    refreshPreviewFrame();
                });
            } catch (Throwable t) {
                runOnUiThread(() -> Toast.makeText(this,
                        AppLang.t(isThai, "ไม่สามารถเปิดไฟล์วิดีโอนี้ได้", "Cannot decode video"),
                        Toast.LENGTH_SHORT).show());
            }
        }, "KodaReelLoad").start();
    }

    private void refreshPreviewFrame() {
        if (previewView == null || sampleOrVideoFrame == null) return;
        Bitmap next = KodaReelPreviewRenderer.renderPreview(sampleOrVideoFrame, config);
        if (renderedPreview != null && renderedPreview != next && !renderedPreview.isRecycled()) {
            renderedPreview.recycle();
        }
        renderedPreview = next;
        previewView.setPreview(renderedPreview, AppLang.t(isThai, "แตะเพื่อเลือกคลิปวิดีโอ", "Tap to select video"));
        if (metaBadge != null) {
            String dur = activeVideoUri != null
                    ? (ReelCore.formatDurationMs(activeDurationMs) + "  •  ")
                    : AppLang.t(isThai, "ตัวอย่าง (แตะรูปเพื่อเลือกคลิป)  •  ", "Sample (Tap preview to pick)  •  ");
            metaBadge.setText(dur + (isThai ? config.look.labelTh : config.look.labelEn)
                    + "  •  " + Math.round(config.skinSmooth * 100f) + "% Smooth");
        }
    }

    private void startExportMp4(boolean shareAfter) {
        if (activeVideoUri == null) {
            Toast.makeText(this, AppLang.t(isThai, "กรุณาเลือกคลิปวิดีโอก่อนบันทึก", "Pick a video clip first"), Toast.LENGTH_SHORT).show();
            pickVideo();
            return;
        }
        if (ReelCore.requiresUnlock(config, proManager.canUseProLooksOrFrames())) {
            showUnlockDialog();
            return;
        }

        if (exportDialog != null && exportDialog.isShowing()) exportDialog.dismiss();
        TextView progTv = new TextView(this);
        int p = KodaReelTheme.dp(this, 18f);
        progTv.setPadding(p, p, p, p);
        progTv.setText(AppLang.t(isThai, "กำลังประมวลผลวิดีโอด้วย GPU (0%)...", "Rendering film video via GPU (0%)..."));

        exportDialog = new AlertDialog.Builder(this)
                .setTitle("KodaReel MP4 Export")
                .setView(progTv)
                .setCancelable(false)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), (d, w) -> {
                    exporter.cancel();
                    d.dismiss();
                })
                .create();
        exportDialog.show();

        exporter.exportVideo(activeVideoUri, config, new KodaReelExporter.Callback() {
            @Override
            public void onProgress(int percent) {
                runOnUiThread(() -> progTv.setText(AppLang.t(isThai,
                        "กำลังประมวลผลวิดีโอด้วย GPU (" + percent + "%)...",
                        "Rendering film video via GPU (" + percent + "%)...")));
            }

            @Override
            public void onCompleted(Uri shareUri, String displayName) {
                runOnUiThread(() -> {
                    if (exportDialog != null && exportDialog.isShowing()) exportDialog.dismiss();
                    lastExportShareUri = shareUri;
                    Toast.makeText(MainActivity.this,
                            AppLang.t(isThai, "บันทึก MP4 สำเร็จลง Movies/KodaReel", "Saved MP4 to Movies/KodaReel"),
                            Toast.LENGTH_LONG).show();
                    if (shareAfter) shareVideoUri(shareUri);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    if (exportDialog != null && exportDialog.isShowing()) exportDialog.dismiss();
                    Toast.makeText(MainActivity.this, "Export failed: " + message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void shareVideoUri(Uri shareUri) {
        Intent s = new Intent(Intent.ACTION_SEND);
        s.setType("video/mp4");
        s.putExtra(Intent.EXTRA_STREAM, shareUri);
        s.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(s, "Share KodaReel MP4"));
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "สลับธีม: กลางคืน / สว่าง", "Toggle Dark / Light"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "ปลดล็อกฟิล์ม & 35mm Pro (" + proManager.getPriceLabel(true) + ")",
                "Unlock Pro Looks & 35mm (" + proManager.getPriceLabel(false) + ")"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: AppLang.toggleLang(this); rebuildUi(); return true;
                case 2: AppLang.toggleDark(this); rebuildUi(); return true;
                case 3: showUnlockDialog(); return true;
                case 4: proManager.restorePurchases(true); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void showUnlockDialog() {
        if (proManager.isPro()) {
            Toast.makeText(this, "KodaReel Pro active", Toast.LENGTH_SHORT).show();
            return;
        }
        if (unlockDialog != null && unlockDialog.isShowing()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastUnlockPromptMs < 600L) {
            return;
        }
        lastUnlockPromptMs = now;
        String price = proManager.getPriceLabel(isThai);
        unlockDialog = new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ปลดล็อกฟิล์ม 8mm/VHS & กรอบ 35mm", "Unlock Pro Film Looks & 35mm Frames"))
                .setMessage(AppLang.t(isThai,
                        "ฟรีโทน Natural/Portra/Peach + เนียนผิว + 1080p MP4 • ดูโฆษณาสั้นเพื่อใช้ Pro 24 ชม. หรือซื้อถาวร " + price,
                        "Free includes Natural/Portra/Peach + Skin Smooth + 1080p MP4 • Watch 1 short ad for 24h Pro access or unlock forever " + price))
                .setNegativeButton(AppLang.t(isThai, "ซื้อถาวร " + price, "Unlock Pro " + price),
                        (d, w) -> {
                            d.dismiss();
                            proManager.launchPurchaseFlow(this, isThai);
                        })
                .setPositiveButton(AppLang.t(isThai, "ดูโฆษณา 24 ชม.", "Watch Ad (24h)"), (d, w) -> {
                    d.dismiss();
                    adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                        @Override
                        public void onRewardGranted() {
                            runOnUiThread(() -> {
                                if (unlockDialog != null && unlockDialog.isShowing()) unlockDialog.dismiss();
                                proManager.grant24hProPass();
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "ปลดล็อก Pro 24 ชม. แล้ว", "Pro 24h Pass Active"),
                                        Toast.LENGTH_SHORT).show();
                                refreshTopPill();
                                rebuildControlStrip();
                            });
                        }

                        @Override
                        public void onAdUnavailable() {
                            runOnUiThread(() -> {
                                if (unlockDialog != null && unlockDialog.isShowing()) unlockDialog.dismiss();
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "โฆษณากำลังโหลด โปรดลองอีกครั้ง", "Ad loading"),
                                        Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                })
                .create();
        unlockDialog.setOnDismissListener(d -> unlockDialog = null);
        unlockDialog.show();
    }

    private void refreshTopPill() {
        if (statusPill == null) return;
        if (proManager.isPro()) statusPill.setText("PRO MP4");
        else if (proManager.canUseProLooksOrFrames()) statusPill.setText("24H PRO");
        else statusPill.setText(AppLang.t(isThai, "ส่งออกฟรี", "Free MP4"));
    }

    @Override
    protected void onDestroy() {
        if (exporter != null) exporter.cancel();
        if (proManager != null) proManager.destroy();
        super.onDestroy();
    }
}
