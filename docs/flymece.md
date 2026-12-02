# Интеграция OFD в FlymeCE

OFD отвечает за отображение и взаимодействие. Список приложений, категории, выбранные идентификаторы, ход операции и результат проверки доступа принадлежат приложению. Проверку root, определение прошивки и системные операции выполняет контроллер приложения.

Подключение зависимости и сборка описаны в [README](../README.md), обзор компонентов — в [components.md](components.md). Ниже пять сценариев для экрана управления приложениями и выполнения плана. Используйте тему `Theme.Ofd` и `OfdActivity` либо совместимую конфигурацию своего приложения.

## 1. Поиск приложений

Встройте [OfdSearchView](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdSearchView.java) в экран или получите его через `OfdToolbarModes.getSearchView()`. `setHint(CharSequence)` задаёт подсказку, `getQuery()` возвращает текущий запрос, `setQuery(CharSequence)` обновляет поле. Обработчик изменений подключается к настоящему редактору через `getEditText().addTextChangedListener(TextWatcher)`. Фильтрацию запускайте в `afterTextChanged(Editable)`.

Храните исходные данные отдельно от отображаемых строк. Фильтр должен учитывать и запрос, и выбранную категорию. Для сравнения без регистра используйте одну и ту же нормализацию, например `toLowerCase(Locale.ROOT)`, для запроса и имени приложения. Не изменяйте текст поля из обработчика без проверки, иначе можно получить повторный вызов. Для Enter используется обычный `getEditText().setOnEditorActionListener(...)`, для управления IME — `getEditText().showIme(boolean)`.

Кнопка очистки внутри компонента меняет текст редактора, поэтому проходит через тот же `TextWatcher`. Обработку отсутствия результатов оставьте экрану. При использовании `OfdToolbarModes` вызовите `startSearch()` для входа в поиск. Его `onBackPressed()` сначала скрывает открытую IME, затем завершает режим. Если он вернул `false`, продолжите обычную обработку Back вашей Activity.

Рабочий пример — [SearchPages](../playground/src/main/java/ru/neoncatrc/ofd/playground/SearchPages.java), маршруты `cmp_search` и `cmp_search_filled`. Поиск вместе с режимом выбора показан в [ToolbarModePages](../playground/src/main/java/ru/neoncatrc/ofd/playground/ToolbarModePages.java), маршруты `cmp_bar_modes` и `cmp_bigbar_modes`.

## 2. Категории «Все», «Сторонние», «Системные»

[OfdTabLayout](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdTabLayout.java) принимает подписи через `setTabs(CharSequence...)`. `setOnTabSelectedListener` получает вид и индекс выбранной вкладки. В этом обработчике экран меняет свою категорию и заново применяет фильтр. Текущий индекс доступен через `getSelectedTab()`, программное восстановление — через `setSelectedTab(int)`.

`OfdToolbar.setTabs(tabs)` размещает полосу под заголовком. Тот же toolbar можно использовать внутри `OfdLargeTitleLayout`. Классификацию приложений и фильтрацию адаптера задаёт экран.

Сохраните категорию вместе с запросом и данными. Если полагаетесь на Android hierarchy state, назначьте виду постоянный ID из ресурсов. После восстановления категории обновите и набор строк, и выделение вкладки. В демонстрации используются 24 фиксированных названия, распределённых по категориям как 24 / 12 / 12.

Пример — [TabsPages](../playground/src/main/java/ru/neoncatrc/ofd/playground/TabsPages.java), маршруты `cmp_tabs`, `cmp_tabs_large`, `cmp_tabs_large_collapsed`. Проверки восстановления и переключения находятся в [NavigationRegressionTest](../playground/src/test/java/ru/neoncatrc/ofd/playground/NavigationRegressionTest.java).

## 3. Действие над выбранными строками после фильтрации

Включите выбор через `list.getSelection().setEnabled(true)`. [OfdListSelection](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdListSelection.java) предоставляет `start()`, `finish()`, `clear()`, `selectAll()`, `setItemSelected(position, selected)`, `getSelectedCount()` и `getSelectedPositions()`.

`getSelectedPositions()` возвращает позиции **текущего адаптера**. После поиска `Scanner` может иметь позицию 3, хотя в исходных данных он находился под индексом 22. Перед передачей задания обработчику преобразуйте позиции в стабильные идентификаторы и сохраните снимок. Не передавайте позиции в фоновую операцию, которая начнётся после изменения фильтра.

Адаптер должен включить `setHasStableIds(true)` и возвращать постоянные уникальные значения из `getItemId(position)`. Для составных адаптеров учитывайте контракт `OfdRecyclerView.RowAdapter.getSelectionId(position, itemId)`. Через `RowAdapter.isEnabled(position)` исключайте заголовки и недоступные строки. `selectAll()` действует на доступные строки текущего адаптера, поэтому при пяти отфильтрованных строках выбираются именно эти пять.

