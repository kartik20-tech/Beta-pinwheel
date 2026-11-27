# Beta pinwheel

Android WebView app generated from HTML.

## Build the APK
1. Push this folder to a GitHub repository.
2. Open Actions, run "Build APK", download app-debug.apk from the Releases page.
Or open the folder in Android Studio and run it.

## Push notifications
1. Create a Firebase project and add an Android app with package `com.pinwheel.app`.
2. Put `google-services.json` in the `app` folder before building.
3. In Firebase Console, open Messaging, send a notification and target the topic `all`.

## JavaScript bridge
`Android.toast(text)`, `Android.vibrate(ms)`, `Android.share(text)`, `Android.getToken()`
