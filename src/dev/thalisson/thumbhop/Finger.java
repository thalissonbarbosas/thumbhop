package dev.thalisson.thumbhop;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.accessibilityservice.GestureDescription.StrokeDescription;
import android.graphics.Path;

class Finger extends AccessibilityService.GestureResultCallback {
    private static final int SEGMENT_MS = 24;

    private final AccessibilityService service;
    private StrokeDescription stroke;
    private float lastX, lastY, x, y;
    private boolean releasing, sending;

    Finger(AccessibilityService service) {
        this.service = service;
    }

    boolean isDown() {
        return stroke != null;
    }

    void press(float startX, float startY) {
        if (stroke != null) return;
        lastX = x = startX;
        lastY = y = startY;
        releasing = false;
        stroke = new StrokeDescription(segment(), 0, SEGMENT_MS, true);
        send();
    }

    void moveTo(float newX, float newY) {
        if (releasing) return;
        x = newX;
        y = newY;
        advance();
    }

    void release() {
        releasing = true;
        advance();
    }

    private void advance() {
        boolean moved = x != lastX || y != lastY;
        if (stroke == null || sending || !(moved || releasing)) return;
        stroke = stroke.continueStroke(segment(), 0, SEGMENT_MS, !releasing);
        send();
    }

    void swipe(float fromX, float fromY, float toX, float toY) {
        if (stroke != null) return;
        Path path = new Path();
        path.moveTo(Math.max(0, fromX), Math.max(0, fromY));
        path.lineTo(Math.max(0, toX), Math.max(0, toY));
        service.dispatchGesture(new GestureDescription.Builder().addStroke(new StrokeDescription(path, 0, 160)).build(), null, null);
    }

    @Override
    public void onCompleted(GestureDescription gesture) {
        sending = false;
        if (stroke != null && !stroke.willContinue()) stroke = null;
        advance();
    }

    @Override
    public void onCancelled(GestureDescription gesture) {
        sending = false;
        stroke = null;
    }

    private Path segment() {
        Path path = new Path();
        path.moveTo(lastX, lastY);
        path.lineTo(x, y);
        lastX = x;
        lastY = y;
        return path;
    }

    private void send() {
        sending = service.dispatchGesture(new GestureDescription.Builder().addStroke(stroke).build(), this, null);
        if (!sending) stroke = null;
    }
}