Следующий класс подключает кнопку к уже настроенному списку. Он передаёт неизменяемый снимок ID в обработчик приложения. Выполнение задания и обработка результата остаются у этого обработчика.

```java
package example.flymece;

import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;

public final class SelectionActions {
    private SelectionActions() {}

    public static void addAction(OfdRecyclerView list,
            OfdSelectionActionBar bar, int actionViewId,
            CharSequence label, Consumer<List<Long>> onRequested) {
        bar.addAction(actionViewId, label, null, view -> {
            RecyclerView.Adapter<?> adapter = list.getAdapter();
            if (adapter == null || !adapter.hasStableIds()) {
                throw new IllegalStateException("Adapter must provide stable IDs");
            }
            List<Long> ids = new ArrayList<>();
            for (int position : list.getSelection().getSelectedPositions()) {
                long id = adapter.getItemId(position);
                if (adapter instanceof OfdRecyclerView.RowAdapter) {
                    id = ((OfdRecyclerView.RowAdapter) adapter)
                            .getSelectionId(position, id);
                }
                ids.add(id);
            }
            if (!ids.isEmpty()) onRequested.accept(Collections.unmodifiableList(ids));
        });
    }
}
```

Передайте постоянный ID ресурса для `actionViewId`, локализованную подпись и свой обработчик. После принятия задания приложение решает, когда вызвать `list.getSelection().finish()` и обновить строки. При отмене не меняйте данные.

`setOnSelectionChangedListener` сообщает о смене выбора. В нём обновляйте счётчик через `OfdSelectionBar.setSelection(selectedCount, selectableCount)` и доступность действия через `OfdSelectionActionBar.setActionEnabled(id, enabled)`. В связке с [OfdToolbarModes](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdToolbarModes.java) панели доступны через `getSelectionBar()` и `getSelectionActionBar()`. Режимы меняются вызовами `startSelection()` и `finish()`. Команду «Выбрать все» подключайте через `OfdSelectionBar.setOnSelectAllClickListener`, отмену — через `setOnCancelClickListener`. Обработчики вызывают соответственно `selectAll()` и завершение выбора/контекстного режима. Не устанавливайте второй listener поверх первого без объединения логики.

Сохраните выбранные ID, категорию и запрос, использованный при входе в выбор. `OfdToolbarModes.saveState()` сохраняет собственный режим, запрос и смещение большого заголовка. Данные и выбор приложения сохраняются отдельно. При восстановлении сначала подготовьте данные, фильтр и listeners, затем восстановите host и отметьте соответствующие текущие позиции. Полная связка показана в [ToolbarModePages](../playground/src/main/java/ru/neoncatrc/ofd/playground/ToolbarModePages.java) и проверяется в [ToolbarModesTest](../playground/src/test/java/ru/neoncatrc/ofd/playground/ToolbarModesTest.java). Отдельные списки доступны на `cmp_list_selection` и `cmp_list_sections`.

## 4. Определённый прогресс выполнения плана

[OfdLinearProgressIndicator](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdLinearProgressIndicator.java) наследует Android `ProgressBar`. Используйте `setMax(total)`, `setProgress(completed, animate)` и при необходимости `setSecondaryProgress(buffered)`. Доступны стандартные tint-сеттеры. Диапазон и текущее значение доступны службам доступности. Направление заполнения учитывает RTL.

Не вычисляйте «выполнено» по времени анимации. Значение должно поступать от владельца реального задания. Если шаги имеют разный вес, количество завершённых шагов не равно доле выполненной работы. Выберите диапазон, соответствующий данным операции. Для неизвестной длительности используйте отдельное представление ожидания, например `OfdLoadingView`, а не выдуманный процент.

Ниже полностью определённая Activity. Сохраните её как `PlanActivity.java` в пакете `example.flymece` и зарегистрируйте в manifest. Она только отображает данные, поступившие через `updateProgress` и `updateWarning`. Эти методы вызываются на главном потоке вашим контроллером задания. Контроллер передаёт подтверждённые результаты операции и проверки доступа.

