package dev.thalisson.thumbhop;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

public class MainActivity extends Activity {
    private static final int[] TAB_LABELS = {R.string.tab_control, R.string.tab_mouse, R.string.tab_apps, R.string.tab_shortcuts, R.string.tab_settings};
    private static final int[] TAB_ICONS = {R.drawable.ic_tab_control, R.drawable.ic_tab_mouse, R.drawable.ic_tab_apps, R.drawable.ic_tab_shortcuts, R.drawable.ic_tab_settings};
    private static final int[] TAB_HINTS = {R.string.control_hint, R.string.mouse_hint, R.string.apps_hint, R.string.shortcuts_hint, R.string.settings_hint};
    private static final String[] LANGUAGES = {"en", "pt-BR", "es"};
    private static final String[] LANGUAGE_NAMES = {"English", "Português (Brasil)", "Español"};
    private static final String REPOSITORY = "https://github.com/thalissonbarbosas/thumbhop";
    private static final int MIN_SPEED = 40;
    private static final int MAX_SPEED = 200;

    private Config config;
    private Updater updater;
    private LinearLayout rail;
    private LinearLayout content;
    private LinearLayout hints;
    private int savedRow = -1;
    private ScrollView scroll;
    private boolean wide;
    private int tab;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Config.localized(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        config = new Config(this);
        Ui.theme = config.theme();
        if (Ui.theme.light) setTheme(android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(state);
        tab = state == null ? 0 : state.getInt("tab");
        savedRow = state == null ? -1 : state.getInt("row");
        updater = new Updater(this, () -> render(true));
        wide = getResources().getConfiguration().screenWidthDp >= 600;

        rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFocusedByDefault(true);
        content.setPadding(dp(16), dp(20), dp(16), dp(20));
        scroll = new ScrollView(this);
        scroll.addView(content);

        LinearLayout panes = new LinearLayout(this);
        panes.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        panes.addView(rail, new LinearLayout.LayoutParams(wide ? -2 : -1, wide ? -1 : -2));
        panes.addView(scroll, new LinearLayout.LayoutParams(wide ? 0 : -1, wide ? -1 : 0, 1));

        hints = new LinearLayout(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.theme.ground);
        root.addView(panes, new LinearLayout.LayoutParams(-1, 0, 1));
        if (wide) {
            View line = new View(this);
            line.setBackgroundColor(Ui.theme.hairline());
            root.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
            root.addView(hints);
        }
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            rail.setPadding((wide ? bars.left : 0) + dp(12), bars.top + dp(12), dp(12), dp(12));
            scroll.setPadding(0, wide ? bars.top : 0, bars.right, 0);
            hints.setPadding(bars.left + dp(8), 0, bars.right, 0);
            root.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        rail.setBackgroundColor(Ui.theme.rail);
        setContentView(root);
        int darkIcons = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(Ui.theme.light ? darkIcons : 0, darkIcons);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render(true);
        if (savedRow >= 0) focusRow(savedRow);
        savedRow = -1;
    }

    @Override
    protected void onPause() {
        super.onPause();
        PadService.capture = null;
    }

    @Override
    protected void onDestroy() {
        updater.close();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("row", content.indexOfChild(content.getFocusedChild()));
        state.putInt("tab", tab);
    }

    @Override
    public boolean onKeyDown(int button, KeyEvent event) {
        if (button == KeyEvent.KEYCODE_BUTTON_L1 || button == KeyEvent.KEYCODE_BUTTON_R1) {
            int step = button == KeyEvent.KEYCODE_BUTTON_R1 ? 1 : -1;
            openTab(Math.floorMod(tab + step, TAB_LABELS.length), true);
            return true;
        }
        View focused = getCurrentFocus();
        if (button == KeyEvent.KEYCODE_BUTTON_X && focused != null && focused.getTag() instanceof Runnable clear) {
            clear.run();
            return true;
        }
        return super.onKeyDown(button, event);
    }

    private void openTab(int next, boolean focusContent) {
        tab = next;
        scroll.scrollTo(0, 0);
        render(false);
        if (focusContent) content.requestFocus();
    }

    private void render(boolean keepFocus) {
        int focused = keepFocus ? content.indexOfChild(content.getFocusedChild()) : -1;
        renderRail();
        renderHints();
        content.removeAllViews();
        TextView title = Ui.strong(Ui.text(this, getString(TAB_LABELS[tab]), 22, Ui.theme.text));
        title.setAccessibilityHeading(true);
        title.setPadding(dp(16), 0, dp(16), dp(8));
        content.addView(title);
        TextView hint = Ui.text(this, getString(TAB_HINTS[tab]), 14, Ui.theme.textSecondary);
        hint.setPadding(dp(16), 0, dp(16), dp(16));
        content.addView(hint);
        switch (tab) {
            case 0 -> controlTab();
            case 1 -> mouseTab();
            case 2 -> appsTab();
            case 3 -> shortcutsTab();
            default -> settingsTab();
        }
        focusRow(focused);
    }

    private void focusRow(int row) {
        if (row >= 0 && row < content.getChildCount()) content.getChildAt(row).requestFocus();
    }

    private void renderHints() {
        String tabs = getString(R.string.hint_tabs);
        String change = getString(R.string.hint_change);
        String back = getString(R.string.hint_back);
        hints.removeAllViews();
        hints.addView(switch (tab) {
            case 0, 3 -> Ui.hints(this, "L1 R1", tabs, "A", change, "X", getString(R.string.hint_clear), "B", back);
            case 1 -> Ui.hints(this, "L1 R1", tabs, "B", back);
            default -> Ui.hints(this, "L1 R1", tabs, "A", change, "B", back);
        });
    }

    private void renderRail() {
        rail.removeAllViews();
        rail.addView(brand());
        View line = new View(this);
        line.setBackgroundColor(Ui.theme.hairline());
        LinearLayout.LayoutParams below = new LinearLayout.LayoutParams(-1, dp(1));
        below.bottomMargin = dp(4);
        rail.addView(line, below);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(wide ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        rail.addView(tabs, new LinearLayout.LayoutParams(wide ? -2 : -1, -2));
        for (int i = 0; i < TAB_LABELS.length; i++) {
            int position = i;
            boolean active = i == tab;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            item.setGravity(wide ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
            item.setPadding(dp(wide ? 12 : 4), 0, dp(wide ? 12 : 4), 0);
            item.setBackground(focusable(active ? Ui.theme.accent : 0, active ? Ui.theme.text : Ui.theme.accent));
            item.setFocusable(true);
            item.setSelected(active);
            item.setOnClickListener(v -> openTab(position, !v.isInTouchMode()));
            int color = active ? Ui.theme.onAccent : Ui.theme.textSecondary;
            item.addView(Ui.image(this, Ui.icon(this, TAB_ICONS[i], color)), new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = Ui.strong(Ui.text(this, getString(TAB_LABELS[i]), wide ? 16 : 12, color));
            LinearLayout.LayoutParams params = Ui.size(-2, -2, 0, wide ? dp(12) : 0);
            if (!wide) params.topMargin = dp(4);
            item.addView(label, params);
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(wide ? dp(184) : 0, dp(wide ? 40 : 56), wide ? 0 : 1);
            if (wide) place.bottomMargin = dp(2);
            tabs.addView(item, place);
        }
        if (!wide) return;
        rail.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setPadding(dp(16), 0, dp(12), 0);
        View dot = new View(this);
        dot.setBackground(Ui.shape(this, PadService.running ? 0xFF379058 : 0xFFD9604F, 4));
        status.addView(dot, new LinearLayout.LayoutParams(dp(8), dp(8)));
        status.addView(Ui.text(this, getString(PadService.running ? R.string.service_on : R.string.service_off), 13, Ui.theme.textSecondary), Ui.size(-2, -2, 0, dp(12)));
        rail.addView(status, new LinearLayout.LayoutParams(-1, dp(24)));
    }

    private LinearLayout brand() {
        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(dp(4), 0, dp(4), dp(12));
        brand.addView(Ui.image(this, getDrawable(R.drawable.logo_color)), new LinearLayout.LayoutParams(dp(40), dp(40)));
        brand.addView(Ui.strong(Ui.text(this, "ThumbHop", 20, Ui.theme.text)), Ui.size(-2, -2, 0, dp(12)));
        return brand;
    }

    private void controlTab() {
        if (!PadService.running) {
            row(icon(R.drawable.ic_power), getString(R.string.turn_on), getString(R.string.turn_on_detail), null, this::openAccessibility, null);
        }
        mainButtonRow(R.drawable.ic_home, R.string.main_button, R.string.main_detail, Config.MAIN);
        mainButtonRow(R.drawable.ic_second, R.string.second_button, R.string.second_detail, Config.SECOND);
        row(icon(R.drawable.ic_help), getString(R.string.back_buttons), getString(R.string.back_detail), null,
                () -> dialog().setTitle(R.string.back_buttons).setMessage(R.string.back_steps).setPositiveButton(android.R.string.ok, null).show(), null);
        if (PadService.running) {
            row(icon(R.drawable.ic_power), getString(R.string.pause), getString(R.string.pause_detail), null, this::pauseService, null);
        }
    }

    private void pauseService() {
        PadService.pause();
        render(false);
        scroll.scrollTo(0, 0);
        content.requestFocus();
    }

    private void settingsTab() {
        String[] themes = Arrays.stream(Theme.values()).map(theme -> getString(theme.label)).toArray(String[]::new);
        row(icon(R.drawable.ic_theme), getString(R.string.theme), null, Ui.text(this, themes[Ui.theme.ordinal()], 14, Ui.theme.textSecondary),
                () -> askChoice(R.string.theme, themes, Ui.theme.ordinal(), position -> config.setTheme(Theme.values()[position])), null);
        int language = List.of(LANGUAGES).indexOf(config.language());
        row(icon(R.drawable.ic_language), getString(R.string.language), null, Ui.text(this, LANGUAGE_NAMES[language], 14, Ui.theme.textSecondary),
                () -> askChoice(R.string.language, LANGUAGE_NAMES, language, position -> config.setLanguage(LANGUAGES[position])), null);
        row(icon(R.drawable.ic_update), getString(R.string.update), null, Ui.text(this, updater.status(), 14, Ui.theme.textSecondary), updater::check, null);
        row(icon(R.drawable.ic_link), getString(R.string.github), null, null, this::openRepository, null);
        row(icon(R.drawable.ic_reset), getString(R.string.reset), null, null, () -> dialog().setMessage(R.string.reset)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    config.reset();
                    recreate();
                }).show(), null);
    }

    private void openRepository() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPOSITORY)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.not_installed, Toast.LENGTH_SHORT).show();
        }
    }

    private void mainButtonRow(int icon, int label, int detail, String slot) {
        int button = config.mainButton(slot);
        row(icon(icon), getString(label), getString(detail), Ui.key(this, buttonOrDash(button), Ui.theme.text),
                () -> askButton(getString(label), true, chosen -> config.setMainButton(slot, chosen)),
                () -> config.setMainButton(slot, Config.NO_BUTTON)).setContentDescription(getString(label) + ", " + config.buttonName(button));
    }

    private void shortcutsTab() {
        for (Shortcuts shortcut : Shortcuts.values()) {
            int button = config.button(shortcut);
            String label = config.label(shortcut);
            row(config.icon(shortcut), label, null, Ui.key(this, buttonOrDash(button), Ui.theme.text),
                    () -> askButton(label, false, chosen -> config.setButton(shortcut, chosen)),
                    () -> config.setButton(shortcut, Config.NO_BUTTON)).setContentDescription(label + ", " + config.buttonName(button));
        }
    }

    private void appsTab() {
        for (Shortcuts slot : List.of(Shortcuts.APP_ONE, Shortcuts.APP_TWO)) {
            row(config.icon(slot), config.label(slot), getString(slot.label), null, () -> askApp(slot), null);
        }
    }

    private void mouseTab() {
        LinearLayout speed = row(icon(R.drawable.ic_speed), getString(R.string.cursor_speed), null, null, null, null);
        TextView value = Ui.text(this, config.cursorSpeed() + "%", 16, Ui.theme.text);
        value.setGravity(Gravity.END);
        value.setFontFeatureSettings("tnum");
        SeekBar bar = new SeekBar(this);
        bar.setMin(MIN_SPEED);
        bar.setMax(MAX_SPEED);
        bar.setKeyProgressIncrement(10);
        bar.setProgress(config.cursorSpeed());
        bar.setProgressTintList(ColorStateList.valueOf(Ui.theme.accent));
        bar.setThumbTintList(ColorStateList.valueOf(Ui.theme.accent));
        bar.setContentDescription(getString(R.string.cursor_speed));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar view, int percent, boolean fromUser) {
                if (!fromUser) return;
                config.setCursorSpeed(percent);
                value.setText(percent + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar view) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar view) {
            }
        });
        speed.addView(bar, Ui.size(0, dp(48), 1, dp(8)));
        speed.addView(value, new LinearLayout.LayoutParams(dp(56), -2));

        command(getString(R.string.left_stick), R.string.cmd_move);
        command("L2", R.string.cmd_precise);
        command(getString(R.string.right_stick), R.string.cmd_scroll);
        command("A R2", R.string.cmd_tap);
        command("B", R.string.cmd_back);
        command("X", R.string.cmd_close);
        command("Y", R.string.cmd_notifications);
        command("+", R.string.cmd_recents);
        command("L1 R1", R.string.cmd_swipe);
        command(getString(R.string.dpad), R.string.cmd_keys);
    }

    private void command(String keys, int action) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(16), 0, dp(16), 0);
        LinearLayout left = new LinearLayout(this);
        if (keys.length() > 5) {
            left.addView(Ui.text(this, keys, 14, Ui.theme.text));
        } else {
            for (String key : keys.split(" ")) left.addView(Ui.key(this, key, Ui.theme.text), Ui.size(-2, -2, 0, left.getChildCount() == 0 ? 0 : dp(4)));
        }
        line.addView(left, new LinearLayout.LayoutParams(dp(152), -2));
        line.addView(Ui.text(this, getString(action), 14, Ui.theme.textSecondary), new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(line, new LinearLayout.LayoutParams(-1, dp(40)));
    }

    private LinearLayout row(Drawable icon, String title, String detail, View value, Runnable action, Runnable clear) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(detail == null ? 48 : 64));
        row.setPadding(dp(16), dp(8), dp(16), dp(8));
        row.addView(Ui.image(this, icon), new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(Ui.text(this, title, 16, Ui.theme.text));
        if (detail != null) {
            LinearLayout.LayoutParams below = new LinearLayout.LayoutParams(-2, -2);
            below.topMargin = dp(4);
            words.addView(Ui.text(this, detail, 13, Ui.theme.textMuted), below);
        }
        row.addView(words, Ui.size(0, -2, 1, dp(16)));
        if (value != null) row.addView(value, Ui.size(-2, -2, 0, dp(12)));
        if (action != null) {
            row.setFocusable(true);
            row.setBackground(focusable(Ui.theme.surface, Ui.theme.accent));
            row.setOnClickListener(v -> action.run());
        }
        if (clear != null) {
            row.setTag((Runnable) () -> {
                clear.run();
                render(true);
            });
        }
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.bottomMargin = dp(4);
        content.addView(row, place);
        return row;
    }

    private StateListDrawable focusable(int rest, int ring) {
        GradientDrawable focused = Ui.shape(this, rest == Ui.theme.accent ? rest : Ui.theme.raised, 12);
        focused.setStroke(dp(2), ring);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, Ui.shape(this, rest == Ui.theme.accent ? rest : Ui.theme.raised, 12));
        states.addState(new int[]{}, Ui.shape(this, rest, 12));
        return states;
    }

    private void askButton(String title, boolean main, IntConsumer save) {
        if (!PadService.running) {
            openAccessibility();
            return;
        }
        AlertDialog dialog = dialog().setTitle(title)
                .setMessage(R.string.press_button)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.hint_clear, (d, which) -> saveAndRender(save, Config.NO_BUTTON))
                .setOnDismissListener(d -> PadService.capture = null)
                .show();
        Button cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        Button clear = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        cancel.setFocusable(false);
        clear.setFocusable(false);
        dialog.setOnKeyListener((d, key, event) -> {
            if (PadService.capture == null || !isDpad(key)) return false;
            PadService.capture = null;
            cancel.setFocusable(true);
            clear.setFocusable(true);
            cancel.requestFocus();
            return true;
        });
        PadService.capture = button -> {
            PadService.capture = null;
            dialog.dismiss();
            if (main && (button == KeyEvent.KEYCODE_BUTTON_A || button == KeyEvent.KEYCODE_BUTTON_B)) return;
            saveAndRender(save, button);
        };
    }

    private static boolean isDpad(int key) {
        return key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private void saveAndRender(IntConsumer save, int button) {
        save.accept(button);
        render(true);
    }

    private void askApp(Shortcuts slot) {
        Intent launchable = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launchable, 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        ArrayAdapter<ResolveInfo> adapter = new ArrayAdapter<>(this, 0, apps) {
            @Override
            public View getView(int position, View reused, ViewGroup parent) {
                TextView view = reused == null ? Ui.text(MainActivity.this, "", 16, Ui.theme.text) : (TextView) reused;
                Drawable icon = getItem(position).loadIcon(getPackageManager());
                icon.setBounds(0, 0, dp(32), dp(32));
                view.setCompoundDrawablesRelative(icon, null, null, null);
                view.setCompoundDrawablePadding(dp(16));
                view.setGravity(Gravity.CENTER_VERTICAL);
                view.setMinimumHeight(dp(52));
                view.setPadding(dp(24), 0, dp(24), 0);
                view.setText(getItem(position).loadLabel(getPackageManager()));
                return view;
            }
        };
        dialog().setTitle(R.string.choose_app).setAdapter(adapter, (d, position) -> {
            config.setApp(slot, apps.get(position).activityInfo.packageName);
            render(true);
        }).show();
    }

    private void askChoice(int title, String[] names, int current, IntConsumer save) {
        dialog().setTitle(title).setSingleChoiceItems(names, current, (d, position) -> {
            d.dismiss();
            save.accept(position);
            recreate();
        }).show();
    }

    private void openAccessibility() {
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(this);
    }

    private Drawable icon(int resource) {
        return Ui.icon(this, resource, Ui.theme.textSecondary);
    }

    private static String buttonOrDash(int button) {
        return button == Config.NO_BUTTON ? "–" : Config.buttonGlyph(button);
    }

    private int dp(int value) {
        return Ui.dp(this, value);
    }
}
