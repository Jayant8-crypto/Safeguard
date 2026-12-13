# FocusGuard — Android personal app restriction prototype

A native Java Android app to voluntarily restrict Instagram, Snapchat and Facebook (including Instagram Lite and Facebook Lite). No internet permission, account, ads or root access. Settings are stored locally. The accessibility service observes window-state package names only; it does not retrieve screen content, text, messages or passwords. It returns the user to the home screen when a selected app is restricted. The user can always disable the service or pause restrictions.

## Build an APK on Windows

1. Install Android Studio from the official Android developer website. In SDK Manager install Android SDK Platform 35 and Android SDK Build-Tools.
2. Extract this ZIP and open the `FocusGuard` folder as a project in Android Studio. Use JDK 17 (Android Studio's embedded JDK is suitable when compatible with AGP 8.7.3). Set Gradle to version 8.9. Allow Gradle sync to fetch the Android Gradle plugin.
3. Select **Build > Generate App Bundles or APKs > Generate APKs** (menu wording may vary). The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

If Android Studio asks for a Gradle wrapper, install Gradle 8.9 locally, then run these commands in the project directory (PowerShell):

```powershell
gradle wrapper --gradle-version 8.9
.\gradlew.bat assembleDebug
```

The wrapper binaries are not bundled. The first build requires network access for Gradle and SDK dependencies. Android Studio creates `local.properties` for the local Android SDK; do not commit it.

## Use the app

- Install your own generated debug APK on a personal test device using Android Studio's Run button or Android's normal installation flow.
- Open FocusGuard. Choose the apps you want restricted. Enable its accessibility service from the app's permission button if you are comfortable granting this permission. If Android does not permit it, leave it disabled; availability varies by installation method and device policy.
- Choose Always block, a daily schedule, a focus session, or a per-app daily time limit. Usage access is optional unless you want daily limits. Turn on Enable restrictions.
- Open a selected app to test. Under an active restriction, FocusGuard should return you to the launcher and show a brief message. You can turn off Enable restrictions or disable the accessibility service at any time. The app never blocks Android Settings or other apps.

## Manual verification checklist (not yet executed)

- Master switch off: all social apps open normally.
- Always block: selected apps return to Home; unselected apps remain usable.
- Focus timer: starts, ends manually, and stops blocking when the deadline expires unless another rule is active.
- Schedule: tests both daytime and across-midnight windows.
- Daily cap: with usage access, usage estimate updates when reopening the dashboard; check that the cap takes effect when reached.
- Permissions revoked: accessibility blocking stops; daily limits do not apply without usage access.
- Restart the device and verify settings persist; service restart depends on Android and device vendor.
- Ensure phone, Settings, launcher and other essential apps remain accessible.

## Known limitations

This is uncompiled, untested source code, not a signed APK or a Play Store-ready release. Requires Android 8+ (API 26). Built with a native Android Java UI instead of Compose to reduce dependency complexity. Accessibility events can be delayed or missed, especially during split-screen, overlays, OEM background restrictions, cloned apps and work profiles. Daily usage is a best-effort estimate based on Android usage events, not exact billing-grade accounting. Browser websites, Messenger, and alternate packages are not restricted. No bypass-prevention, uninstall protection or remote control is included. Device-owner consent and normal permission controls are required.

## Build without Android Studio using GitHub Actions

Create a new repository (private is fine), and upload the **contents** of the `FocusGuard` folder to the repository root, including the hidden `.github` folder. The repository root must contain `settings.gradle`, `app/`, and `.github/workflows/build-apk.yml`. Enable GitHub Actions for the repository if needed. Open the Actions tab, choose **Build FocusGuard APK**, and select **Run workflow** (a push to main or master also triggers it). After a successful run, download the **FocusGuard-APK** artifact from the run summary and extract its ZIP to obtain `FocusGuard.apk`. This workflow has not been executed in the authoring environment. The APK is debug-signed for personal testing, not for production distribution.

On Windows with Gradle 8.9 (or a generated wrapper), JDK 17 and the Android SDK already configured, run `BUILD_APK.bat` from the project root to copy the generated APK to `FocusGuard.apk` in the same folder. Neither method bypasses Android permissions or device policies.
