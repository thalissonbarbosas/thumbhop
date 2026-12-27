package dev.thalisson.thumbhop;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

class Ui {
    static final int GROUND = 0xFF101319;
    static final int RAIL = 0xFF0B0D12;
    static final int SURFACE = 0xFF1A1E27;
    static final int RAISED = 0xFF262B37;
    static final int HAIRLINE = 0x14F1F2F5;
    static final int KEY_EDGE = 0x52F1F2F5;
    static final int TEXT = 0xFFF1F2F5;
    static final int TEXT_SECONDARY = 0xFFB3B9C6;
    static final int TEXT_MUTED = 0xFF8F96A6;
    static final int ACCENT = 0xFFFCA311;
    static final int ON_ACCENT = 0xFF1A1408;

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, CharSequence value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        return view;
    }

    static TextView strong(TextView view) {
        view.setTypeface(Typeface.create(null, 500, false));
        return view;
    }

    static Drawable icon(Context context, int resource, int color) {
        Drawable drawable = context.getDrawable(resource).mutate();
        drawable.setTint(color);
        return drawable;
    }

    static ImageView image(Context context, Drawable drawable) {
        ImageView view = new ImageView(context);
        view.setImageDrawable(drawable);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    static GradientDrawable shape(Context context, int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radius));
        return shape;
    }

    static TextView key(Context context, String glyph, int color) {
        TextView key = strong(text(context, glyph, 12, color));
        key.setGravity(Gravity.CENTER);
        boolean round = glyph.length() == 1 || glyph.endsWith("3");
        GradientDrawable edge = shape(context, 0, round ? 14 : 8);
        edge.setStroke(dp(context, 1), color == TEXT ? KEY_EDGE : color);
        key.setBackground(edge);
        key.setMinimumWidth(dp(context, round ? 28 : 36));
        key.setMinWidth(dp(context, round ? 28 : 36));
        key.setHeight(dp(context, 28));
        if (!round) key.setPadding(dp(context, 8), 0, dp(context, 8), 0);
        return key;
    }

    static LinearLayout.LayoutParams size(int width, int height, float weight, int left) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height, weight);
        params.setMarginStart(left);
        return params;
    }

    static LinearLayout hints(Context context, String... pairs) {
        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(context, 16), dp(context, 8), dp(context, 16), dp(context, 8));
        for (int i = 0; i < pairs.length; i += 2) {
            int gap = 0;
            for (String glyph : pairs[i].split(" ")) {
                bar.addView(key(context, glyph, TEXT), size(-2, -2, 0, dp(context, i > 0 && gap == 0 ? 20 : gap)));
                gap = 4;
            }
            bar.addView(text(context, pairs[i + 1], 13, TEXT_SECONDARY), size(-2, -2, 0, dp(context, 8)));
        }
        return bar;
    }
}
