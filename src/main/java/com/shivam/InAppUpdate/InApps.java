package com.shivam.InAppUpdate;

import static android.app.Activity.RESULT_OK;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

import java.lang.ref.WeakReference;

/**
 * Utility entry point for Google Play in-app updates and in-app reviews.
 *
 * <p>Call {@link #inAppsReviewAndUpdate(Activity)} from an Activity's
 * {@code onCreate()}, {@link #checkForIncompleteUpdate(Activity)} from
 * {@code onResume()}, and {@link #onActivityResult(int, int, Activity)}
 * from the Activity result callback.</p>
 */
public final class InApps {

    private static final String TAG = "InApps";
    private static final String PREF_NAME = "app_preferences";
    private static final String OPEN_COUNT_KEY = "open_count";
    private static final int REVIEW_TRIGGER_COUNT = 4;
    private static final int IMMEDIATE_APP_UPDATE_REQ_CODE = 124;

    private static volatile AppUpdateManager appUpdateManager;
    private static boolean hasHandledReviewThisSession = false;
    private static WeakReference<AlertDialog> updateDialogRef = new WeakReference<>(null);

    private InApps() {
        // Utility class.
    }

    /**
     * Runs the review eligibility check and checks Google Play for an update.
     * Call this from Activity.onCreate().
     */
    public static void inAppsReviewAndUpdate(@NonNull Activity activity) {
        if (isActivityInvalid(activity)) {
            return;
        }
        requestReviewIfEligible(activity);
        checkForUpdate(activity);
    }

    /**
     * Increments the app-open counter and requests an in-app review every
     * four eligible calls. Google Play decides whether the review UI is shown.
     */
    public static void requestReviewIfEligible(@NonNull Activity activity) {
        if (isActivityInvalid(activity) || hasHandledReviewThisSession) {
            return;
        }
        hasHandledReviewThisSession = true;

        Context appContext = activity.getApplicationContext();
        int nextCount = appContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getInt(OPEN_COUNT_KEY, 0) + 1;

        if (nextCount >= REVIEW_TRIGGER_COUNT) {
            appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(OPEN_COUNT_KEY, 0)
                    .apply();
            launchReviewFlow(activity, appContext);
        } else {
            appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(OPEN_COUNT_KEY, nextCount)
                    .apply();
        }
    }

    private static void launchReviewFlow(
            @NonNull Activity activity,
            @NonNull Context appContext
    ) {
        WeakReference<Activity> activityRef = new WeakReference<>(activity);
        ReviewManager manager = ReviewManagerFactory.create(appContext);

        manager.requestReviewFlow().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w(TAG, "Failed to request in-app review flow", task.getException());
                return;
            }

            Activity targetActivity = activityRef.get();
            if (isActivityInvalid(targetActivity)) {
                return;
            }

