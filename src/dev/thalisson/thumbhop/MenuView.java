package dev.thalisson.thumbhop;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

class MenuView extends LinearLayout {
    private static final int COLUMNS = 2;
    private static final int WIDTH_DP = 600;

    private final Config config;
    private final Consumer<Shortcuts> onTap;
    private final List<LinearLayout> tiles = new ArrayList<>();
    private int index;

    MenuView(Context context, Config config, boolean mouseOn, Consumer<Shortcuts> onTap) {
        super(context);
        this.config = config;
        this.onTap = onTap;
        setOrientation(VERTICAL);
        GradientDrawable panel = Ui.shape(context, Ui.theme.ground, 20);
        panel.setStroke(dp(1), Ui.theme.hairline());
        setBackground(panel);

        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(VERTICAL);
        grid.setPadding(dp(8), dp(4), dp(8), dp(12));
        Shortcuts[] all = Shortcuts.values();
        for (int start = 0; start < all.length; start += COLUMNS) {
            LinearLayout row = new LinearLayout(context);
            for (int i = start; i < Math.min(start + COLUMNS, all.length); i++) {
                String label = all[i] == Shortcuts.MOUSE && mouseOn ? context.getString(R.string.mouse_off) : config.label(all[i]);
                LayoutParams params = Ui.size(0, dp(start == 0 ? 64 : 44), 1, dp(4));
                params.setMarginEnd(dp(4));
                params.topMargin = dp(8);
                row.addView(tile(all[i], label, start == 0), params);
            }
            grid.addView(row);
        }
        addView(header());
        addView(grid);
        View line = new View(context);
        line.setBackgroundColor(Ui.theme.hairline());
        addView(line, new LayoutParams(-1, dp(1)));
        addView(footer());
        for (int i = 0; i < tiles.size(); i++) paint(i, i == index);
    }

    int width() {
        return Math.min(dp(WIDTH_DP), getResources().getDisplayMetrics().widthPixels - dp(32));
    }

    Shortcuts selected() {
        return Shortcuts.values()[index];
    }

    void move(int dx, int dy) {
        int rows = (tiles.size() + COLUMNS - 1) / COLUMNS;
        int column = Math.floorMod(index % COLUMNS + dx, COLUMNS);
        int row = Math.floorMod(index / COLUMNS + dy, rows);
        select(Math.min(row * COLUMNS + column, tiles.size() - 1));
    }

    private void select(int next) {
        paint(index, false);
        index = next;
        paint(index, true);
    }

    private void paint(int position, boolean active) {
        LinearLayout tile = tiles.get(position);
        Shortcuts shortcut = Shortcuts.values()[position];
        tile.setBackground(Ui.shape(getContext(), active ? Ui.theme.accent : Ui.theme.surface, 12));
        if (shortcut.icon != 0) ((ImageView) tile.getChildAt(0)).setColorFilter(active ? Ui.theme.onAccent : Ui.theme.textSecondary);
        ((TextView) tile.getChildAt(1)).setTextColor(active ? Ui.theme.onAccent : Ui.theme.text);
        if (tile.getChildCount() > 2) tile.removeViewAt(2);
        int button = config.button(shortcut);
        if (button != Config.NO_BUTTON) {
            tile.addView(Ui.key(getContext(), Config.buttonGlyph(button), active ? Ui.theme.onAccent : Ui.theme.text), Ui.size(-2, -2, 0, dp(8)));
        }
    }

    private LinearLayout tile(Shortcuts shortcut, String label, boolean large) {
        LinearLayout tile = new LinearLayout(getContext());
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(16), 0, dp(12), 0);
        boolean narrow = width() < dp(WIDTH_DP);
        int icon = dp(!large ? 20 : narrow ? 28 : 40);
        tile.addView(Ui.image(getContext(), config.icon(shortcut)), new LayoutParams(icon, icon));
        TextView text = Ui.text(getContext(), label, large && !narrow ? 18 : 16, Ui.theme.text);
        if (large) Ui.strong(text);
        text.setMaxLines(2);
        tile.addView(text, Ui.size(0, -2, 1, dp(12)));
        tile.setOnClickListener(view -> onTap.accept(shortcut));
        tiles.add(tile);
        return tile;
    }

    private LinearLayout header() {
        LinearLayout header = new LinearLayout(getContext());
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), 0);
        header.addView(Ui.image(getContext(), getContext().getDrawable(R.drawable.logo_color)), new LayoutParams(dp(24), dp(24)));
        int main = config.mainButton(Config.MAIN) == Config.NO_BUTTON ? config.mainButton(Config.SECOND) : config.mainButton(Config.MAIN);
        String direct = getContext().getString(R.string.hint_direct, config.buttonName(main));
        header.addView(Ui.text(getContext(), direct, 13, Ui.theme.textSecondary), Ui.size(0, -2, 1, dp(8)));
        int battery = getContext().getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        String status = DateFormat.getTimeFormat(getContext()).format(new Date()) + "   " + battery + "%";
        header.addView(Ui.text(getContext(), status, 13, Ui.theme.textSecondary));
        return header;
    }

    private LinearLayout footer() {
        return Ui.hints(getContext(), "A", getContext().getString(R.string.hint_open), "B", getContext().getString(R.string.hint_close));
    }

    private int dp(int value) {
        return Ui.dp(getContext(), value);
    }
}
