package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class StatusBannerPlanTest {
    @Test public void inlineWarningPersistsUntilExplicitlyCleared() {
        try (ActivityController<MainActivity> host = open()) {
            OfdStatusBanner banner = status(host);
            banner.setStatus(OfdStatusBanner.Severity.WARNING, "Access expired", "Check access before continuing");
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofHours(1));
            assertEquals(View.VISIBLE, banner.getVisibility());
            assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, banner.getAccessibilityLiveRegion());
            assertEquals("Access expired. Check access before continuing", banner.getContentDescription());
            banner.clear();
            assertEquals(View.GONE, banner.getVisibility());
            assertNull(banner.getContentDescription());
            assertEquals("", banner.getTitle().toString());
        }
    }

    @Test public void bothWarningsRestoreAndBlockAdvancementUntilRecovery() {
        for (String warning : new String[]{"Root истёк", "Неизвестная ОС"}) {
            try (ActivityController<MainActivity> host = open()) {
                click(host, "Начать");
                click(host, "Следующий шаг");
                click(host, warning);
                host.recreate();
                shadowOf(Looper.getMainLooper()).idle();
                assertEquals(2, progress(host).getProgress());
                assertEquals(OfdStatusBanner.Severity.WARNING, status(host).getSeverity());
                assertFalse(text(root(host), "Следующий шаг").isEnabled());
                assertFalse(text(root(host), "Очистить статус").isEnabled());
                click(host, "Восстановить");
                assertTrue(text(root(host), "Следующий шаг").isEnabled());
                assertEquals(2, progress(host).getProgress());
                assertEquals(OfdStatusBanner.Severity.INFO, status(host).getSeverity());
            }
        }
    }

    @Test public void failedStepRestoresAndRetryKeepsItsProgress() {
        try (ActivityController<MainActivity> host = open()) {
            click(host, "Начать");
            click(host, "Ошибка шага");
            host.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(OfdStatusBanner.Severity.ERROR, status(host).getSeverity());
            assertFalse(text(root(host), "Следующий шаг").isEnabled());
            click(host, "Повторить шаг");
            assertEquals(1, progress(host).getProgress());
            assertTrue(text(root(host), "Следующий шаг").isEnabled());
        }
    }

    @Test public void completionAndExplicitClearSurviveRecreation() {
        try (ActivityController<MainActivity> host = open()) {
            click(host, "Начать");
            for (int i = 0; i < 3; i++) click(host, "Следующий шаг");
            assertEquals(progress(host).getMax(), progress(host).getProgress());
            assertEquals(OfdStatusBanner.Severity.SUCCESS, status(host).getSeverity());
            assertFalse(text(root(host), "Следующий шаг").isEnabled());
            click(host, "Очистить статус");
            host.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals(View.GONE, status(host).getVisibility());
            assertEquals(4, progress(host).getProgress());
            click(host, "Сбросить");
            assertEquals(0, progress(host).getProgress());
            assertEquals(OfdStatusBanner.Severity.INFO, status(host).getSeverity());
        }
    }

    @Test public void clearingActionRemovesItsCallbackAndAccessibleLabel() {
        try (ActivityController<MainActivity> host = open()) {
            OfdStatusBanner banner = status(host);
            int[] calls = {0};
            banner.setAction("Recover access", v -> calls[0]++);
            TextView action = text(banner, "Recover access");
            assertNotNull(action);
            action.performClick();
            assertEquals(1, calls[0]);
            banner.clearAction();
            assertEquals(View.GONE, action.getVisibility());
            action.performClick();
            assertEquals(1, calls[0]);
            assertEquals("", action.getText().toString());
        }
    }

    private static ActivityController<MainActivity> open() {
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent(RuntimeEnvironment.getApplication(), MainActivity.class)
                        .putExtra("open", "cmp_flymece_plan")).setup();
        shadowOf(Looper.getMainLooper()).idle();
        return host;
    }

    private static View root(ActivityController<MainActivity> host) {
        return host.get().findViewById(android.R.id.content);
    }
    private static OfdStatusBanner status(ActivityController<MainActivity> host) {
        return host.get().findViewById(R.id.pg_plan_status);
    }
    private static OfdLinearProgressIndicator progress(ActivityController<MainActivity> host) {
        return host.get().findViewById(R.id.pg_plan_progress);
    }
    private static void click(ActivityController<MainActivity> host, String label) {
        TextView view = text(root(host), label);
        assertNotNull(label, view);
        assertTrue(label, view.isEnabled());
        assertTrue(view.performClick());
    }
    private static TextView text(View view, String label) {
        if (view instanceof TextView && label.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = text(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }
}