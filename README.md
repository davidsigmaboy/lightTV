# lightTV

Лёгкий лаунчер для Google TV / Android TV в стиле экрана «Источники»:
фон-градиент, панель входов (ТВ, HDMI, Настройки) и нижняя панель с плитками приложений.
Только платформенные API Android, без сторонних библиотек.

## Сборка

Сборка выполняется в GitHub Actions (`.github/workflows/build.yml`) при каждом push в `main`.
Готовый APK: вкладка **Actions** → последний запуск → artifact **TvLauncher-debug** (`app-debug.apk`).

Локально (нужен Android SDK и Gradle 8.9): `gradle assembleDebug`.

## Установка на телевизор

```
adb connect <IP телевизора>
adb install -r app-debug.apk
```

## Настройка

Плитки и package name приложений — в `app/src/main/java/com/example/tvlauncher/AppConfig.kt`.
Package name узнать так: `adb shell pm list packages | grep netflix`.

## Ограничения

- Назначение лаунчером по умолчанию зависит от прошивки Google TV; приложение доступно в списке приложений.
- Индикатор текущего входа не показывается: публичного API для этого нет.
- Иконка и баннер пока заглушки.
