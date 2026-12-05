# WearOsHome

A Wear OS home and launcher experience built with Kotlin and Jetpack Compose.

WearOsHome is an open-source Android project exploring a focused, glanceable home experience for Wear OS devices. The repository contains both the watch application and a companion mobile module.

## Project status

This project is under active development and should be considered experimental. APIs, screens, and package structure may change as the launcher experience evolves.

## Highlights

- Kotlin-based Android application
- Jetpack Compose UI
- Wear OS Compose Material 3 and Compose Foundation
- Wear navigation and ProtoLayout support
- Health Services integration points
- Hilt dependency injection
- Kotlin coroutines
- Separate `wear` and `mobile` modules

## Project structure

- `wear/` — Wear OS application (`com.arcos.launcher`)
- `mobile/` — Companion mobile application module
- `gradle/` — Gradle version catalogs and wrapper configuration

## Requirements

- Android Studio with Kotlin and Jetpack Compose support
- JDK 11
- Android SDK 35
- A Wear OS emulator or compatible physical device for watch testing

The project currently targets Android SDK 35 and requires Wear OS devices with API level 30 or newer for the watch application.

## Build and run

Clone the repository and open it in Android Studio:

```bash
git clone https://github.com/Daredaevil/WearOsHome.git
cd WearOsHome
```

To build the project from the command line:

```bash
./gradlew build
```

To run checks:

```bash
./gradlew test
```

Use Android Studio to select the `wear` configuration and deploy it to a Wear OS emulator or connected device. The companion `mobile` module can be run with an Android device or emulator where supported.

## Contributing

Contributions are welcome. Before starting substantial work, please open an issue describing the proposed change. See [CONTRIBUTING.md](CONTRIBUTING.md) for development and pull request guidance.

## License

WearOsHome is released under the [MIT License](LICENSE).