```java
package example.flymece;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import ru.neoncatrc.ofd.app.OfdActivity;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;

public final class PlanActivity extends OfdActivity {
    private int completed;
    private int total = 4;
    @Nullable private String warning;
    private TextView stepText;
    private OfdLinearProgressIndicator progress;
    private OfdStatusBanner status;

    @Override protected void onCreate(@Nullable Bundle saved) {
        setTheme(ru.neoncatrc.ofd.R.style.Theme_Ofd);
        super.onCreate(saved);
        if (saved != null) {
            completed = saved.getInt("plan.completed", 0);
            total = saved.getInt("plan.total", 4);
            warning = saved.getString("plan.warning");
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int inset = Math.round(16 * getResources().getDisplayMetrics().density);
        content.setPaddingRelative(inset, inset, inset, inset);
        stepText = new TextView(this);
        stepText.setTextAppearance(ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Body_Large);
        content.addView(stepText);
        progress = new OfdLinearProgressIndicator(this);
        progress.setContentDescription("Ход плана");
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, -2);
        progressParams.topMargin = inset;
        content.addView(progress, progressParams);
        status = new OfdStatusBanner(this);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = inset;
        content.addView(status, statusParams);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(content);
        setContentView(scroll);
        render();
    }

    @MainThread public void updateProgress(int completed, int total) {
        if (total <= 0 || completed < 0 || completed > total) {
            throw new IllegalArgumentException("Expected 0 <= completed <= total and total > 0");
        }
        this.completed = completed;
        this.total = total;
        render();
    }

    @MainThread public void updateWarning(@Nullable String warning) {
        this.warning = warning;
        render();
    }

    private void render() {
        stepText.setText("Выполнено шагов: " + completed + " из " + total);
        progress.setMax(total);
        progress.setProgress(completed, false);
        status.clearAction();
        if (warning == null) {
            status.clear();
        } else {
            status.setStatus(OfdStatusBanner.Severity.WARNING,
                    "План требует внимания", warning);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("plan.completed", completed);
        out.putInt("plan.total", total);
        out.putString("plan.warning", warning);
        super.onSaveInstanceState(out);
    }
}
```

Добавьте регистрацию Activity внутрь `<application>` вашего manifest.

```xml
<activity android:name="example.flymece.PlanActivity" android:exported="false" />
```

`Bundle` восстанавливает состояние отображения. Долгоживущий контроллер должен хранить состояние операции отдельно и повторно передавать актуальные данные экрану. Не удерживайте уничтоженную Activity в обработчике фоновой работы. Для строк примера в своём приложении используйте локализуемые ресурсы.

## 5. Постоянное предупреждение о доступе или системе

[OfdStatusBanner](../ofd/src/main/java/ru/neoncatrc/ofd/widget/OfdStatusBanner.java) находится внутри разметки и не исчезает по таймеру. `setStatus(severity, title, message)` поддерживает `INFO`, `WARNING`, `ERROR` и `SUCCESS`. `setAction(label, listener)` добавляет кнопку, `clearAction()` удаляет её обработчик и подпись, `clear()` скрывает весь статус. При смене смысла сообщения явно обновляйте или очищайте прежнее действие.

В примере выше вызовите `updateWarning` с результатом **своей проверки**, например с сообщением об истёкшем root-доступе или неопределённой системе. Предупреждение сохранится при изменении прогресса и пересоздании Activity. Передайте `null` только после того, как владелец проверки подтвердил восстановление.

Запрет продолжения задавайте в модели/контроллере и отражайте доступностью кнопок. Если добавляете «Проверить снова», его callback должен запускать проверку доступа. Оставляйте предупреждение на экране до получения результата. Не заменяйте устойчивое предупреждение коротким `OfdSlideNotice`.

Текст баннера объединён в вежливую live-region для доступности, кнопка остаётся отдельным действием. Сохраняйте причину предупреждения и состояние плана в модели, а после создания нового вида вызывайте `setStatus`/`setAction` заново. Цвета имеют дневные и ночные варианты, отступы и расположение действия учитывают начало строки в RTL. TalkBack, большой шрифт и поведение на конкретном устройстве проверяйте отдельно.

## Проверка на стенде

[FlymeCePlanPage](../playground/src/main/java/ru/neoncatrc/ofd/playground/FlymeCePlanPage.java) — отдельная локальная демонстрация `cmp_flymece_plan`. Кнопки изменяют только её модель. Начните план, перейдите к шагу 2 из 4, покажите «Root истёк» или «Неизвестная ОС», пересоздайте Activity, восстановите состояние, проверьте ошибку/повтор и завершение. «Восстановить» здесь моделирует успешный результат проверки.

После установки playground откройте маршрут из каталога или запустите его командой. Сборка, установка и параметры запуска описаны в [руководстве разработки](development.md).

```sh
adb shell am start -n ru.neoncatrc.ofd.playground/.MainActivity --es open cmp_flymece_plan --ei appNight 1
```

`appNight=2` включает ночь приложения. Для остальных сценариев замените значение `open` на нужный маршрут из разделов выше.

Постоянные проверки поведения находятся в [StatusBannerPlanTest](../playground/src/test/java/ru/neoncatrc/ofd/playground/StatusBannerPlanTest.java) и [LinearProgressIndicatorTest](../playground/src/test/java/ru/neoncatrc/ofd/playground/LinearProgressIndicatorTest.java). Они проверяют восстановление модели, предупреждения и восстановление доступа в демонстрации, ошибки/повтор, очистку, диапазон прогресса, семантику доступности и RTL-отрисовку. Это JVM-проверки Android-кода. Системные операции FlymeCE проверяются в приложении, которое их выполняет.
