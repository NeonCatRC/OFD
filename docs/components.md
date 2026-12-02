# Компоненты OFD

Справочник для приложений на `ru.neoncatrc:ofd:0.1.0-beta.1`, Android API 26+. Подключение зависимости описано в [README](../README.md). API первой beta может меняться. Ниже описаны контракты компонентов и примеры их использования.

## Оформить экран и настроить тему

Используйте `Theme.Ofd` или её акцентный вариант — `.Blue`, `.Red`, `.Orange`, `.Yellow`, `.Green`, `.Cyan`, `.Purple`, `.Tangerine`, `.Mono`. Цвета интерфейса задавайте через роли `?ofdColorPrimary`, `?ofdColorOnSurface`, `?ofdColorSurface` и другие `ofdColor*`, чтобы сохранить дневную и ночную палитры.

```xml
<resources>
    <style name="Theme.MyApp" parent="Theme.Ofd.Green">
        <item name="ofdButtonStyle">@style/Widget.Ofd.Button.Large</item>
    </style>
</resources>
```

[Темы](../ofd/src/main/res/values/ofd_themes.xml), [атрибуты](../ofd/src/main/res/values/ofd_attrs.xml), [цветовые токены](../ofd/src/main/res/values/ofd_sys_colors.xml), [размеры](../ofd/src/main/res/values/ofd_sys_dimens.xml) и [типографика](../ofd/src/main/res/values/ofd_text.xml) находятся в ресурсах библиотеки. Для текста предусмотрены `TextAppearance.Ofd.HeadLine.*`, `.Body.*`, `.Label.*` и варианты `.Secondary` / `.Accent`. У `Label` нет варианта `Small`.

Для собственной ночной палитры приложения на Flyme базовыми классами могут служить [OfdApplication](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdApplication.java) и [OfdActivity](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdActivity.java). Вне Flyme это Android `Application` и AndroidX `AppCompatActivity`. [OfdNight.setMode(context, mode)](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdNight.java) принимает `FOLLOW_SYSTEM`, `DAY`, `NIGHT`. Вызывайте его при выборе режима пользователем. Изменение режима может пересоздать активные экраны, поэтому повторная установка при каждом создании Activity не нужна.

Для реакции на нажатие доступны [OfdPress](../ofd/src/main/java/ru/neoncatrc/ofd/press/OfdPress.java), [OfdPressDrawable](../ofd/src/main/java/ru/neoncatrc/ofd/press/OfdPressDrawable.java) и [OfdCardRowDrawable](../ofd/src/main/java/ru/neoncatrc/ofd/press/OfdCardRowDrawable.java). Для обрезки содержимого — [OfdSmoothCornerLayout](../ofd/src/main/java/ru/neoncatrc/ofd/shape/OfdSmoothCornerLayout.java). Геометрия вынесена в [SmoothCorners](../ofd/src/main/java/ru/neoncatrc/ofd/shape/SmoothCorners.java). `ofdCornerFitLauncher` включает зависимость радиуса от формы значков лаунчера через [LauncherIconShape](../ofd/src/main/java/ru/neoncatrc/ofd/system/LauncherIconShape.java).

Полигон — `cmp_text`, `cmp_colors`, `cmp_press`, `cmp_corners`.

## Добавить кнопку, переключатель или флажок

| Задача | Компонент и настройка |
| --- | --- |
| Основное или второстепенное действие | [OfdButton](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdButton.java) — `setPressAnimationEnabled`, XML `ofdPressAnimation`. [Стили](../ofd/src/main/res/values/ofd_button.xml) — `Widget.Ofd.Button`, `.Tonal`, `.Outlined`, `.Large`, `.Large.Tonal`. Атрибут темы `ofdButtonStyle`. |
| Включить или выключить настройку | [OfdSwitch](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSwitch.java), [стиль](../ofd/src/main/res/values/ofd_themes.xml) `Widget.Ofd.Switch`, атрибут `ofdSwitchStyle`. Поддерживает нажатие и перетаскивание. |
| Отметить значение или строку | [OfdCheckBox](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdCheckBox.java), [стили](../ofd/src/main/res/values/ofd_themes.xml) `Widget.Ofd.CheckBox`, `.Filled`, `.ListIndicator`, `.ListIndicator.Arrow`, `.ListIndicator.ArrowCircle`. Атрибут `ofdCheckBoxStyle`. Для выбора строк используйте контроллер списка, описанный ниже. |

