package dev.thalisson.thumbhop;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.InputMethod;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

public class PadService extends AccessibilityService implements InputManager.InputDeviceListener {
    private static final Set<String> GAME_APPS = Set.of("com.github.stenzek.duckstation", "com.retroarch",
            "org.ppsspp.ppsspp", "xyz.aethersx2.android", "com.xiaoji.egggame", "com.nvidia.geforcenow");
    private static final long AUTO_OFF_GRACE_MS = 1500;
    private static final long HOLD_FOR_MENU_MS = 600;
    private static final long DPAD_FIRST_REPEAT_MS = 350;
    private static final long DPAD_REPEAT_MS = 90;
    private static final long CURSOR_STEP_MS = 8;

    static boolean running;
    static IntConsumer capture;
    private static PadService connected;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> consumed = new HashSet<>();
    private final Runnable repeatDpad = this::repeatDpad;
    private final Runnable moveCursor = this::moveCursor;
    private final Runnable openMenu = this::openMenu;
    private final Runnable applyGrab = this::applyGrab;

    private Config config;
    private WindowManager windows;
    private Finger finger;
    private Finger scroller;
    private CursorView cursor;
    private MenuView menu;
    private boolean autoMouse;
    private boolean grabbed;
    private boolean wantsGrab;
    private boolean inRecents;
    private long mouseSince;
    private long lastFrame;
    private float x, y, scrollX, scrollY;
    private float leftX, leftY, rightX, rightY, brake;
    private int dpadX, dpadY;
    private int tapped = Config.NO_BUTTON;
    private int controller;

    @Override
    protected void onServiceConnected() {
        config = new Config(this);
        windows = getSystemService(WindowManager.class);
        finger = new Finger(this);
        scroller = new Finger(this);
        getSoftKeyboardController().setShowMode(SHOW_MODE_IGNORE_HARD_KEYBOARD);
        getSystemService(InputManager.class).registerInputDeviceListener(this, handler);
        connected = this;
        running = true;
    }

