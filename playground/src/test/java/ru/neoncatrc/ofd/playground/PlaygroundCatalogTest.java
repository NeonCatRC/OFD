package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w360dp-h744dp-mdpi")
public class PlaygroundCatalogTest {
    private static ActivityController<MainActivity> open(String route) {
        Intent intent = new Intent();
        if (route != null) intent.putExtra("open", route);
        return Robolectric.buildActivity(MainActivity.class, intent).setup();
    }

    private static View find(View view, String text) {
        if (view instanceof TextView value && text.contentEquals(value.getText())) return view;
        if (view instanceof ViewGroup parent) {
            for (int i = 0; i < parent.getChildCount(); i++) {
                View result = find(parent.getChildAt(i), text);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static void click(MainActivity host, String label) {
        View target = find(host.findViewById(android.R.id.content), label);
        assertNotNull(label, target);
        while (!target.isClickable()) target = (View) target.getParent();
        assertTrue(label, target.performClick());
    }

    @Test public void menuExposesAllTwentyFourPagesAndThirteenShortcuts() {
        try (ActivityController<MainActivity> host = open(null)) {
            MainActivity home = host.get();
            assertEquals("OFD Playground", home.getTitle());
            Set<String> routes = new HashSet<>();
            assertEquals(6, PlaygroundCatalog.SECTIONS.length);
            for (PlaygroundCatalog.Section section : PlaygroundCatalog.SECTIONS) {
                assertNotNull(find(home.findViewById(android.R.id.content), section.title()));
                for (PlaygroundCatalog.Entry entry : section.pages()) {
                    assertTrue(routes.add(entry.id()));
                    click(home, entry.title());
                    assertEquals(entry.id(), shadowOf(home).getNextStartedActivity().getStringExtra("open"));
                }
            }
            assertEquals(24, routes.size());
            assertEquals(13, ComparisonIndex.SHORTCUTS.length);
            for (String id : ComparisonIndex.SHORTCUTS) {
                click(home, id);
                assertEquals(id, shadowOf(home).getNextStartedActivity().getStringExtra("open"));
            }
            OfdToolbar bar = home.findViewById(R.id.pg_catalog_toolbar);
            assertTrue(bar.getMenu().performIdentifierAction(1, 0));
            assertEquals("compare", shadowOf(home).getNextStartedActivity().getStringExtra("open"));
        }
    }

    @Test public void comparisonMatrixChecksTheInstalledBuildNotJustPackagePresence() {
        Set<String> routes = new HashSet<>(Arrays.asList(MainActivity.PAGES));
        assertEquals(60, routes.size());
        for (String id : routes) assertFalse(ComparisonIndex.title(id).isEmpty());
        assertCounts(null, 0);
        assertCounts(ReferenceApp.NOVEMBER_5, 41);
        assertCounts(ReferenceApp.NOVEMBER_29, 54);
        Intent toReference = ReferenceApp.intent("cmp_button");
        assertEquals(ReferenceApp.PACKAGE, toReference.getComponent().getPackageName());
        assertEquals("cmp_button", toReference.getStringExtra("open"));
        assertTrue((toReference.getFlags() & Intent.FLAG_ACTIVITY_NO_HISTORY) != 0);
        assertEquals(1, toReference.getExtras().size());
    }

    private static void assertCounts(String version, int count) {
        if (version != null) {
            PackageInfo app = new PackageInfo();
            app.packageName = ReferenceApp.PACKAGE;
            app.versionName = version;
            shadowOf(RuntimeEnvironment.getApplication().getPackageManager()).installPackage(app);
        }
        ReferenceApp other = new ReferenceApp(RuntimeEnvironment.getApplication());
        assertEquals(count, Arrays.stream(MainActivity.PAGES).filter(id -> other.unavailable(id) == null).count());
    }

    @Test public void filteringMatchesDescriptionsAndRouteIdsAndDoesNotLaunchMissingPeer() {
        try (ActivityController<MainActivity> host = open("compare")) {
            MainActivity screen = host.get();
            OfdSearchView filter = screen.findViewById(R.id.pg_comparison_filter);
            RecyclerView list = screen.findViewById(android.R.id.list);
            assertEquals(60, list.getAdapter().getItemCount());
            filter.setQuery("НЕТ_ЭКРАНА");
            assertEquals(0, list.getAdapter().getItemCount());
            filter.setQuery("вкладки");
            assertEquals(3, list.getAdapter().getItemCount());
            filter.setQuery("  CMP_BUTTON ");
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, list.getAdapter().getItemCount());
            assertFalse(find(list, "Flyme").isEnabled());
            click(screen, "OFD");
            assertEquals("cmp_button", shadowOf(screen).getNextStartedActivity().getStringExtra("open"));
            host.recreate();
            assertEquals("  CMP_BUTTON ", ((OfdSearchView) host.get().findViewById(R.id.pg_comparison_filter))
                    .getQuery().toString());
            assertEquals(1, ((RecyclerView) host.get().findViewById(android.R.id.list)).getAdapter().getItemCount());
        }
    }

    @Test public void settingsSurviveRelaunchAndDoNotChangeStandaloneComparisonLayouts() {
        try (ActivityController<MainActivity> host = open(null)) {
            assertNotNull(host.get().findViewById(R.id.pg_catalog_header));
            click(host.get(), "Большой заголовок");
            shadowOf(Looper.getMainLooper()).idle();
            assertFalse(PlaygroundApp.large(host.get()));
            assertNull(host.get().findViewById(R.id.pg_catalog_header));
        }
        try (ActivityController<MainActivity> host = open("buttons")) {
            assertNull(host.get().findViewById(R.id.pg_catalog_header));
        }
        try (ActivityController<MainActivity> host = open("cmp_button")) {
            assertNull(host.get().findViewById(R.id.pg_catalog_toolbar));
        }
    }

    @Test public void archivedMeasurementsKeepRepeatsAndMotionSeparateFromCurrentAvailability() {
        var frames = FrameReport.load(RuntimeEnvironment.getApplication());
        assertEquals(54, frames.size());
        assertEquals(3, frames.values().stream().filter(FrameReport.Result::motion).count());
        assertEquals(26, frames.values().stream().filter(f -> !f.motion() && f.day().any() == 0).count());
        assertEquals(26, frames.values().stream().filter(f -> !f.motion() && f.night().any() == 0).count());
        assertEquals(9, frames.values().stream().filter(f -> f.patchedDay() != null).count());
        assertEquals(4, frames.values().stream().filter(f -> f.delayedDay() != null).count());
        assertEquals(13, frames.values().stream().filter(f -> f.visualDay() != null).count());
        assertEquals(12, frames.values().stream().filter(f -> f.visualNight() != null).count());
        assertEquals(0, frames.get("cmp_tabs").visualDay().any());
        assertEquals(0, frames.get("cmp_tabs_large_collapsed").visualNight().any());
        assertEquals(4, frames.get("cmp_search").visualDay().over8());
        assertNull(frames.get("cmp_search").visualNight());
        for (String id : MainActivity.PAGES) assertEquals(id, !ReferenceApp.ofdOnly(id), frames.containsKey(id));
        assertEquals(107674, frames.get("cmp_notice_top").day().over8());
        assertEquals("совпадает", frames.get("cmp_notice_top").patchedDay().label());
        assertEquals("совпадает", frames.get("cmp_text").delayedDay().label());
        assertCounts(ReferenceApp.NOVEMBER_5, 41);
        try (ActivityController<MainActivity> host = open("compare")) {
            MainActivity screen = host.get();
            ((OfdTabLayout) screen.findViewById(R.id.pg_comparison_tabs)).setSelectedTab(2);
            RecyclerView list = screen.findViewById(android.R.id.list);
            assertEquals(54, list.getAdapter().getItemCount());
            ((OfdSearchView) screen.findViewById(R.id.pg_comparison_filter)).setQuery("cmp_notice_top");
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, list.getAdapter().getItemCount());
            assertFalse(find(list, "Flyme").isEnabled());
            assertNotNull(find(list, "cmp_notice_top\n" + frames.get("cmp_notice_top").description()
                    + "\nВ этой версии Flyme нет экрана"));
        }
    }

    @Test public void catalogueTabUsesTheSamePageIdForBothApps() {
        assertCounts(ReferenceApp.NOVEMBER_29, 54);
        try (ActivityController<MainActivity> host = open("compare")) {
            MainActivity screen = host.get();
            OfdTabLayout tabs = screen.findViewById(R.id.pg_comparison_tabs);
            tabs.setSelectedTab(1);
            RecyclerView list = screen.findViewById(android.R.id.list);
            assertEquals(24, list.getAdapter().getItemCount());
            ((OfdSearchView) screen.findViewById(R.id.pg_comparison_filter)).setQuery("buttons");
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(1, list.getAdapter().getItemCount());
            click(screen, "OFD");
            Intent own = shadowOf(screen).getNextStartedActivity();
            click(screen, "Flyme");
            Intent other = shadowOf(screen).getNextStartedActivity();
            assertEquals("buttons", own.getStringExtra("open"));
            assertEquals(own.getStringExtra("open"), other.getStringExtra("open"));
            assertEquals(ReferenceApp.PACKAGE, other.getComponent().getPackageName());
            host.recreate();
            assertEquals(1, ((OfdTabLayout) host.get().findViewById(R.id.pg_comparison_tabs)).getSelectedTab());
            assertEquals(1, ((RecyclerView) host.get().findViewById(android.R.id.list)).getAdapter().getItemCount());
        }
    }

    @Test @Config(sdk = {26, 34, 36}, qualifiers = "ru-rRU-ldrtl-w320dp-h600dp-night-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void rendersEveryCataloguePageWithoutTheErrorGuard() {
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        PlaygroundApp.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean("guard", false).apply();
        List<String> routes = new ArrayList<>(Arrays.asList("home", "compare"));
        for (PlaygroundCatalog.Section section : PlaygroundCatalog.SECTIONS) {
            for (PlaygroundCatalog.Entry entry : section.pages()) routes.add(entry.id());
        }
        for (String id : routes) {
            try (ActivityController<MainActivity> host = open(id)) {
                MainActivity screen = host.get();
                assertEquals(id, "home".equals(id), "OFD Playground".contentEquals(screen.getTitle()));
                View root = screen.getWindow().getDecorView();
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
                root.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, 320, 600);
                Bitmap frame = Bitmap.createBitmap(320, 600, Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(frame));
                frame.recycle();
                assertTrue(id, PlaygroundLog.entries().isEmpty());
            } catch (RuntimeException | AssertionError error) {
                throw new AssertionError(id, error);
            }
        }
    }
}