Тема OFD задаёт оформление и обычному Android `Button`. Изменение данных и сохранение выбранных значений выполняет приложение. Полигон — `cmp_button`, `cmp_switch`, `cmp_checkbox`.

## Построить навигацию и поиск

### Панель и большой заголовок

[OfdToolbar](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdToolbar.java) содержит заголовок, подзаголовок, навигационную кнопку и меню. Используйте `setTitle`, `setSubtitle`, `setNavigationBack`, `setNavigationOnClickListener`, `getMenu` / `inflateMenu` и `setOnMenuItemClickListener`. Пункты, не помещённые в панель, доступны через overflow. `showOverflowMenu()` возвращает, удалось ли открыть окно.

[OfdLargeTitleLayout](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdLargeTitleLayout.java) связывает панель с прокручиваемым содержимым. `setExpanded(expanded, animate)` управляет развёрнутым состоянием, `getCollapseOffset` / `setCollapseOffset` — смещением. Для большой панели используется `ofdLargeTitle`. Примеры вложения видов — в [ComparePages](../playground/src/main/java/ru/neoncatrc/ofd/playground/ComparePages.java). Оформление задают [ofd_toolbar.xml](../ofd/src/main/res/values/ofd_toolbar.xml) и атрибут `ofdToolbarStyle`.

Полигон — `cmp_bar`, `cmp_bar_menu`, `cmp_bigbar`, `cmp_bigbar_collapsed`, `cmp_bigbar_settle`.

### Вкладки

[OfdTabLayout](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdTabLayout.java) принимает подписи через `setTabs(CharSequence...)`. Выбор — через `setSelectedTab(int)` / `getSelectedTab()`, изменения — через `setOnTabSelectedListener`. `toolbar.setTabs(tabs)` размещает вкладки под заголовком, в том числе внутри большой панели. Подписи должны быть непустыми. Назначьте постоянный ID для восстановления выбранной вкладки в иерархии Android. Набор данных для каждой категории формирует приложение.

[Стили вкладок](../ofd/src/main/res/values/ofd_tabs.xml). [Рабочие страницы](../playground/src/main/java/ru/neoncatrc/ofd/playground/TabsPages.java) — `cmp_tabs`, `cmp_tabs_large`, `cmp_tabs_large_collapsed`.

### Поисковая строка

[OfdSearchView](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSearchView.java) объединяет поле, лупу и очистку. Доступны методы `getEditText()`, `setQuery`, `getQuery`, `setHint`. Очистка убирает текст и возвращает фокус с клавиатурой.

[OfdSearchEditText](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSearchEditText.java) остаётся настоящим полем Android — доступны `TextWatcher`, `OnEditorActionListener`, выделение и вставка. `showIme(boolean)` управляет фокусом и клавиатурой. `isInputComplete()` означает отсутствие незавершённой композиции IME. Фильтрацию, задержку запросов и обработку действия Search задаёт приложение.

[Стили поиска](../ofd/src/main/res/values/ofd_search.xml) — `Widget.Ofd.SearchView` / `ofdSearchViewStyle`, `Widget.Ofd.SearchEditText` / `ofdSearchEditTextStyle`. Фоны поля — `ofdSearchNormalBackground` и `ofdSearchSoftNightBackground`. [Примеры](../playground/src/main/java/ru/neoncatrc/ofd/playground/SearchPages.java) — `cmp_search`, `cmp_search_filled`. Эти страницы фильтруют демонстрационные названия.

### Переключение режимов панели

[OfdToolbarModes](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdToolbarModes.java) предоставляет `NORMAL`, `SEARCH`, `SELECTION`, методы `startSearch`, `startSelection`, `finish`, а также доступ к поиску и панелям выбора. Приложение связывает их с данными списка.

Передавайте обработку «Назад» в `onBackPressed()` — `true` означает, что событие обработано. В поиске первое нажатие скрывает видимую IME, следующее завершает режим. Состояние контейнера сохраняется через `saveState()` и `restoreState(Bundle)`. Восстанавливайте его после подключения слушателей и восстановления строк/выбора. Метод не открывает IME. Пример — [ToolbarModePages](../playground/src/main/java/ru/neoncatrc/ofd/playground/ToolbarModePages.java), маршруты `cmp_bar_modes`, `cmp_bigbar_modes`.

## Показать список и действия над выбором

[OfdRecyclerView](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdRecyclerView.java) расширяет AndroidX RecyclerView — нажатие строки, слушатели клика и долгого нажатия, карточки через `setCardRows`, перелёт у края. Атрибут темы — `ofdRecyclerViewStyle`, стиль — `Widget.Ofd.RecyclerView`.