    static void pause() {
        running = false;
        if (connected != null) connected.disableSelf();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        connected = null;
        getSystemService(InputManager.class).unregisterInputDeviceListener(this);
        handler.removeCallbacksAndMessages(null);
        setMouse(false, false);
        closeMenu();
        return super.onUnbind(intent);
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onInputDeviceAdded(int device) {
    }

    @Override
    public void onInputDeviceChanged(int device) {
    }

    @Override
    public void onInputDeviceRemoved(int device) {
        if (device != controller) return;
        handler.removeCallbacks(openMenu);
        held.clear();
        consumed.clear();
        tapped = Config.NO_BUTTON;
        setMouse(false, false);
        closeMenu();
        handler.post(applyGrab);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int button = event.getKeyCode();
        if (!KeyEvent.isGamepadButton(button)) return false;
        controller = event.getDeviceId();
        if (event.getAction() == KeyEvent.ACTION_UP) {
            held.remove(button);
            handler.post(applyGrab);
            if (config.isMainButton(button)) handler.removeCallbacks(openMenu);
            if (button == tapped) openMenu();
            if (isClick(button)) finger.release();
            return consumed.remove(button);
        }
        if (event.getRepeatCount() > 0) return consumed.contains(button);
        consumed.remove(button);
        held.add(button);
        handler.removeCallbacks(openMenu);
        tapped = Config.NO_BUTTON;
        if (capture != null) {
            consumed.add(button);
            capture.accept(button);
            return true;
        }
        boolean opensMenu = config.isMainButton(button) && menu == null;
        boolean reserved = opensMenu && (button == KeyEvent.KEYCODE_BUTTON_MODE || cursor != null || !isPlaying());
        if (reserved) tapped = button;
        if (opensMenu) handler.postDelayed(openMenu, HOLD_FOR_MENU_MS);
        boolean used = press(button) || reserved;
        if (used) consumed.add(button);
        return used;
    }

    private boolean press(int button) {
        if (menu != null) {
            pressInMenu(button);
            return true;
        }
        if (isMainButtonHeldWith(button)) {
            Shortcuts shortcut = config.shortcutFor(button);
            if (shortcut != null) {
                run(shortcut);
                return true;
            }
            if (cursor != null || held.contains(KeyEvent.KEYCODE_BUTTON_MODE)) return true;
        }
        if (config.isMainButton(button)) return cursor != null || button == KeyEvent.KEYCODE_BUTTON_MODE;
        if (cursor == null) return inRecents && pressInRecents(button);
        pressInMouseMode(button);
        return true;
    }

    private void pressInMenu(int button) {
        boolean accept = button == KeyEvent.KEYCODE_BUTTON_A;
        boolean cancel = button == KeyEvent.KEYCODE_BUTTON_B || config.isMainButton(button);
        boolean direct = isMainButtonHeldWith(button) || !accept && !cancel;
        Shortcuts shortcut = direct ? config.shortcutFor(button) : accept ? menu.selected() : null;
        if (shortcut == null && !cancel) return;
        closeMenu();
        if (shortcut != null) run(shortcut);
    }

    private void choose(Shortcuts shortcut) {
        closeMenu();
        run(shortcut);
    }

    private boolean isMainButtonHeldWith(int button) {
        for (int other : held) {
            if (other != button && config.isMainButton(other)) return true;
        }
        return false;
    }

    private void pressInMouseMode(int button) {
        boolean typing = keyboard() != null;
        if (isClick(button)) {
            finger.press(x, y);
            return;
        }
        float reach = cursor.getWidth() * 0.35f;
        switch (button) {
            case KeyEvent.KEYCODE_BUTTON_B -> performGlobalAction(GLOBAL_ACTION_BACK);
            case KeyEvent.KEYCODE_BUTTON_X -> {
                if (typing) type(KeyEvent.KEYCODE_DEL);
                else finger.swipe(x, y, x, y - cursor.getHeight() * 0.5f);
            }
            case KeyEvent.KEYCODE_BUTTON_Y -> {
                if (typing) type(KeyEvent.KEYCODE_SPACE);
                else run(Shortcuts.NOTIFICATIONS);
            }
            case KeyEvent.KEYCODE_BUTTON_START -> {
                if (typing) type(KeyEvent.KEYCODE_ENTER);
                else run(Shortcuts.RECENTS);
            }
            case KeyEvent.KEYCODE_BUTTON_L1 -> finger.swipe(x, y, Math.min(cursor.getWidth() - 1, x + reach), y);
            case KeyEvent.KEYCODE_BUTTON_R1 -> finger.swipe(x, y, x - reach, y);
        }
    }

    private static boolean isClick(int button) {
        return button == KeyEvent.KEYCODE_BUTTON_A || button == KeyEvent.KEYCODE_BUTTON_R2;
    }

    private void run(Shortcuts shortcut) {
        switch (shortcut) {
            case APP_ONE, APP_TWO -> launch(config.app(shortcut));
            case RECENTS -> {
                if (autoMouse) setMouse(false, false);
                performGlobalAction(GLOBAL_ACTION_RECENTS);
                centerCursor();
                inRecents = true;
            }
            case NOTIFICATIONS -> openSystem(GLOBAL_ACTION_NOTIFICATIONS);
            case QUICK_SETTINGS -> openSystem(GLOBAL_ACTION_QUICK_SETTINGS);
            case KEYBOARD -> toggleKeyboard();
            case MOUSE -> setMouse(cursor == null, false);
            case HOME -> openSystem(GLOBAL_ACTION_HOME);
            case SETTINGS -> launch(getPackageName());
        }
    }

    private boolean pressInRecents(int button) {
        if (button != KeyEvent.KEYCODE_BUTTON_A && button != KeyEvent.KEYCODE_BUTTON_X) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        List<AccessibilityNodeInfo> cards = root == null ? List.of() : appCards(root);
        inRecents = !cards.isEmpty();
        if (!inRecents) return false;
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused != null && !cards.contains(focused)) return false;
        AccessibilityNodeInfo card = focused != null ? focused : centered(cards);
        if (button == KeyEvent.KEYCODE_BUTTON_A) return card.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        Rect bounds = boundsOf(card);
        finger.swipe(bounds.exactCenterX(), bounds.exactCenterY(), bounds.exactCenterX(), 0);
        return true;
    }

    private static List<AccessibilityNodeInfo> appCards(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> samsung = root.findAccessibilityNodeInfosByViewId(root.getPackageName() + ":id/taskView");
        return samsung.isEmpty() ? root.findAccessibilityNodeInfosByViewId(root.getPackageName() + ":id/task") : samsung;
    }

    private AccessibilityNodeInfo centered(List<AccessibilityNodeInfo> cards) {
        float middle = windows.getMaximumWindowMetrics().getBounds().exactCenterX();
        return Collections.min(cards, Comparator.comparingDouble(card -> Math.abs(boundsOf(card).exactCenterX() - middle)));
    }

    private static Rect boundsOf(AccessibilityNodeInfo node) {
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        return bounds;
    }

