# NoSleep

Android-приложение: фронтальная камера следит за глазами водителя и громко сигналит, если они закрыты слишком долго.

- Kotlin + Jetpack Compose, CameraX, MediaPipe Face Landmarker (всё считается на телефоне)
- Локализация: en, ru, uk, es
- Pro (покупка пока имитируется): окно поверх навигатора (PiP), зевота, история поездок

## Запуск
Открыть папку в Android Studio (JDK 21), Gradle Sync, Run.

## Перед публикацией в Google Play
- Заменить applicationId `com.example.nosleep` на свой (app/build.gradle.kts)
- Проверить доступность названия NoSleep в Play Console
- Подключить настоящий Google Play Billing (Paywall.kt, Store.updatePro)