Включите выбор у списка.

```java
list.getSelection().setEnabled(true);
```

[OfdListSelection](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdListSelection.java) входит в режим по долгому нажатию или `start()`. `finish()` закрывает режим и снимает отметки. `clear()` только снимает отметки. `selectAll()` выбирает доступные строки. `getSelectedPositions()` возвращает позиции **текущего адаптера**, поэтому учитывайте смещение шапок и подвалов. Для сохранения выбора при изменении данных нужны стабильные ID адаптера.

Адаптер реализует `OfdRecyclerView.RowAdapter` — `isEnabled(position)` исключает недоступные и структурные строки, `getSelectionIndicator(row)` возвращает `OfdCheckBox` со стилем `Widget.Ofd.CheckBox.ListIndicator`. Состоянием и видимостью индикатора управляет библиотека. Протягивание по флажкам меняет выбор. Жест вне флажков остаётся прокруткой.

[OfdSelectionBar](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSelectionBar.java) показывает отмену, количество и выбор всех. [OfdSelectionActionBar](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSelectionActionBar.java) содержит действия — `addAction`, `setActionEnabled`, `clearActions`. Приложение обновляет панели через `setOnSelectionChangedListener`, задаёт их видимость и выполняет операции только над выбранными данными.

[OfdHeaderFooterAdapter](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdHeaderFooterAdapter.java) добавляет недоступные для выбора шапки и подвалы. [OfdPinnedHeaderDecoration](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdPinnedHeaderDecoration.java) закрепляет явные заголовки разделов. [Рабочий пример](../playground/src/main/java/ru/neoncatrc/ofd/playground/ListSelectionPages.java) — `cmp_list_selection`, `cmp_list_sections`. В примере 24 сообщения, одно недоступно. Выбор всех отмечает 23. Это демонстрационные данные.

## Настроить экран параметров и popup

### Настройки AndroidX

Наследуйте экран от [OfdPreferenceFragment](../ofd/src/main/java/ru/neoncatrc/ofd/preference/OfdPreferenceFragment.java) и создавайте настройки в `onCreatePreferences`. Тема подключает `ThemeOverlay.Ofd.Preference`. Стандартные AndroidX `Preference`, `SwitchPreferenceCompat`, `CheckBoxPreference`, `PreferenceCategory`, `ListPreference` получают строки OFD. [Стили](../ofd/src/main/res/values/ofd_preference.xml) — `Preference.Ofd`, `.SingleLine`, `.AppIcon`, `.Arrow`, `.Dialog`.

[OfdSwitchPreference](../ofd/src/main/java/ru/neoncatrc/ofd/preference/OfdSwitchPreference.java) добавляет `setChecked(on, animate)` и `setShowDivider`. [OfdPreferenceCategory](../ofd/src/main/java/ru/neoncatrc/ofd/preference/OfdPreferenceCategory.java) — `ofdTopPadding`. [OfdDropDownPreference](../ofd/src/main/java/ru/neoncatrc/ofd/preference/OfdDropDownPreference.java) открывает выбор через popup.

Обычные `ListPreference` и `EditTextPreference` без собственной разметки диалога используют OFD-диалоги. Для пользовательских подклассов и разметок сохраняется обработка AndroidX. Слушатель изменения может отклонить новое значение. Количество `entries` и `entryValues` у раскрывающегося выбора должно совпадать. Если подходящая строка не прикреплена к окну, используется диалоговый путь. Пример — [PrefsPage](../playground/src/main/java/ru/neoncatrc/ofd/playground/PrefsPage.java), `cmp_prefs`, `cmp_prefs_more`.

### Меню у кнопки или строки

[OfdPopupMenu](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdPopupMenu.java) открывается возле прикреплённого видимого `View`. Получите стандартное `Menu` через `getMenu()` или загрузите XML через `inflate()`. В примере `anchor` — кнопка на экране Activity.

```java
OfdPopupMenu popup = new OfdPopupMenu(this, anchor);
popup.getMenu().add("Показывать системные").setCheckable(true).setChecked(true);
popup.setOnMenuItemClickListener(item -> {
    item.setChecked(!item.isChecked());
    return true;
});
popup.show();
```

Состояние `checked` задаёт приложение, а меню отображает его. `setSingleChoice(true)` выбирает оформление одиночного выбора. Сохранение и взаимное исключение пунктов реализует приложение. `setGravity(Gravity.END)` привязывает меню к конечному краю якоря. Повторный `show()` не создаёт второе окно. `dismiss()` закрывает его, `isShowing()` сообщает состояние. Недоступный пункт не вызывает действие и не закрывает меню. Отсоединение якоря закрывает окно.

