# 📱 ReCloth

### ✨ Cloth Recycling Made Easy

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![API](https://img.shields.io/badge/API-24%2B-brightgreen.svg)](https://developer.android.com/about/versions/nougat)
[![Version](https://img.shields.io/badge/Version-1.1.0-orange.svg)](https://github.com/ShankhanilSaha/ReCloth/releases)

---

## 🎯 About

**ReCloth** helps people recycle or donate clothes they no longer wear, and rewards them with
**Green Points** they can spend on sustainable and pre-loved fashion in the in-app store.

## 📸 Screenshots

<div align="center">
  <img src="Demo_ReCloth/HomeScreen.png" alt="Home: Green Points store with categories" width="240">
  <img src="Demo_ReCloth/DarkMode.png" alt="Home in dark mode" width="240">
  <img src="Demo_ReCloth/RecycleScreen.png" alt="Recycle screen" width="240">
  <img src="Demo_ReCloth/DropOffSearch.png" alt="Drop-off points near you in Google Maps" width="240">
  <img src="Demo_ReCloth/Login2.png" alt="Sign in with Google" width="240">
</div>

---

## ⭐ Features

- 🔐 **Google Sign-In** with Credential Manager + Firebase Auth. Returning users go straight in; sign out from the account menu.
- 🛍️ **Green Points store**: eight categories (shirts to salwaar), browsable in a responsive grid.
- ♻️ **Find drop-off points**: opens Maps searching for clothing donation and recycling near you. Approximate location is optional and only used to centre the search.
- 🌗 **Light and dark themes**, edge-to-edge layout, and support for rotation, landscape and large fonts.

## 🛠️ Tech Stack

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Navigation Compose** with type-safe routes
- **ViewModel + StateFlow**, state saved across process death
- **Firebase Auth** + **Credential Manager** (Sign in with Google)
- **Coil** for image loading, **kotlinx.serialization** for the bundled catalog
- **JUnit** + **kotlinx-coroutines-test** unit tests

```
app/src/main/java/com/example/recloth/
├── ReClothApp.kt          # Application + AppContainer (app-wide singletons)
├── MainActivity.kt
├── data/
│   ├── auth/              # AuthRepository (Credential Manager → Firebase)
│   └── catalog/           # Category, Product, parser, asset-backed repository
└── ui/
    ├── navigation/        # NavHost + routes
    ├── login/ home/ recycle/
    └── theme/             # Colour scheme, typography, status-bar helper
```

---

## 🚀 Getting Started

### Prerequisites

- Android Studio (Ladybug or newer)
- JDK 17 or 21 for Gradle. Android Studio's bundled JBR works; JDK 25 doesn't yet work with Gradle 8.13.
- Android SDK Platform 36

### Build and run

```bash
git clone https://github.com/ShankhanilSaha/ReCloth.git
cd ReCloth
./gradlew assembleDebug      # or press Run in Android Studio
./gradlew testDebugUnitTest  # unit tests
```

The app builds and runs **without any Firebase setup**. Sign-in is then disabled and the login
screen offers **Continue as guest**.

### Enabling Google Sign-In

1. In the [Firebase console](https://console.firebase.google.com/), add an Android app with package
   name `com.example.recloth` and your debug **SHA-1** (`./gradlew signingReport`).
2. Under **Authentication → Sign-in method**, enable **Google**.
3. Download `google-services.json` into `app/`. It's git-ignored: each developer uses their own.
4. Rebuild. Gradle picks up the file, applies the Google Services plugin and reads the web client
   ID from it automatically. If the file has no web client, the build prints a warning telling you
   what to fix.

### Release builds

`./gradlew assembleRelease` builds a minified (R8) APK. Configure a signing config before
distributing it.

---

## 📄 License

See [LICENSE](LICENSE).

<div align="center">

  ### ⭐ Star this repository if you liked the project!!

  **Made by Shankhanil Saha**
</div>
