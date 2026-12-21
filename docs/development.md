# Разработка и локальный выпуск

Все команды сборки ниже выполняются из корня OFD. Подключение готового выпуска описано в [README](../README.md).

## Окружение

| Инструмент | Версия проекта |
| --- | --- |
| Gradle Wrapper | 8.14.3 |
| Android Gradle Plugin | 8.13.0 |
| Java | уровень исходников и байткода 17. Выпуск собран на Temurin 21.0.6 |
| Android SDK | Platform 36, Build Tools 36.0.0 |
| Минимальная версия Android | API 26 |
| Полигон | compileSdk 36, targetSdk 34 |
| Локальные тесты Android | Robolectric 4.16.1, JUnit 4.13.2 |

Версии заданы в [Wrapper](../gradle/wrapper/gradle-wrapper.properties), [каталоге зависимостей](../gradle/libs.versions.toml), [библиотеке](../ofd/build.gradle.kts) и [полигоне](../playground/build.gradle.kts). Укажите установленный JDK через `JAVA_HOME`, SDK через `ANDROID_HOME` либо собственный `local.properties` с `sdk.dir`. Файл `local.properties` не переносится между машинами.

Чистая копия проекта содержит Wrapper, исходники и постоянные тесты. SDK, Gradle-дистрибутив и зависимости устанавливаются отдельно. Первый запуск обычно требует сети для Google Maven и Maven Central. Режим `--offline` работает только после загрузки необходимых зависимостей, включая Android-образы Robolectric. Для обычных host-тестов телефон и эмулятор не нужны.

## Сборка и проверки

Команды для Linux и macOS

```sh
./gradlew :ofd:assembleRelease
./gradlew :ofd:testReleaseUnitTest :playground:testDebugUnitTest
./gradlew :ofd:lintRelease :playground:lintRelease
./gradlew :playground:assembleDebug
```

Команды для Windows PowerShell

```powershell
.\gradlew.bat :ofd:assembleRelease
.\gradlew.bat :ofd:testReleaseUnitTest :playground:testDebugUnitTest
.\gradlew.bat :ofd:lintRelease :playground:lintRelease
.\gradlew.bat :playground:assembleDebug
```

AAR появляется в `ofd/build/outputs/aar/ofd-release.aar`, APK — в `playground/build/outputs/apk/debug/playground-debug.apk`. XML тестов находятся в `<модуль>/build/test-results/<задача>/`, отчёты lint — в `<модуль>/build/reports/`. Эти задачи запускают постоянные тесты из исходного дерева.

Lint сохраняет проверку префикса ресурсов `ofd_`. Узкое правило в [ofd/lint.xml](../ofd/lint.xml) допускает существующие именованные семейства стилей `.Ofd`, сохраняя их публичные имена. Ошибки других ресурсов этим правилом не отключаются.

### Windows и временный сокет Java

Если появляется `Unable to establish loopback connection`, в проверенной Windows-среде помогала отдельная существующая папка для Unix-domain сокета Java. Пример сохраняет прежние параметры Java и возвращает их после команды.

```powershell
New-Item -ItemType Directory -Force .\build | Out-Null
$ofdSavedJavaOptions = $env:JAVA_TOOL_OPTIONS
$ofdSocketOption = '-Djdk.net.unixdomain.tmpdir="{0}"' -f (Resolve-Path .\build).Path
try {
    $env:JAVA_TOOL_OPTIONS = "$ofdSavedJavaOptions $ofdSocketOption"
    .\gradlew.bat :ofd:assembleRelease
} finally {
    $env:JAVA_TOOL_OPTIONS = $ofdSavedJavaOptions
}
```

## Полигон на собственном устройстве

Установите SDK Platform Tools, включите отладку и подтвердите подключение своего устройства. В командах замените `SERIAL` его идентификатором из `adb devices`. Явный `-s` выбирает нужное устройство при нескольких подключениях. Команды одинаковы в Linux и PowerShell.

```sh
adb devices
adb -s SERIAL install -r playground/build/outputs/apk/debug/playground-debug.apk
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --es open cmp_flymece_plan
```

Для сверки с Flyme Playground откройте [«Сравнить»](playground.md). На вкладке «Каталог» доступны 24 интерактивные страницы из [PlaygroundCatalog](../playground/src/main/java/ru/neoncatrc/ofd/playground/PlaygroundCatalog.java). «Экраны» открывает 60 состояний из [MainActivity](../playground/src/main/java/ru/neoncatrc/ofd/playground/MainActivity.java). Вкладка «Замеры» читает [архив сравнения](parity-16s.csv), который Gradle включает только в APK полигона.

