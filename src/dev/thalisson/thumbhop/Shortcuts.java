package dev.thalisson.thumbhop;

import android.view.KeyEvent;

enum Shortcuts {
    APP_ONE(R.string.app_one, 0, KeyEvent.KEYCODE_BUTTON_R1),
    APP_TWO(R.string.app_two, 0, KeyEvent.KEYCODE_BUTTON_L1),
    RECENTS(R.string.recents, R.drawable.ic_recents, KeyEvent.KEYCODE_BUTTON_A),
    NOTIFICATIONS(R.string.notifications, R.drawable.ic_notifications, KeyEvent.KEYCODE_BUTTON_Y),
    QUICK_SETTINGS(R.string.quick_settings, R.drawable.ic_quick_settings, KeyEvent.KEYCODE_BUTTON_B),
    KEYBOARD(R.string.keyboard, R.drawable.ic_keyboard, KeyEvent.KEYCODE_BUTTON_X),
    MOUSE(R.string.mouse, R.drawable.ic_tab_mouse, KeyEvent.KEYCODE_BUTTON_THUMBR),
    HOME(R.string.home, R.drawable.ic_home, KeyEvent.KEYCODE_UNKNOWN),
    SETTINGS(R.string.settings, R.drawable.ic_tab_control, KeyEvent.KEYCODE_BUTTON_THUMBL);

    final int label;
    final int icon;
    final int defaultButton;

    Shortcuts(int label, int icon, int defaultButton) {
        this.label = label;
        this.icon = icon;
        this.defaultButton = defaultButton;
    }
}