    private void launch(String packageName) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent == null) {
            toast(R.string.not_installed);
            return;
        }
        setMouse(false, false);
        startActivity(intent);
    }

    private void openSystem(int action) {
        performGlobalAction(action);
        autoMouse();
    }

    private void autoMouse() {
        if (cursor == null) setMouse(true, true);
        else mouseSince = SystemClock.uptimeMillis();
    }

    private void toggleKeyboard() {
        if (keyboard() != null) {
            performGlobalAction(GLOBAL_ACTION_BACK);
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        AccessibilityNodeInfo field = root == null ? null : findField(root);
        if (field == null) {
            toast(R.string.no_field);
            return;
        }
        field.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        field.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        autoMouse();
    }

    private AccessibilityNodeInfo findField(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        return focused != null && focused.isEditable() ? focused : firstEditable(root);
    }

    private AccessibilityNodeInfo firstEditable(AccessibilityNodeInfo node) {
        if (node.isEditable() && node.isVisibleToUser()) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            AccessibilityNodeInfo found = child == null ? null : firstEditable(child);
            if (found != null) return found;
        }
        return null;
    }

    private void type(int keyCode) {
        InputMethod method = getInputMethod();
        InputMethod.AccessibilityInputConnection connection = method == null ? null : method.getCurrentInputConnection();
        if (connection == null) return;
        connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
    }

    private AccessibilityWindowInfo keyboard() {
        for (AccessibilityWindowInfo window : getWindows()) {
            if (window.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
            Rect bounds = new Rect();
            window.getBoundsInScreen(bounds);
            if (bounds.height() > dp(120)) return window;
        }
        return null;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (cursor == null || !autoMouse || SystemClock.uptimeMillis() - mouseSince < AUTO_OFF_GRACE_MS) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null || !isGame(root.getPackageName().toString())) return;
        if (keyboard() == null) setMouse(false, false);
    }

    private boolean isPlaying() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null) return true;
        String packageName = root.getPackageName().toString();
        return GAME_APPS.contains(packageName) || !isFeatured(packageName) && isGame(packageName);
    }

    private boolean isFeatured(String packageName) {
        return packageName.equals(config.app(Shortcuts.APP_ONE)) || packageName.equals(config.app(Shortcuts.APP_TWO));
    }

    private boolean isGame(String packageName) {
        if (GAME_APPS.contains(packageName) || isFeatured(packageName)) return true;
        try {
            return getPackageManager().getApplicationInfo(packageName, 0).category == ApplicationInfo.CATEGORY_GAME;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void setMouse(boolean on, boolean auto) {
        autoMouse = auto;
        mouseSince = SystemClock.uptimeMillis();
        if (on == (cursor != null)) return;
        if (on) {
            cursor = new CursorView(this);
            windows.addView(cursor, overlay(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT));
            centerCursor();
            lastFrame = 0;
            grabSticks(true);
            handler.post(moveCursor);
        } else {
            handler.removeCallbacks(moveCursor);
            finger.release();
            scroller.release();
            windows.removeView(cursor);
            cursor = null;
            grabSticks(menu != null);
        }
    }

    private void centerCursor() {
        Rect screen = windows.getMaximumWindowMetrics().getBounds();
        x = screen.exactCenterX();
        y = screen.exactCenterY();
    }

    private void openMenu() {
        tapped = Config.NO_BUTTON;
        held.removeIf(button -> !config.isMainButton(button));
        Ui.theme = config.theme();
        menu = new MenuView(Config.localized(this), config, cursor != null, this::choose);
        menu.setOnTouchListener((view, touch) -> {
            if (touch.getAction() == MotionEvent.ACTION_OUTSIDE) closeMenu();
            return true;
        });
        WindowManager.LayoutParams params = overlay(menu.width(), WindowManager.LayoutParams.WRAP_CONTENT);
        params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        params.flags |= WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        windows.addView(menu, params);
        grabSticks(true);
    }

    private void closeMenu() {
        if (menu == null) return;
        windows.removeView(menu);
        menu = null;
        grabSticks(cursor != null);
    }

    private WindowManager.LayoutParams overlay(int width, int height) {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(width, height,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.CENTER;
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        params.setFitInsetsTypes(0);
        return params;
    }

    private void grabSticks(boolean grab) {
        wantsGrab = grab;
        handler.post(applyGrab);
    }

    private void applyGrab() {
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null || wantsGrab == grabbed || !held.isEmpty()) return;
        boolean grab = wantsGrab;
        grabbed = grab;
        info.setMotionEventSources(grab ? InputDevice.SOURCE_JOYSTICK : 0);
        setServiceInfo(info);
        if (grab) return;
        leftX = leftY = rightX = rightY = brake = 0;
        dpadX = dpadY = 0;
        handler.removeCallbacks(repeatDpad);
    }

    @Override
    public void onMotionEvent(MotionEvent event) {
        leftX = event.getAxisValue(MotionEvent.AXIS_X);
        leftY = event.getAxisValue(MotionEvent.AXIS_Y);
        rightX = event.getAxisValue(MotionEvent.AXIS_Z);
        rightY = event.getAxisValue(MotionEvent.AXIS_RZ);
        brake = Math.max(event.getAxisValue(MotionEvent.AXIS_BRAKE), event.getAxisValue(MotionEvent.AXIS_LTRIGGER));
        int hatX = Math.round(event.getAxisValue(MotionEvent.AXIS_HAT_X));
        int hatY = Math.round(event.getAxisValue(MotionEvent.AXIS_HAT_Y));
        if (menu != null && hatY == 0 && Math.abs(leftY) > 0.6f) hatY = leftY > 0 ? 1 : -1;
        if (menu != null && hatX == 0 && Math.abs(leftX) > 0.6f) hatX = leftX > 0 ? 1 : -1;
        if (hatX == dpadX && hatY == dpadY) return;
        dpadX = hatX;
        dpadY = hatY;
        handler.removeCallbacks(repeatDpad);
        if (hatX == 0 && hatY == 0) return;
        step();
        handler.postDelayed(repeatDpad, DPAD_FIRST_REPEAT_MS);
    }

    private void repeatDpad() {
        step();
        handler.postDelayed(repeatDpad, DPAD_REPEAT_MS);
    }

    private void step() {
        if (menu != null) {
            menu.move(dpadX, dpadY);
            return;
        }
        if (cursor == null) return;
        AccessibilityWindowInfo keyboard = keyboard();
        Rect key = keyboard == null ? null : nextKey(keyboard.getRoot());
        if (key != null) {
            x = key.exactCenterX();
            y = key.exactCenterY();
        } else if (keyboard == null) {
            x = clamp(x + dpadX * dp(48), cursor.getWidth());
            y = clamp(y + dpadY * dp(48), cursor.getHeight());
        }
    }

    private Rect nextKey(AccessibilityNodeInfo root) {
        List<Rect> keys = new ArrayList<>();
        if (root != null) collectKeys(root, keys);
        Rect best = null;
        float bestCost = Float.MAX_VALUE;
        for (Rect key : keys) {
            float cost = KeyGrid.cost(key.exactCenterX() - x, key.exactCenterY() - y, dpadX, dpadY, key.height());
            if (cost < bestCost) {
                bestCost = cost;
                best = key;
            }
        }
        return best;
    }

    private void collectKeys(AccessibilityNodeInfo node, List<Rect> keys) {
        if (node.getContentDescription() != null && node.getContentDescription().length() > 0 && node.isVisibleToUser()) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (bounds.height() < dp(80)) keys.add(bounds);
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) collectKeys(child, keys);
        }
    }

    private void moveCursor() {
        handler.postDelayed(moveCursor, CURSOR_STEP_MS);
        int width = cursor.getWidth();
        int height = cursor.getHeight();
        if (width == 0) return;
        long now = SystemClock.uptimeMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (menu != null) return;

        float travel = Math.max(width, height) * (brake > 0.3f ? 0.25f : 0.9f) * config.cursorSpeed() / 100f * seconds;
        x = clamp(x + curve(leftX, leftY) * travel, width);
        y = clamp(y + curve(leftY, leftX) * travel, height);
        cursor.show(x, y, finger.isDown());
        finger.moveTo(x, y);
        scroll(curve(rightX, rightY) * dp(1400) * seconds, curve(rightY, rightX) * dp(1400) * seconds, width, height);
    }

    private void scroll(float dx, float dy, int width, int height) {
        if (dx == 0 && dy == 0) {
            scroller.release();
            return;
        }
        if (finger.isDown()) return;
        if (!scroller.isDown()) {
            scrollX = x;
            scrollY = y;
            scroller.press(x, y);
            return;
        }
        scrollX = clamp(scrollX - dx, width);
        scrollY = clamp(scrollY - dy, height);
        scroller.moveTo(scrollX, scrollY);
        if (scrollX <= 0 || scrollY <= 0 || scrollX >= width - 1 || scrollY >= height - 1) scroller.release();
    }

    static float curve(float axis, float other) {
        float tilt = (float) Math.min(1, Math.hypot(axis, other));
        float dead = 0.12f;
        if (tilt < dead) return 0;
        float strength = (tilt - dead) / (1 - dead);
        return axis / tilt * strength * strength;
    }

    private static float clamp(float value, int size) {
        return Math.max(0, Math.min(Math.max(0, size - 1), value));
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private void toast(int text) {
        Toast.makeText(this, Config.localized(this).getString(text), Toast.LENGTH_SHORT).show();
    }
}
