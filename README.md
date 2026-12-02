# OFD

OFD — библиотека Android Views в стиле Flyme 12. В неё входят темы для дня и ночи, панели с поиском и вкладками, списки с мультивыбором, настройки, диалоги и уведомления. Это независимый проект с собственной реализацией и графикой.

**Первая бета** · `ru.neoncatrc:ofd:0.1.0-beta.1` · Android 8.0 и новее (API 26+)

<p>
  <img src="docs/images/plan-warning.png" width="200" alt="Дневная тема OFD. План остановлен на втором шаге, показано предупреждение с кнопкой восстановления.">
  <img src="docs/images/plan-progress-night.png" width="200" alt="Ночная тема OFD. Линейный индикатор заполнен наполовину, под ним указан текущий шаг.">
</p>

На иллюстрациях — экран `cmp_flymece_plan` из демонстрационного приложения OFD Playground.

## Подключить библиотеку

**1. Получите Maven ZIP.** Скачайте [архив первой беты](https://github.com/NeonCatRC/OFD/releases/download/0.1.0-beta.1/ofd-0.1.0-beta.1-maven.zip) и [файл SHA-256](https://github.com/NeonCatRC/OFD/releases/download/0.1.0-beta.1/ofd-0.1.0-beta.1-maven.zip.sha256). Для самостоятельной сборки установите JDK 17, Android SDK Platform 36 и Build Tools 36.0.0, затем запустите команду из корня OFD.

```sh
./gradlew :ofd:bundleReleaseRepository
```

В PowerShell используйте `.\gradlew.bat :ofd:bundleReleaseRepository`. Архив появится в `build/distributions/ofd-0.1.0-beta.1-maven.zip`. Если у вас уже есть этот ZIP, сразу переходите к следующему шагу.

**2. Распакуйте ZIP в `vendor/` вашего Android-проекта.** Рядом с его `settings.gradle.kts` должен появиться каталог `vendor/ofd-maven/`. Добавьте репозиторий в блок `dependencyResolutionManagement.repositories`, сохранив `google()` и `mavenCentral()` для зависимостей AndroidX и Kotlin.

```kotlin
maven {
    url = uri("vendor/ofd-maven")
    content { includeModule("ru.neoncatrc", "ofd") }
}
```

**3. Подключите зависимость и тему.** Добавьте OFD в зависимости модуля приложения в `app/build.gradle.kts`.

```kotlin
dependencies {
    implementation("ru.neoncatrc:ofd:0.1.0-beta.1")
}
```

Проверенная конфигурация приложения использует `compileSdk = 36`, `minSdk = 26` и `android.useAndroidX=true`. В манифесте укажите `android:theme="@style/Theme.Ofd"` у приложения или нужной Activity. Настройка собственной ночной палитры на Flyme описана в [руководстве по компонентам](docs/components.md).

## Первый компонент

Поместите индикатор в XML-разметку Activity с темой OFD. В примере он показывает два завершённых шага из четырёх.

```xml
<ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/plan_progress"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:max="4"
    android:progress="2" />
```

После `setContentView(...)` обновляйте значение по мере выполнения работы. В Java используются обычные методы Android `ProgressBar`.

```java
android.widget.ProgressBar progress = findViewById(R.id.plan_progress);
progress.setProgress(3);
```

## Документация

| Задача | Руководство |
| --- | --- |
| Выбрать компонент, стиль или обработчик события | [Компоненты и темы](docs/components.md) |
| Связать поиск, выбор, состояние доступа и прогресс с данными приложения | [Интеграция FlymeCE](docs/flymece.md) |
| Собрать библиотеку, запустить полигон и тесты, упаковать выпуск | [Разработка и сборка](docs/development.md) |
| Узнать, что проверено на телефоне и какие ограничения остаются | [Проверка 0.1.0-beta.1](docs/verification.md) |
| Посмотреть этапы OFD, статус беты и следующие задачи | [Дорожная карта](docs/roadmap.md) |
| Найти функцию Flyme и её аналог в OFD | [Карта функций Flyme 12.6](docs/flyme-features.md) · [Указатель по приложениям](docs/flyme-inventory.md) |

## Лицензия

[GNU General Public License, версия 3](LICENSE).
