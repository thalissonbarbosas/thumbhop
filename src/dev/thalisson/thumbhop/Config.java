package dev.thalisson.thumbhop;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.view.KeyEvent;

import java.util.Locale;

class Config {
    static final int NO_BUTTON = KeyEvent.KEYCODE_UNKNOWN;
    static final String MAIN = "main_button";
    static final String SECOND = "second_button";

    private final Context context;
    private final SharedPreferences saved;

    Config(Context context) {
        this.context = context;
        saved = context.getSharedPreferences("config", Context.MODE_PRIVATE);
    }

    int mainButton(String slot) {
        return saved.getInt(slot, slot.equals(MAIN) ? KeyEvent.KEYCODE_BUTTON_MODE : KeyEvent.KEYCODE_BUTTON_SELECT);
    }

    boolean isMainButton(int button) {
        return button != NO_BUTTON && (button == mainButton(MAIN) || button == mainButton(SECOND));
    }

    void setMainButton(String slot, int button) {
        String other = slot.equals(MAIN) ? SECOND : MAIN;
        SharedPreferences.Editor editor = saved.edit();
        if (button != NO_BUTTON && button == mainButton(other)) editor.putInt(other, mainButton(slot));
        editor.putInt(slot, button).apply();
    }

    int button(Shortcuts shortcut) {
        return saved.getInt(shortcut.name(), shortcut.defaultButton);
    }

    void setButton(Shortcuts shortcut, int button) {
        Shortcuts taken = shortcutFor(button);
        SharedPreferences.Editor editor = saved.edit();
        if (taken != null) editor.putInt(taken.name(), button(shortcut));
        editor.putInt(shortcut.name(), button).apply();
    }

    Shortcuts shortcutFor(int button) {
        if (button == NO_BUTTON) return null;
        for (Shortcuts shortcut : Shortcuts.values()) {
            if (button(shortcut) == button) return shortcut;
        }
        return null;
    }

    String app(Shortcuts slot) {
        return saved.getString("package_" + slot.name(), slot == Shortcuts.APP_ONE ? "app.gamedeck" : "org.es_de.frontend.galaxy");
    }

    void setApp(Shortcuts slot, String packageName) {
        saved.edit().putString("package_" + slot.name(), packageName).apply();
    }

    int cursorSpeed() {
        return saved.getInt("cursor_speed", 100);
    }

    void setCursorSpeed(int percent) {
        saved.edit().putInt("cursor_speed", percent).apply();
    }

    String language() {
        return saved.getString("language", "en");
    }

    void setLanguage(String language) {
        saved.edit().putString("language", language).apply();
    }

    Theme theme() {
        return Theme.named(saved.getString("theme", null));
    }

    void setTheme(Theme theme) {
        saved.edit().putString("theme", theme.name()).apply();
    }

    static Context localized(Context context) {
        Configuration override = new Configuration();
        override.setLocale(Locale.forLanguageTag(new Config(context).language()));
        return context.createConfigurationContext(override);
    }

    void reset() {
        saved.edit().clear().apply();
    }

    String label(Shortcuts shortcut) {
        if (shortcut != Shortcuts.APP_ONE && shortcut != Shortcuts.APP_TWO) return localized(context).getString(shortcut.label);
        PackageManager packages = context.getPackageManager();
        try {
            return packages.getApplicationLabel(packages.getApplicationInfo(app(shortcut), 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return localized(context).getString(shortcut.label);
        }
    }

    Drawable icon(Shortcuts shortcut) {
        if (shortcut.icon != 0) return Ui.icon(context, shortcut.icon, Ui.theme.textSecondary);
        try {
            return context.getPackageManager().getApplicationIcon(app(shortcut));
        } catch (PackageManager.NameNotFoundException e) {
            return Ui.icon(context, R.drawable.ic_tab_apps, Ui.theme.textSecondary);
        }
    }

    static String buttonGlyph(int button) {
        return switch (button) {
            case KeyEvent.KEYCODE_BUTTON_SELECT -> "−";
            case KeyEvent.KEYCODE_BUTTON_START -> "+";
            case KeyEvent.KEYCODE_BUTTON_MODE -> "Home";
            case KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3";
            case KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3";
            default -> KeyEvent.keyCodeToString(button).replace("KEYCODE_BUTTON_", "");
        };
    }

    String buttonName(int button) {
        return switch (button) {
            case NO_BUTTON -> localized(context).getString(R.string.none);
            case KeyEvent.KEYCODE_BUTTON_SELECT -> "View (−)";
            case KeyEvent.KEYCODE_BUTTON_START -> "Menu (+)";
            default -> buttonGlyph(button);
        };
    }
}