```sh
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --es open compare
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --es open buttons
```

Режим `appNight` сохраняется между запусками. Перед сменой запишите исходное значение. В debug-приложении его можно прочитать следующей командой. Ключ `appNight` содержит `-1` для следования системе, `1` для дня или `2` для ночи. При первом запуске без сохранённого файла/ключа используется `-1`.

```sh
adb -s SERIAL shell run-as ru.neoncatrc.ofd.playground cat shared_prefs/playground.xml
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --es open cmp_flymece_plan --ei appNight 1
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --es open cmp_flymece_plan --ei appNight 2
```

После проверки восстановите **записанное исходное значение**. Команда ниже подходит для исходного `-1`. Если раньше стояло `1` или `2`, подставьте его. Параметр управляет темой полигона. `-S` начинает запуск в новом процессе, сохраняя данные приложения.

```sh
adb -s SERIAL shell am start -S -n ru.neoncatrc.ofd.playground/.MainActivity --ei appNight -1
```

## Maven-поставка

Координаты текущей локальной сборки — `ru.neoncatrc:ofd:0.1.0-beta.2-dev`. Версия и локальная публикация задаются в [ofd/build.gradle.kts](../ofd/build.gradle.kts). После проверок соберите ZIP.

```sh
./gradlew :ofd:bundleReleaseRepository
```

```powershell
.\gradlew.bat :ofd:bundleReleaseRepository
```

Задача публикует release-компонент в `build/repository/ru/neoncatrc/ofd/0.1.0-beta.2-dev/` и создаёт `build/distributions/ofd-0.1.0-beta.2-dev-maven.zip`. В ZIP расположен каталог `ofd-maven` с обычным деревом Maven. Он содержит AAR, `-sources.jar`, POM, Gradle Module Metadata и контрольные суммы только этой версии. Порядок записей и временные отметки архивов нормализованы. Результат остаётся в каталоге сборки проекта.


[Тестовое приложение](../verification/consumer/build.gradle) с `targetSdk 36` извлекает версию из ZIP, сверяет AAR в debug и release и проверяет XML, семь компонентов и поворот на API 26, 34 и 36. Установите `ANDROID_HOME` на каталог SDK. Внешний проект работает независимо от корневого `local.properties`.

```sh
./gradlew :ofd:bundleReleaseRepository
./gradlew -p verification/consumer proofOfBinary testDebugUnitTest assembleDebug assembleRelease
```

Для другого архива с совместимым API передайте `-PofdZip=... -PofdVersion=...`. Относительный путь отсчитывается от `verification/consumer`. Для PowerShell замените `./gradlew` на `.\gradlew.bat`.

POM и `.module` передают зависимости AppCompat, RecyclerView, Preference, DynamicAnimation и Kotlin BOM. Их бинарники в ZIP не входят. Для полностью автономного потребителя нужны заранее заполненный кеш этих зависимостей, SDK и Gradle. Подключение одного AAR через `files(...)` не сохраняет транзитивный граф.

## Проверка выпуска потребителем

Выполните эти проверки перед передачей новой версии.

1. Выполните тесты и lint, затем упакуйте репозиторий. Сохраните отчёты нужного прогона до очистки результатов сборки.
2. Распакуйте ZIP в отдельный минимальный Android-проект и подключите его по Maven-координатам, как в README. Этот проект должен получать OFD из архива без `project(":ofd")` или `includeBuild` исходников OFD.
3. Проверьте создание через XML и использование поиска, вкладок, статусной плашки, прогресса и действий выбора на API 26 и 34. Соберите release с R8. Это проверяет поставку ресурсов, классов, consumer rules и транзитивных зависимостей.
4. Сверьте содержимое ZIP и SHA-256, сохраните результаты потребителя и точную версию. Проверьте четыре файла поставки — AAR, архив исходников, POM, Gradle Module Metadata — и приложенные контрольные суммы.

Для `0.1.0-beta.1` такой внешний потребитель был проверен на API 26/34 и собран с R8. Новый выпуск требует собственного прогона. Локальная отрисовка виджетов не подтверждает системное позиционирование popup, тени или полный набор физических сценариев.
