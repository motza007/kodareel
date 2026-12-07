package com.pmdeveloper.kodareel;

import android.app.Activity;
import android.content.Context;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

public class AdMobRewardedManager {

    public static final String REWARDED_AD_UNIT_ID = "ca-app-pub-9345246520898076/3441665831";

    public interface RewardCallback {
        void onRewardGranted();
        void onAdUnavailable();
    }

    private final Context appContext;
    private RewardedAd rewardedAd;
    private boolean initialized;
    private boolean loading;

    public AdMobRewardedManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void initAndRequestConsent(Activity activity) {
        if (initialized) {
            preload();
            return;
        }
        ConsentRequestParameters params = new ConsentRequestParameters.Builder().build();
        ConsentInformation consentInfo = UserMessagingPlatform.getConsentInformation(activity);
        consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                        activity,
                        formError -> initMobileAds()
                ),
                requestConsentError -> initMobileAds()
        );
    }

    private void initMobileAds() {
        if (initialized) return;
        initialized = true;
        MobileAds.initialize(appContext, status -> preload());
    }

    public void preload() {
        if (rewardedAd != null || loading) return;
        loading = true;
        RewardedAd.load(appContext, REWARDED_AD_UNIT_ID, new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(RewardedAd ad) {
                        rewardedAd = ad;
                        loading = false;
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError error) {
                        rewardedAd = null;
                        loading = false;
                    }
                });
    }

    public void showRewarded(Activity activity, RewardCallback callback) {
        if (rewardedAd == null) {
            preload();
            if (callback != null) callback.onAdUnavailable();
            return;
        }
        final boolean[] earned = {false};
        final boolean[] settled = {false};
        rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                rewardedAd = null;
                preload();
                if (!earned[0] && !settled[0] && callback != null) {
                    settled[0] = true;
                    callback.onAdUnavailable();
                }
            }

            @Override
            public void onAdFailedToShowFullScreenContent(AdError adError) {
                rewardedAd = null;
                preload();
                if (!settled[0] && callback != null) {
                    settled[0] = true;
                    callback.onAdUnavailable();
                }
            }
        });
        rewardedAd.show(activity, rewardItem -> {
            earned[0] = true;
            if (!settled[0] && callback != null) {
                settled[0] = true;
                callback.onRewardGranted();
            }
        });
    }
}
