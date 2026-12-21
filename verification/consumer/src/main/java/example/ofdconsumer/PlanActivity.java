package example.ofdconsumer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.SectionIndexer;
import android.widget.TextView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import ru.neoncatrc.ofd.app.OfdActivity;
import ru.neoncatrc.ofd.widget.OfdFastScroller;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;
import ru.neoncatrc.ofd.widget.OfdTabLayout;

/** Standalone activity exercising only the public API from the Maven archive. */
public class PlanActivity extends OfdActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.plan);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.screen), (view, insets) -> {
            Insets pad = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(pad.left, pad.top, pad.right, pad.bottom);
            return insets;
        });

        OfdRecyclerView list = findViewById(R.id.list);
        LinearLayoutManager manager = new LinearLayoutManager(this);
        Rows rows = new Rows();
        list.setLayoutManager(manager);
        list.setAdapter(rows);
        OfdFastScroller scroller = findViewById(R.id.scroller);
        scroller.attachToRecyclerView(list);
        OfdTabLayout tabs = findViewById(R.id.tabs);
        tabs.setTabs(getText(R.string.index), getText(R.string.handle));
        tabs.setOnTabSelectedListener((view, position) -> scroller.setMode(position == 0
                ? OfdFastScroller.Mode.INDEX : OfdFastScroller.Mode.HANDLE));

        OfdSearchView search = findViewById(R.id.search);
        search.setHint(getText(R.string.search));
        search.getEditText().setOnEditorActionListener((view, action, event) -> {
            String query = search.getQuery().toString().trim();
            if (query.isEmpty()) return false;
            int section = Character.toUpperCase(query.charAt(0)) - 'A';
            if (section < 0 || section >= rows.getSections().length) return false;
            manager.scrollToPositionWithOffset(rows.getPositionForSection(section), 0);
            search.getEditText().showIme(false);
            return true;
        });

        OfdStatusBanner banner = findViewById(R.id.banner);
        banner.setStatus(OfdStatusBanner.Severity.WARNING, getText(R.string.paused), getText(R.string.resume));
        OfdLinearProgressIndicator progress = findViewById(R.id.progress);
        OfdSlider slider = findViewById(R.id.slider);
        OfdSelectionActionBar actions = findViewById(R.id.actions);
        actions.addAction(R.id.apply_step, getText(R.string.apply), null, view -> {
            progress.incrementProgressBy(Math.round(slider.getValue()));
            banner.clear();
        });
    }

    @Override protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        OfdLinearProgressIndicator progress = findViewById(R.id.progress);
        if (progress.getProgress() > 0) this.<OfdStatusBanner>findViewById(R.id.banner).clear();
    }

    private static final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements SectionIndexer {
        private static final int SIZE = 24;
        private final String[] sections = {"A", "B", "C", "D"};

        @Override public Object[] getSections() { return sections; }
        @Override public int getPositionForSection(int section) { return section * SIZE; }
        @Override public int getSectionForPosition(int position) { return position / SIZE; }
        @Override public int getItemCount() { return sections.length * SIZE; }

        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_1, parent, false)) {};
        }

        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            TextView label = (TextView) holder.itemView;
            label.setText(label.getResources().getString(R.string.row,
                    sections[getSectionForPosition(position)], position % SIZE + 1));
        }
    }
}
