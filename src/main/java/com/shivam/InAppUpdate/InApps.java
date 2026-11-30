package com.shivam.InAppUpdate;

import static android.app.Activity.RESULT_OK;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

public class InApps {
    // Combined method for review logic: Increment open count and show review
    private static void handleAndShowReview(Activity activity) {
        if(activity.isFinishing() || activity.isDestroyed()) return;


        // Define SharedPreferences and key for open count
        String PREF_NAME = "app_preferences";
        String OPEN_COUNT_KEY = "open_count";

        // Retrieve and increment the open count
        SharedPreferences prefs = activity.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int currentCount = prefs.getInt(OPEN_COUNT_KEY, 0);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(OPEN_COUNT_KEY, currentCount + 1);
        editor.apply();


        // Show the review if it is the 5th time the app is opened
        if (currentCount + 1 > 4) {
            editor.putInt(OPEN_COUNT_KEY, 0);
            editor.apply();


            activity.runOnUiThread(() -> {
                ReviewManager manager = ReviewManagerFactory.create(activity);
                manager.requestReviewFlow()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                ReviewInfo reviewInfo = task.getResult();
                                manager.launchReviewFlow(activity, reviewInfo)
                                        .addOnCompleteListener(flow -> {
                                        });

                            }
                        });

            });


        }
    }


    //In App Update
    private static AppUpdateManager appUpdateManager;
    private static final int IMMEDIATE_APP_UPDATE_REQ_CODE = 124;

    private static void inAppUpdate(Activity activity) {
        appUpdateManager = AppUpdateManagerFactory.create(activity);
        Task<AppUpdateInfo> appUpdateInfoTask = appUpdateManager.getAppUpdateInfo();

        appUpdateInfoTask.addOnSuccessListener(appUpdateInfo -> {
            if ((appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE))
                    || appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                try {
                    appUpdateManager.startUpdateFlowForResult(
                            appUpdateInfo,
                            AppUpdateType.IMMEDIATE,
                            activity,
                            IMMEDIATE_APP_UPDATE_REQ_CODE
                    );
                } catch (IntentSender.SendIntentException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public static void onActivityResult(int requestCode, int resultCode, Activity activity) {
        if (requestCode == IMMEDIATE_APP_UPDATE_REQ_CODE) {
            if (resultCode != RESULT_OK) {
                // Show a dialog or take appropriate action if the update is canceled or failed.
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Update Required")
                        .setMessage("A new version of the app is available with important updates. Please update to continue.")
                        .setPositiveButton("Update Now", (dialog, which) -> {
                            // Optionally redirect to Play Store for a manual update.
                            try{
                                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id="+activity.getPackageName())));
                            } catch (ActivityNotFoundException e){
                                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id="+activity.getPackageName())));
                            }
                            activity.finishAffinity();
                        })
                        .setNegativeButton("Cancel", (dialog, which) ->{
                            activity.finishAffinity();
                        })
                        .setCancelable(false)
                        .show();


            }
        }
    }

    // Call this in onResume of the activity to handle incomplete updates
    public static void checkForIncompleteUpdate(Activity activity) {
        if (appUpdateManager != null) {
            appUpdateManager.getAppUpdateInfo().addOnSuccessListener(appUpdateInfo -> {
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    try {
                        appUpdateManager.startUpdateFlowForResult(
                                appUpdateInfo,
                                AppUpdateType.IMMEDIATE,
                                activity,
                                IMMEDIATE_APP_UPDATE_REQ_CODE
                        );


                    } catch (IntentSender.SendIntentException e) {
                        e.printStackTrace();
                    }
                }else {
                    handleAndShowReview(activity);
                }
            });
        }
    }

    public static void inAppsReviewAndUpdate(Activity activity){
        handleAndShowReview(activity);
        inAppUpdate(activity);
    }
}
