# InApps Android SDK

A lightweight Android SDK that combines **Google Play In-App Updates** and **Google Play In-App Reviews** into a single easy-to-use Java utility class.

With just one method call, you can handle immediate app updates and automatically request in-app reviews based on app launch frequency.

## ✨ Features

- **In-App Updates:** Automatically checks for available updates using Google Play Core.
- **Immediate Updates:** Starts an immediate update flow when an update is available.
- **Update Recovery:** Handles incomplete updates when the activity resumes.
- **Update Cancellation Handling:** Displays a non-cancelable Material Dialog if the user cancels or fails an update.
- **Play Store Redirect:** Redirects users to the Play Store for manual updates.
- **In-App Reviews:** Uses the Google Play In-App Review API.
- **Smart Review Frequency:** Requests a review after every 5 app openings.
- **Simple Integration:** Integrate both features using a single method.

## 📦 Installation

### 1. Add JitPack repository

Add the JitPack repository to your project's `settings.gradle` file:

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

### 2. Add SDK dependency

Add the following dependency to your app-level `build.gradle`:

```gradle
dependencies {
    implementation 'com.github.Itscrazyshivam:InApps:1.0.0'
}
```

Replace the version with the latest release available on GitHub/JitPack.

## 🚀 Usage

### 1. Initialize InApps

Call `inAppsReviewAndUpdate()` inside your Activity's `onCreate()` method.

```java
import com.shivam.InAppUpdate.InApps;

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    InApps.inAppsReviewAndUpdate(this);
}
```

This method automatically:
- Checks for available immediate updates.
- Starts the update process if an update is available.
- Tracks app openings for review requests.

### 2. Handle Activity Result

Override `onActivityResult()` in your Activity and pass the result to the SDK.

```java
@Override
protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);

    InApps.onActivityResult(requestCode, resultCode, this);
}
```

### 3. Handle Incomplete Updates

Call `checkForIncompleteUpdate()` inside your Activity's `onResume()` method.

```java
@Override
protected void onResume() {
    super.onResume();

    InApps.checkForIncompleteUpdate(this);
}
```

This ensures that an interrupted immediate update flow can be resumed.

## 🛠 Complete Activity Example

```java
package com.example.myapp;

import android.os.Bundle;
import android.content.Intent;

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

## 📚 Required Dependencies

The SDK uses the following Android libraries:

```gradle
dependencies {
    implementation 'com.google.android.play:app-update:2.1.0'
    implementation 'com.google.android.play:review:2.0.2'

    implementation 'com.google.android.material:material:1.12.0'
}
```

**Note:** Check your SDK's Gradle configuration for the actual dependency versions. Avoid adding duplicate dependencies if they are already included transitively.

## ⚙️ How It Works

### In-App Update Flow

1. The SDK checks whether an update is available.
2. If an immediate update is allowed, Google Play launches the update interface.
3. If the user completes the update, the app continues normally.
4. If the update is canceled or fails, a dialog asks the user to update.
5. If an update was interrupted, the SDK attempts to resume it in `onResume()`.

### In-App Review Flow

1. The SDK maintains an app opening counter using SharedPreferences.
2. Each invocation increments the counter.
3. When the counter reaches 5, the SDK requests an in-app review.
4. The counter resets after the review request is triggered.

**Important:** Google Play controls when and whether the review dialog is actually displayed. Calling the review API does not guarantee that the user will see a review prompt.

## ⚠️ Important Notes

- In-app updates and reviews work through Google Play.
- Test update functionality using an app distributed through Google Play testing tracks.
- Immediate updates must be supported and allowed by Google Play.
- Review prompts are subject to Google's quota and eligibility rules.
- The SDK currently uses immediate update mode.
- The update cancellation dialog finishes the current app task when the user chooses either option.

## 📄 License

This project is available under the MIT License.

See the [LICENSE](LICENSE) file for details.

## 👨‍💻 Developer

**Shivam Raj**

- GitHub: [@Itscrazyshivam](https://github.com/Itscrazyshivam)

If you find this SDK useful, consider giving the repository a ⭐ on GitHub!