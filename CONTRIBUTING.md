# Contributing to WearOsHome

Thanks for your interest in improving WearOsHome.

## Before you start

- Search existing issues and pull requests before opening a new one.
- For a substantial feature or architectural change, open an issue first so the direction can be discussed.
- Keep changes focused. Avoid mixing refactors with unrelated behavior changes.

## Development setup

1. Install Android Studio with Android SDK 35 and JDK 11.
2. Clone the repository and open it in Android Studio.
3. Sync Gradle and run the project on a Wear OS emulator or device.
4. Run the relevant checks before committing:

   ```bash
   ./gradlew test
   ./gradlew build
   ```

## Pull requests

Please include:

- A concise explanation of the problem and solution.
- The module(s) affected (`wear`, `mobile`, or shared build configuration).
- Screenshots or a short recording for UI changes when practical.
- Testing performed and any limitations.

Keep commit messages and pull request titles descriptive. Update documentation when behavior, setup, or supported versions change.

## Reporting issues

When reporting a bug, include the device or emulator configuration, Wear OS version, reproduction steps, expected behavior, actual behavior, and relevant logs with personal information removed.

## Code and UI guidelines

- Follow the existing Kotlin and Compose style.
- Prefer small, composable changes that are easy to review.
- Keep user-facing text accessible and concise.
- Do not commit generated build outputs, signing keys, credentials, or private device data.

By contributing, you agree that your contributions may be distributed under the repository's MIT License.
