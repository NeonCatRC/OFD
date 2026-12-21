package example.ofdconsumer;

import android.content.res.Configuration;
import android.os.Looper;
import android.view.View;
import androidx.recyclerview.widget.LinearLayoutManager;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdFastScroller;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 34, 36}, qualifiers = "w400dp-h800dp-port-mdpi")
public class ConsumerTest {
    @Test public void publishedViewsInflateInteractAndSurviveRotation() {
        try (ActivityController<PlanActivity> host = Robolectric.buildActivity(PlanActivity.class).setup()) {
            PlanActivity screen = host.get();
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
            OfdSearchView search = screen.findViewById(R.id.search);
            search.setQuery("B");
            OfdFastScroller scroller = screen.findViewById(R.id.scroller);
            assertTrue(scroller.scrollToSection(1));
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100));
            OfdRecyclerView list = screen.findViewById(R.id.list);
            assertEquals(24, ((LinearLayoutManager) list.getLayoutManager()).findFirstVisibleItemPosition());
            assertEquals(1, scroller.getCurrentSection());
            OfdTabLayout tabs = screen.findViewById(R.id.tabs);
            tabs.setSelectedTab(1);
            assertEquals(OfdFastScroller.Mode.HANDLE, scroller.getMode());

            OfdStatusBanner banner = screen.findViewById(R.id.banner);
            assertEquals(OfdStatusBanner.Severity.WARNING, banner.getSeverity());
            assertEquals(screen.getText(R.string.paused), banner.getTitle());
            OfdSlider slider = screen.findViewById(R.id.slider);
            assertEquals(2f, slider.getValue(), 0f);
            slider.setValue(3.8f);
            OfdSelectionActionBar actions = screen.findViewById(R.id.actions);
            assertTrue(actions.findViewById(R.id.apply_step).performClick());
            assertEquals(View.GONE, banner.getVisibility());
            OfdLinearProgressIndicator progress = screen.findViewById(R.id.progress);
            assertEquals(20, progress.getMax());
            assertEquals(4, progress.getProgress());

            Configuration landscape = new Configuration(screen.getResources().getConfiguration());
            landscape.orientation = Configuration.ORIENTATION_LANDSCAPE;
            landscape.screenWidthDp = 800;
            landscape.screenHeightDp = 400;
            host.configurationChange(landscape);
            PlanActivity restored = host.get();
            assertNotSame(screen, restored);
            assertEquals(Configuration.ORIENTATION_LANDSCAPE, restored.getResources().getConfiguration().orientation);
            assertEquals("B", restored.<OfdSearchView>findViewById(R.id.search).getQuery().toString());
            assertEquals(1, restored.<OfdTabLayout>findViewById(R.id.tabs).getSelectedTab());
            assertEquals(OfdFastScroller.Mode.HANDLE, restored.<OfdFastScroller>findViewById(R.id.scroller).getMode());
            assertEquals(4f, restored.<OfdSlider>findViewById(R.id.slider).getValue(), 0f);
            assertEquals(View.GONE, restored.findViewById(R.id.banner).getVisibility());
            assertEquals(4, restored.<OfdLinearProgressIndicator>findViewById(R.id.progress).getProgress());
            assertTrue(restored.findViewById(R.id.apply_step).performClick());
            assertEquals(8, restored.<OfdLinearProgressIndicator>findViewById(R.id.progress).getProgress());
        }
    }
}
