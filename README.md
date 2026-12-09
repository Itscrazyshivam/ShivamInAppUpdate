# Shivam In-App Update SDK

A lightweight Android library for **Google Play In-App Updates** and **Google Play In-App Reviews**, written in Java.

The SDK provides a small utility API to check for immediate updates, resume interrupted update flows, handle update cancellation, redirect users to the Play Store, and request in-app reviews based on app-open frequency.

## Features

- **Immediate in-app updates:** Checks for updates and starts the Google Play immediate update flow when allowed.
- **Incomplete update recovery:** Checks for an interrupted immediate update from `onResume()`.
- **Update cancellation handling:** Displays a non-cancelable Material dialog when the immediate update flow is canceled or returns an unsuccessful result.
- **Play Store fallback:** Opens the app's Play Store listing, with an HTTPS fallback when the Play Store app is unavailable.
- **In-app reviews:** Requests the Google Play review flow through the Play In-App Review API.
- **Review frequency:** Requests a review after four eligible app-open calls. Google Play controls whether the review UI is actually displayed.
- **Lifecycle-aware callbacks:** Uses weak Activity references and checks Activity state before using it.

## Installation

### 1. Add JitPack

In your project-level `settings.gradle`:

```gradle
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### 2. Add the dependency

In your app-level `build.gradle`:

```gradle
dependencies {
    implementation 'com.github.Itscrazyshivam:ShivamInAppUpdate:1.0.1'
}
```

For the latest published version, check the [GitHub Releases](https://github.com/Itscrazyshivam/ShivamInAppUpdate/releases) page or [JitPack](https://jitpack.io/#Itscrazyshivam/ShivamInAppUpdate).

## Usage

### 1. Initialize in `onCreate()`

Call the combined method from your Activity's `onCreate()`:

```java
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.shivam.InAppUpdate.InApps;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        InApps.inAppsReviewAndUpdate(this);
    }
}
```

This checks for an available immediate update and increments the review eligibility counter.

### 2. Resume incomplete updates in `onResume()`

```java
@Override
protected void onResume() {
    super.onResume();
    InApps.checkForIncompleteUpdate(this);
}
```

This checks whether Google Play reports an immediate update as `DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS` and attempts to resume it.

### 3. Handle the update result

The SDK uses request code `124`. Forward Activity results to the SDK:

```java
@Override
protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
) {
    super.onActivityResult(requestCode, resultCode, data);
    InApps.onActivityResult(requestCode, resultCode, this);
}
```

When the immediate update flow is canceled or does not return `RESULT_OK`, the SDK displays an update-required dialog. Selecting **Update now** opens the Play Store listing; selecting **Exit** closes the current app task.

### Complete Activity example

```java
package com.example.myapp;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.shivam.InAppUpdate.InApps;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        InApps.inAppsReviewAndUpdate(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        InApps.checkForIncompleteUpdate(this);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);
        InApps.onActivityResult(requestCode, resultCode, this);
    }
}
```

## Available methods

| Method | Description |
|---|---|
| `inAppsReviewAndUpdate(Activity)` | Combined entry point. Checks review eligibility and checks for an update. |
| `checkForUpdate(Activity)` | Checks for and starts an immediate update when Google Play allows it. |
| `checkForIncompleteUpdate(Activity)` | Resumes an immediate update interrupted by process or Activity recreation. Call from `onResume()`. |
| `onActivityResult(int, int, Activity)` | Handles the result of the immediate update flow. |
| `requestReviewIfEligible(Activity)` | Updates the app-open counter and requests an in-app review when the threshold is reached. |

## Dependencies

The library declares these dependencies and resolves them through Gradle:

- Google Play App Update: `com.google.android.play:app-update:2.1.0`
- Google Play Review: `com.google.android.play:review:2.0.2`
- Material Components: `com.google.android.material:material:1.14.0`
- AndroidX AppCompat and annotations

Do not add duplicate dependencies unless your project needs to pin a specific version.

## Important notes

- In-app updates and reviews require Google Play services and a Play-distributed app.
- Test update flows using an app installed from an eligible Google Play testing track. Sideloaded builds generally cannot exercise the normal Play update flow.
- Google Play determines update availability and whether an update type is allowed.
- Google Play controls review prompt eligibility and quota. A successful review-flow request does **not** guarantee that a review dialog will appear.
- The current SDK uses **IMMEDIATE** update mode.
- The review counter is stored in app-private `SharedPreferences` under `app_preferences` and resets when the threshold of four is reached.
- The update-cancellation dialog is intentionally non-cancelable and its actions close the current app task.

## License

This project is distributed under the MIT License. See [LICENSE](LICENSE).

## Developer

**Shivam Raj**

- GitHub: [@Itscrazyshivam](https://github.com/Itscrazyshivam)

If this SDK is useful, consider giving the repository a ⭐.
