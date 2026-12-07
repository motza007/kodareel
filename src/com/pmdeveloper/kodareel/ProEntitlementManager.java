package com.pmdeveloper.kodareel;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.Collections;
import java.util.List;

/**
 * Google Play Billing 8.0.0 INAPP Manager for KodaReel (`kodareel_pro_lifetime`, ฿49 / $1.49).
 */
public class ProEntitlementManager implements PurchasesUpdatedListener {

    public static final String SKU_PRO_LIFETIME = "kodareel_pro_lifetime";
    private static final String PREFS = "kodareel_pro";
    private static final String KEY_IS_PRO = "is_pro";
    private static final String KEY_PASS_UNTIL = "pro_pass_until";

    public interface Callback {
        void onStateChanged(boolean isPro, String priceLabel, String statusMessage);
    }

    private final SharedPreferences prefs;
    private final BillingClient billingClient;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Callback callback;
    private ProductDetails cachedProductDetails;
    private String localizedPrice = "";

    public ProEntitlementManager(Context context, Callback callback) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.callback = callback;
        this.billingClient = BillingClient.newBuilder(context.getApplicationContext())
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .build();
        startConnection();
    }

    public boolean isPro() {
        return prefs.getBoolean(KEY_IS_PRO, false);
    }

    public boolean canUseProLooksOrFrames() {
        return isPro() || System.currentTimeMillis() < prefs.getLong(KEY_PASS_UNTIL, 0L);
    }

    public void grant24hProPass() {
        long until = System.currentTimeMillis() + 24L * 60L * 60L * 1000L;
        prefs.edit().putLong(KEY_PASS_UNTIL, until).apply();
    }

    public String getPriceLabel(boolean thai) {
        if (!localizedPrice.isEmpty()) return localizedPrice;
        return thai ? "฿49" : "$1.49";
    }

    private void setProCached(boolean pro) {
        prefs.edit().putBoolean(KEY_IS_PRO, pro).apply();
    }

    public void startConnection() {
        if (billingClient.isReady()) {
            queryProductDetails();
            restorePurchases(false);
            return;
        }
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                    queryProductDetails();
                    restorePurchases(false);
                }
            }
            @Override public void onBillingServiceDisconnected() {}
        });
    }

    private void queryProductDetails() {
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(Collections.singletonList(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(SKU_PRO_LIFETIME)
                                .setProductType(BillingClient.ProductType.INAPP)
                                .build()))
                .build();
        billingClient.queryProductDetailsAsync(params, (billingResult, result) -> {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && result != null) {
                List<ProductDetails> list = result.getProductDetailsList();
                if (list != null && !list.isEmpty()) {
                    cachedProductDetails = list.get(0);
                    ProductDetails.OneTimePurchaseOfferDetails offer = cachedProductDetails.getOneTimePurchaseOfferDetails();
                    if (offer != null && offer.getFormattedPrice() != null) {
                        localizedPrice = offer.getFormattedPrice();
                    }
                    notifyCallback(null);
                }
            }
        });
    }

    public void launchPurchaseFlow(Activity activity, boolean thai) {
        if (!billingClient.isReady() || cachedProductDetails == null) {
            startConnection();
            notifyCallback(thai
                    ? "กำลังเชื่อมต่อ Google Play โปรดลองอีกครั้งในครู่เดียว"
                    : "Connecting to Google Play, please retry shortly.");
            return;
        }
        BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(cachedProductDetails)
                                .build()))
                .build();
        billingClient.launchBillingFlow(activity, flowParams);
    }

    public void restorePurchases(boolean notifyIfNone) {
        if (!billingClient.isReady()) {
            if (notifyIfNone) notifyCallback("Google Play unavailable");
            return;
        }
        billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                (billingResult, purchases) -> {
                    boolean found = false;
                    if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
                        for (Purchase p : purchases) {
                            if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
                                    && p.getProducts().contains(SKU_PRO_LIFETIME)) {
                                found = true;
                                acknowledgeIfNeeded(p);
                            }
                        }
                    }
                    if (found) {
                        setProCached(true);
                        notifyCallback("KodaReel Pro restored");
                    } else if (notifyIfNone) {
                        notifyCallback("No prior Pro purchase found");
                    }
                });
    }

    private void acknowledgeIfNeeded(Purchase purchase) {
        if (purchase.isAcknowledged()) return;
        billingClient.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.getPurchaseToken()).build(),
                r -> {});
    }

    @Override
    public void onPurchasesUpdated(BillingResult billingResult, List<Purchase> purchases) {
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase p : purchases) {
                if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED
                        && p.getProducts().contains(SKU_PRO_LIFETIME)) {
                    acknowledgeIfNeeded(p);
                    setProCached(true);
                    notifyCallback("KodaReel Pro unlocked");
                }
            }
        }
    }

    private void notifyCallback(String msg) {
        if (callback == null) return;
        mainHandler.post(() -> callback.onStateChanged(isPro(), localizedPrice, msg));
    }

    public void destroy() {
        callback = null;
        billingClient.endConnection();
    }
}