Атрибуты темы — `ofdPopupMenuStyle`, `ofdPopupMenuOverflowStyle`. [оформление окна](../ofd/src/main/res/values/ofd_toolbar.xml) и [одиночного выбора](../ofd/src/main/res/values/ofd_preference_popup.xml). В beta реализовано плоское меню — отображение значков пунктов и вложенные подменю не входят в контракт. [Полигон PopupPages](../playground/src/main/java/ru/neoncatrc/ofd/playground/PopupPages.java) — `cmp_popup`. Интеграции — `cmp_bar_menu`, `cmp_prefs_more`.

## Запросить подтверждение или текст

[OfdAlertDialog](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdAlertDialog.java) поддерживает `Builder`, `BottomBuilder`, заголовок, сообщение, кнопки, списки, одиночный/множественный/двухстрочный выбор и собственный `View`. Тема окна задаётся через `ofdAlertDialogTheme`. [ресурсы диалога](../ofd/src/main/res/values/ofd_dialog.xml).

Для редактирования используйте [OfdDialogEditText](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdDialogEditText.java) со стилем `Widget.Ofd.DialogEditText` — стандартные текст, hint, выделение, одно- и многострочный режим, ввод через IME. Явные параметры приложения сохраняются. Оформление произвольного поля, переданного в `setView`, задаёт приложение. Фон и курсор поля системные. [Стиль ввода](../ofd/src/main/res/values/ofd_dialog_input.xml).

Записывайте результат по положительному действию. Закрытие окна через отмену должно оставлять исходное значение. Пример — [DialogPages](../playground/src/main/java/ru/neoncatrc/ofd/playground/DialogPages.java), `cmp_dialog_input`. Другие маршруты — `cmp_dialog`, `cmp_dialog_single`, `cmp_dialog_multi`, `cmp_dialog_lines`, `cmp_dialog_bottom`.

## Сообщить о результате, проблеме или выполнении операции

### Краткое уведомление

[OfdSlideNotice](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdSlideNotice.java) требует контекст Activity и вызовы в UI-потоке. Пример вызывается после создания окна.

```java
OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(
        this, "Список обновлён",
        OfdSlideNotice.NOTICE_TYPE_SUCCESS, OfdSlideNotice.LENGTH_SHORT);
notice.setGravity(Gravity.BOTTOM);
notice.setSlideType(OfdSlideNotice.SLIDE_TYPE_FROM_BOTTOM);
notice.setSlideAnimEnable(true);
notice.setOnClickNoticeListener(clicked -> clicked.cancelNotice());
notice.showNotice();
```

`showNotice()` добавляет сообщение в FIFO. Следующее начинает показ при начале скрытия предыдущего, поэтому анимации могут перекрываться. Длительность `1` означает 3500 мс, **все остальные значения, включая `-1`, — 2000 мс**. `showNotice(true)` показывает постоянную плашку вне очереди, без таймера. Она не блокирует таймированные сообщения и убирается при остановке Activity.

`cancelNotice()` скрывает сообщение, `cancelWithoutAnim()` убирает его сразу. Нажатие передаётся слушателю и само по себе не означает закрытие. `setCustomView` позволяет разместить собственное действие. Верх/низ задаются `setGravity` и `setSlideType`. В очереди последовательные одинаковые сообщения подавляются. Повтор того же текущего уведомления обновляет таймер. Управление очередью находится в [OfdSlideNoticeManager](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdSlideNoticeManager.java).

`makeNotice` создаёт обычный Android Toast. Третий аргумент — **тип**, длительность задаётся четвёртым. Для плашки используйте `makeSlideNotice`. [Ресурсы](../ofd/src/main/res/values/ofd_notice.xml), [примеры](../playground/src/main/java/ru/neoncatrc/ofd/playground/NoticePages.java) — `cmp_notice`, `cmp_notice_top`, `cmp_notice_bottom`, `cmp_notice_action`.

### Постоянное сообщение внутри экрана

[OfdStatusBanner](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdStatusBanner.java) подходит для ошибки, предупреждения или результата, который должен оставаться рядом с содержимым. `setStatus(Severity, title, message)` поддерживает `INFO`, `WARNING`, `ERROR`, `SUCCESS`. `setAction(label, listener)` добавляет кнопку, `clearAction()` убирает кнопку, `clear()` очищает и скрывает всю плашку. Название действия должно быть непустым. Новое `setStatus` сохраняет ранее заданное действие. Убирайте его явно, когда оно больше не подходит.