            ReviewInfo reviewInfo = task.getResult();
            manager.launchReviewFlow(targetActivity, reviewInfo)
                    .addOnFailureListener(e ->
                            Log.w(TAG, "Failed to launch in-app review flow", e));
        });
    }

    /**
     * Checks for an available immediate update and starts it when allowed.
     * Call this from Activity.onCreate(), or use the combined method.
     */
    public static void checkForUpdate(@NonNull Activity activity) {
        if (isActivityInvalid(activity) || isUpdateDialogShowing()) {
            return;
        }

        WeakReference<Activity> activityRef = new WeakReference<>(activity);
        AppUpdateManager manager = getAppUpdateManager(activity);

        manager.getAppUpdateInfo()
                .addOnSuccessListener(appUpdateInfo -> {
                    Activity targetActivity = activityRef.get();
                    if (isActivityInvalid(targetActivity) || isUpdateDialogShowing()) {
                        return;
                    }

                    AppUpdateOptions options =
                            AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE);
                    int availability = appUpdateInfo.updateAvailability();

                    boolean shouldStartImmediateUpdate =
                            (availability == UpdateAvailability.UPDATE_AVAILABLE
                                    && appUpdateInfo.isUpdateTypeAllowed(options))
                                    || availability
                                    == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS;

                    if (shouldStartImmediateUpdate) {
                        startImmediateUpdate(manager, appUpdateInfo, targetActivity, options);
                    }
                })
                .addOnFailureListener(e -> Log.w(TAG, "Failed to check for app updates", e));
    }

    /**
     * Resumes an immediate update interrupted by process or Activity recreation.
     * Call this from Activity.onResume().
     */
    public static void checkForIncompleteUpdate(@NonNull Activity activity) {
        if (isActivityInvalid(activity) || isUpdateDialogShowing()) {
            return;
        }

        WeakReference<Activity> activityRef = new WeakReference<>(activity);
        AppUpdateManager manager = getAppUpdateManager(activity);

        manager.getAppUpdateInfo()
                .addOnSuccessListener(appUpdateInfo -> {
                    Activity targetActivity = activityRef.get();
                    if (isActivityInvalid(targetActivity) || isUpdateDialogShowing()) {
                        return;
                    }

                    if (appUpdateInfo.updateAvailability()
                            == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        AppUpdateOptions options =
                                AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE);
                        startImmediateUpdate(manager, appUpdateInfo, targetActivity, options);
                    }
                })
                .addOnFailureListener(e ->
                        Log.w(TAG, "Failed to check for incomplete updates", e));
    }

    /**
     * Pass Activity result values to this method from the Activity's result callback.
     */
    public static void onActivityResult(
            int requestCode,
            int resultCode,
            @NonNull Activity activity
    ) {
        if (requestCode != IMMEDIATE_APP_UPDATE_REQ_CODE || resultCode == RESULT_OK) {
            return;
        }
        if (isActivityInvalid(activity)) {
            return;
        }

        showUpdateRequiredDialog(activity);
    }

    private static void startImmediateUpdate(
            @NonNull AppUpdateManager manager,
            @NonNull AppUpdateInfo appUpdateInfo,
            @NonNull Activity activity,
            @NonNull AppUpdateOptions options
    ) {
        try {
            boolean started = manager.startUpdateFlowForResult(
                    appUpdateInfo,
                    activity,
                    options,
                    IMMEDIATE_APP_UPDATE_REQ_CODE
            );
            if (!started) {
                Log.w(TAG, "Immediate update flow could not be started");
            }
        } catch (IntentSender.SendIntentException e) {
            Log.e(TAG, "Failed to start immediate update flow", e);
        }
    }

    private static void showUpdateRequiredDialog(@NonNull Activity activity) {
        dismissExistingUpdateDialog();

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Update required")
                .setMessage("A new version of this app is available. Please update to continue.")
                .setPositiveButton("Update now", (d, which) -> {
                    openAppInPlayStore(activity);
                    activity.finishAffinity();
                })
                .setNegativeButton("Exit", (d, which) -> activity.finishAffinity())
                .setCancelable(false)
                .create();

        updateDialogRef = new WeakReference<>(dialog);
        dialog.show();
    }

    private static void openAppInPlayStore(@NonNull Context context) {
        String packageName = context.getPackageName();
        Intent marketIntent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=" + packageName)
        );
        marketIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(marketIntent);
        } catch (ActivityNotFoundException e) {
            Intent webIntent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + packageName)
            );
            webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(webIntent);
            } catch (ActivityNotFoundException webException) {
                Log.w(TAG, "No application available to open Play Store link", webException);
            }
        }
    }

    @NonNull
    private static AppUpdateManager getAppUpdateManager(@NonNull Context context) {
        if (appUpdateManager == null) {
            synchronized (InApps.class) {
                if (appUpdateManager == null) {
                    appUpdateManager = AppUpdateManagerFactory.create(
                            context.getApplicationContext()
                    );
                }
            }
        }
        return appUpdateManager;
    }

    private static boolean isUpdateDialogShowing() {
        AlertDialog dialog = updateDialogRef.get();
        return dialog != null && dialog.isShowing();
    }

    private static void dismissExistingUpdateDialog() {
        AlertDialog dialog = updateDialogRef.get();
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        updateDialogRef.clear();
    }

    private static boolean isActivityInvalid(@Nullable Activity activity) {
        return activity == null || activity.isFinishing() || activity.isDestroyed();
    }
}
