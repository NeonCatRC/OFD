package ru.neoncatrc.ofd.playground;

import android.os.Build;

import java.util.function.IntConsumer;
import java.util.function.Consumer;

import ru.neoncatrc.ofd.app.OfdAlertDialog;

/** The public page IDs follow the test stand, independently of class names. */
final class PlaygroundCatalog {
    private PlaygroundCatalog() {}

    record Entry(String id, String title, String summary) {}
    record Section(String title, Consumer<CatalogPage> build, Entry... pages) {}

    static final Section[] SECTIONS = {
            new Section("Элементы", ElementPages::build,
                    new Entry("buttons", "Кнопки", "Стили, состояния и действия"),
                    new Entry("toggles", "Переключатели и флажки", "Переключатели, флажки и строки выбора"),
                    new Entry("sliders", "Ползунки и шкалы", "Значения, шаг, ориентация и рейтинг"),
                    new Entry("progress", "Прогресс и загрузка", "Полоса, кольцо, точки и ход операции"),
                    new Entry("text", "Текст и ввод", "Редактор, поиск, PIN и подписи"),
                    new Entry("badges", "Значки и индикаторы", "Счётчики, страницы и пустое состояние"),
                    new Entry("pickers", "Барабаны и пикеры", "Дата, время и выбор числа в Android"),
                    new Entry("containers", "Контейнеры и формы", "Углы, тени, нажатие и раскрытие"),
                    new Entry("icons", "Значки-шрифт", "Доступные значки OFD и Android")),
            new Section("Окна и сообщения", WindowPages::build,
                    new Entry("dialogs", "Диалоги", "Действия, списки, выбор, ввод и загрузка"),
                    new Entry("datedialogs", "Диалоги даты и времени", "Системные окна и варианты с оформлением OFD"),
                    new Entry("popups", "Всплывающие окна", "Меню, подсказки, сообщения и цвет")),
            new Section("Списки и панели", WindowPages::build,
                    new Entry("list", "Список OfdRecyclerView", "Мультивыбор, жесты и действия"),
                    new Entry("rows", "Строки настроек", "Карточки, переключатели и значения"),
                    new Entry("bars", "Заголовок и панели", "Меню, вкладки, поиск и выбор"),
                    new Entry("bottomnav", "Нижняя навигация", "Пример переключения разделов")),
            new Section("Оформление", ElementPages::build,
                    new Entry("colors", "Цвета Flyme Design", "Палитра OFD для текущего режима"),
                    new Entry("type", "Типографика", "Стили TextAppearance.Ofd")),
            new Section("Система", SystemPages::build,
                    new Entry("notifs", "Уведомления", "Стили Android, действия и прогресс"),
                    new Entry("live", "Живое уведомление Flyme", "Состояния события и возможности Android"),
                    new Entry("launcher", "Рабочий стол", "Виджет, ярлыки и плитка"),
                    new Entry("window", "Окно и устройство", "Внешний вид системных панелей и параметры экрана")),
            new Section("Покрытие", PlaygroundLog::build,
                    new Entry("all", "Все View-классы библиотеки", "Образцы публичных компонентов OFD"),
                    new Entry("diag", "Диагностика", "Сборка, устройство, ошибки и прошлый сбой"))
    };

    static CatalogPage build(MainActivity host, String route) {
        if ("compare".equals(route)) {
            CatalogPage page = new CatalogPage(host, route, "Сравнение");
            ComparisonIndex.build(page);
            return page;
        }
        for (Section section : SECTIONS) {
            for (Entry entry : section.pages) {
                if (entry.id.equals(route)) {
                    CatalogPage page = new CatalogPage(host, route, entry.title);
                    PlaygroundLog.run(host, entry.id, () -> section.build.accept(page));
                    return page;
                }
            }
        }
        CatalogPage home = new CatalogPage(host, "home", "OFD Playground");
        if (route != null && !route.equals("home")) home.note("Такой страницы нет. Выберите пример из каталога.");
        if (PlaygroundApp.prefs(host).contains("crash")) {
            home.section("Диагностика");
            home.link("Прошлый запуск завершился сбоем", "Открыть отчёт", "diag");
        }
        settings(home);
        for (String id : ComparisonIndex.SHORTCUTS) {
            home.link(ComparisonIndex.title(id), id, id);
        }
        for (Section section : SECTIONS) {
            home.section(section.title);
            for (Entry e : section.pages) home.link(e.title, e.summary, e.id);
        }
        home.section("Сравнение");
        home.link("Экраны OFD и Flyme", "Поиск по названию и идентификатору cmp_*", "compare");
        home.note("OFD Playground использует библиотеку OFD. Для просмотра эталона нужен отдельно установленный Flyme Playground.");
        return home;
    }

    private static void settings(CatalogPage page) {
        MainActivity host = page.activity;
        page.section("Playground");
        int accent = PlaygroundApp.accent(host);
        page.value("Акцент", "Цвет компонентов Theme.Ofd", PlaygroundApp.ACCENTS[accent],
                ComparePages.attrColor(host, ru.neoncatrc.ofd.R.attr.ofdColorPrimary),
                () -> choose(host, "Акцент", PlaygroundApp.ACCENTS, accent, index -> {
                    PlaygroundApp.prefs(host).edit().putInt("accent", index).apply();
                    host.recreate();
                }));
        page.value("Тема", Build.VERSION.SDK_INT >= 31 ? "UiModeManager.setApplicationNightMode"
                        : "AppCompatDelegate.setDefaultNightMode", PlaygroundApp.NIGHT[nightIndex(host)], 0,
                () -> choose(host, "Тема", PlaygroundApp.NIGHT, nightIndex(host), index -> {
                    // The system can already be in the requested mode. In that case no
                    // configuration event will be delivered. Do not schedule a second recreate.
                    android.widget.TextView value = page.lastAnchor().findViewById(R.id.pg_current_value);
                    value.setText(PlaygroundApp.NIGHT[index]);
                    PlaygroundApp.setAppNight(host, index == 0 ? -1 : index);
                }));
        int window = PlaygroundApp.windowMode(host);
        page.value("Ночь Flyme для окон", "Ответ mzNightModeUseOf() для прошивки Flyme",
                PlaygroundApp.WINDOWS[window], 0,
                () -> choose(host, "Ночь Flyme для окон", PlaygroundApp.WINDOWS, window, index -> {
                    PlaygroundApp.prefs(host).edit().putInt("nightUseOf", index).apply();
                    host.recreate();
                }));
        page.toggle("Большой заголовок", "Сворачивать при прокрутке", PlaygroundApp.large(host), (button, on) -> {
            PlaygroundApp.prefs(host).edit().putBoolean("largeTitle", on).apply();
            host.recreate();
        });
        page.toggle("Перехват сбоев", "Записывать ошибки карточек и действий в журнал",
                PlaygroundApp.guarded(host), (button, on) ->
                        PlaygroundApp.prefs(host).edit().putBoolean("guard", on).apply());
    }

    private static int nightIndex(MainActivity host) {
        int saved = PlaygroundApp.prefs(host).getInt("appNight", -1);
        return saved == 1 || saved == 2 ? saved : 0;
    }

    private static void choose(MainActivity host, String title, String[] choices, int current, IntConsumer pick) {
        new OfdAlertDialog.Builder(host).setTitle(title)
                .setSingleChoiceItems(choices, current, (dialog, index) -> {
                    dialog.dismiss();
                    if (index != current) pick.accept(index);
                }).setNegativeButton("Отмена", null).show();
    }
}
