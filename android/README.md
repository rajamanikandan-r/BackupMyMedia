# BackupMyMedia — Android App

Native Android photo viewer and sync client for the BackupMyMedia Flask backend.

## Features

- **Sign in with Google** — same allowlist as the web app
- **Photo gallery** — paginated grid with tag filtering (location, year, camera, user tags)
- **Photo detail** — full-resolution image, EXIF metadata, tags
- **Device sync** — scans device photos, skips already-uploaded files (MD5 check), uploads new ones in background

---

## Building (CI — recommended)

The APK is built automatically by GitHub Actions on every push to `main`/`master` that touches the `android/` folder. You can also trigger a build manually from the **Actions** tab.

### One-time setup: add GitHub secrets

Go to your repo → **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret name | Value |
|---|---|
| `BASE_URL` | Your Cloud Run URL, e.g. `https://my-app-abc123-uc.a.run.app` |
| `GOOGLE_WEB_CLIENT_ID` | The **web** OAuth client ID from Google Cloud Console (not the Android one) |

### Download the APK

After a successful build: **Actions tab → latest "Build Android APK" run → Artifacts → app-debug-N**.

Download the zip, extract `app-debug.apk`, then sideload:

```bash
adb install app-debug.apk
```

You need `adb` on your machine. It's part of [Android Platform Tools](https://developer.android.com/studio/releases/platform-tools) — a small standalone download, no Android Studio needed.

---

## Backend setup (new API endpoints)

The Flask backend now exposes a JSON API under `/api/`. Two environment variables were added:

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Secret key for signing JWTs (set a long random string in production) |
| `GOOGLE_ANDROID_CLIENT_ID` | Optional — the Android OAuth client ID, used to validate the audience of Google ID tokens. If omitted, any audience is accepted as long as the email is in the allowlist. |

Add these to your Cloud Run environment variables or `.env` file.

### New endpoints summary

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/google` | None | Exchange Google ID token for app JWT |
| `GET` | `/api/photos` | Bearer JWT | Paginated photo list, optional `?tags=` filter |
| `GET` | `/api/tags` | Bearer JWT | Tag groups (location/year/camera/user) |
| `POST` | `/api/upload` | Bearer JWT | Upload photos (multipart/form-data) |
| `POST` | `/api/hashes` | Bearer JWT | Check which MD5 hashes already exist |

---

## Google Sign-In setup

The Android app uses [Google Sign-In for Android](https://developers.google.com/identity/sign-in/android/start-integrating). You need to register an **Android OAuth client** in Google Cloud Console:

1. Cloud Console → APIs & Services → Credentials → Create Credential → OAuth client ID
2. Application type: **Android**
3. Package name: `com.backupmymedia.app`
4. SHA-1: get it with `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
5. The **Web client ID** (`GOOGLE_WEB_CLIENT_ID`) is the same one already used by the Flask web app — look in your existing Cloud Console credentials.

---

## Project structure

```
android/
├── app/src/main/
│   ├── java/com/backupmymedia/app/
│   │   ├── BackupMyMediaApp.kt        # Application class (Hilt + WorkManager)
│   │   ├── MainActivity.kt
│   │   ├── data/
│   │   │   ├── api/                   # Retrofit service + auth interceptor
│   │   │   ├── model/                 # Kotlin data classes (serializable)
│   │   │   ├── repository/            # PhotoRepository, TokenRepository
│   │   │   └── sync/SyncWorker.kt     # Background upload worker
│   │   ├── di/AppModule.kt            # Hilt DI bindings
│   │   ├── ui/
│   │   │   ├── login/                 # LoginScreen + ViewModel
│   │   │   ├── gallery/               # GalleryScreen + PhotoDetailScreen + ViewModel
│   │   │   ├── sync/                  # SyncScreen + ViewModel
│   │   │   ├── navigation/            # NavHost + auth state
│   │   │   └── theme/                 # Material You theme
│   │   └── util/Md5Util.kt
│   ├── AndroidManifest.xml
│   └── res/
├── gradle/
│   ├── libs.versions.toml             # Version catalog
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```