Таймера нет. Состояние, повтор операции и восстановление после пересоздания хранит приложение. Вид нужно привязать к данным заново. Палитры — в [дневных](../ofd/src/main/res/values/ofd_status_banner.xml) и [ночных](../ofd/src/main/res/values-night/ofd_status_banner.xml) ресурсах. Полный пример предупреждений и повтора — в [интеграции FlymeCE](flymece.md).

### Определённый прогресс

[OfdLinearProgressIndicator](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdLinearProgressIndicator.java) наследует Android `ProgressBar` — используйте `setMin`, `setMax`, `setProgress` и `setSecondaryProgress`. Вариант `setProgress(value, animate)` управляет анимацией обновления. Значения ограничиваются диапазоном. Объём работы и завершённые шаги определяет приложение.

Стиль — `Widget.Ofd.LinearProgressIndicator`, атрибут темы — `ofdLinearProgressIndicatorStyle`. [Ресурсы](../ofd/src/main/res/values/ofd_linear_progress.xml) задают дорожку высотой 6 dp по умолчанию. Ширину определяет разметка, цвета — стандартные `setProgressTintList`, `setSecondaryProgressTintList`, `setProgressBackgroundTintList`. Поддерживаются зеркальное направление в RTL и нативный диапазон доступности. Постоянный ID позволяет сохранить диапазон, основной и буферный прогресс через иерархию Android. Состояние самой операции восстанавливает приложение. Рабочий пример — [FlymeCE](flymece.md), маршрут `cmp_flymece_plan`.

### Ожидание без известного объёма и пустой экран

| Ситуация | Компонент |
| --- | --- |
| Ожидание без процента выполнения | [OfdLoadingView](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdLoadingView.java) — `startAnimator`, `stopAnimator`, размеры и цвета. `Widget.Ofd.LoadingView`, `.OnDark`, `ofdLoadingViewStyle`. [OfdLoadingDots](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdLoadingDots.java) показывает три точки, атрибут `ofdLoadingDotsStyle`. [Стили](../ofd/src/main/res/values/ofd_loading.xml). |
| Ожидание в отдельном окне | [OfdLoadingDialog](../ofd/src/main/java/ru/neoncatrc/ofd/app/OfdLoadingDialog.java), тема `ofdLoadingDialogTheme`. Поведение окна и завершение операции связывает приложение. |
| Нет данных или результатов | [OfdEmptyView](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdEmptyView.java) — изображение, заголовок, подпись, советы, кнопка. `start`, `startDelay`, `stop`. [Стили](../ofd/src/main/res/values/ofd_empty.xml) — `Widget.Ofd.EmptyView`, `.Classic`, `.Classic.OnDark`. Атрибут `ofdEmptyViewStyle`. |

Готовые разметки кольца с подписью — [ofd_loading_view_layout](../ofd/src/main/res/layout/ofd_loading_view_layout.xml) и [вариант на тёмном фоне](../ofd/src/main/res/layout/ofd_loading_view_layout_on_dark.xml). Полигон — `cmp_loading`, `cmp_loading_motion`, `cmp_loading_dialog`, `cmp_empty`, `cmp_empty_classic`, `cmp_empty_motion`.

## Запустить примеры и проверить интеграцию

В исходниках есть приложение [playground](../playground/build.gradle.kts). [MainActivity](../playground/src/main/java/ru/neoncatrc/ofd/playground/MainActivity.java) содержит каталог маршрутов. Все идентификаторы из справочника открываются из этого каталога. Команды сборки, установки и прямого открытия страниц приведены в [руководстве разработчика](development.md).

Для дневного режима полигон принимает `appNight=1`, для ночного — `2`, для системного — `-1`. В своём приложении используйте константы `OfdNight`. Демонстрационные страницы работают с локальными примерами данных.

Контракты компонентов показаны в тестах [popup](../playground/src/test/java/ru/neoncatrc/ofd/playground/PopupMenuBehaviorTest.java), [настроек](../playground/src/test/java/ru/neoncatrc/ofd/playground/PreferenceIntegrationTest.java), [редактора](../playground/src/test/java/ru/neoncatrc/ofd/playground/DialogInputRegressionTest.java) и [прогресса](../playground/src/test/java/ru/neoncatrc/ofd/playground/LinearProgressIndicatorTest.java). Объём выполненных проверок и оставшиеся сценарии описаны на странице [проверки](verification.md).
