# My Teleprompter Cam

Android Studio project for a simple camera + scrolling teleprompter app.

## Features
- Front/back camera preview
- Editable Hindi/English script
- Auto-scrolling text with speed control
- Text size controls
- Video recording to `Movies/My Teleprompter Cam`
- Camera and microphone runtime permissions

## Build the APK
1. Install Android Studio (a recent version) and Android SDK 35.
2. Open this folder in Android Studio.
3. Allow Gradle to sync and download dependencies (internet required).
4. Connect an Android phone or use an emulator with camera support.
5. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
6. Android Studio will show the generated APK location.

Package: `com.example.mytelepromptercam`

## Notes
- This project is a starter implementation. It has not been built or device-tested in this environment.
- CameraX records the camera preview stream. The scrolling script is an on-screen reading overlay; on some devices the camera recording output may not include that overlay. If you need the script text permanently embedded into the recorded video, that requires a more advanced video-compositing implementation.
- For a physical phone, grant Camera and Microphone permissions when prompted.
