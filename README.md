# AI Smart Teacher — Android starter project

This is the first Android project foundation for the requested study app.

## Included in this starter
- Education levels: HS 1st/2nd Year, Degree years, Diploma years, Other/Advanced
- Subject selection including English, Assamese, Advanced Assamese, Political Science, Geography, Education and more
- Chapter image selection from the phone gallery
- Gemini API settings (API key + model ID)
- AI prompt: explain every subject in Assamese; generate English Q&A in English and Assamese-subject Q&A in Assamese
- Separate sections requested in the prompt: chapter Q&A, exam-important Q&A, very short, short, long, MCQ, definitions and revision
- Local study history saved on the device

## Build
Open this folder in Android Studio, allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).

Requirements:
- Android Studio with JDK 17
- Android SDK 35
- Internet connection for Gemini API

## Gemini API
Create a Gemini API key in Google AI Studio and paste it into API Settings inside the app.
The default model ID is `gemini-2.0-flash`; change it in settings if your account supports a different current model.

## Important limitations of this first starter
- Photo input currently selects one image at a time. Multi-page chapter upload, camera capture, PDF export, and richer history search are planned next.
- The "exam-important" section is AI-generated from the uploaded chapter. A real 99% exam prediction cannot be guaranteed. For syllabus- and past-paper-based prioritization, add the correct board/course and past question papers.
- API key is stored locally in app preferences for this prototype. Do not publish this build publicly with a personal key embedded in it. A secure backend is recommended before public release.
- This is Android source code, not a precompiled APK. It must be built with Android build tools.


## Build APK using GitHub Actions (phone-friendly cloud build)
1. Extract this ZIP on your phone.
2. Upload the extracted project files and folders to a new GitHub repository (not the ZIP file itself).
3. Keep `.github/workflows/build-apk.yml` in the repository.
4. Open the repository's Actions tab. Run "Build AI Smart Teacher APK" (or wait for the push build).
5. When the run succeeds, open its Artifacts section and download `AI-Smart-Teacher-debug-apk`.
6. Extract the downloaded artifact ZIP and install `app-debug.apk` on your Android phone.

The cloud workflow installs JDK 17, Android SDK 35, and Gradle 8.9. A successful cloud build is required before an APK exists.
