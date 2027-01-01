package dev.koryu.meokeys;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@SuppressLint("ViewConstructor") // Created by CatIme with an input listener.
final class KeyboardView extends FrameLayout {
    static final String DELETE = "delete", SHIFT = "shift", MODE = "mode", PAGE = "page",
            LANGUAGE = "language", SPACE = "space", ENTER = "enter", GLOBE = "globe";
    private static final int INK = Color.rgb(32, 33, 43);
    private static final int MUTED = Color.rgb(82, 54, 71);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final LinearLayout layout;
    private final MascotOverlay mascotOverlay;
    private final Rect keyBounds = new Rect();
    private final SharedPreferences preferences;
    private Mascot mascot;
    private final Map<TextView, String> letterButtons = new LinkedHashMap<>();
    private TextView shiftButton;
    private TextView languageButton;
    private TextView toolbar;
    private TextView mascotButton;
    private TextView repeatingKey;
    private boolean vietnamese = true;
    private boolean shifted;
    private boolean capsLock;
    private long lastShift;
    private int layer;
    private String enterLabel = "↵";

    interface Listener { void key(String value, boolean telex); }

    private enum Mascot {
        CAT("Mèo đen", INK, INK, 0xFF5B2742),
        RABBIT("Thỏ Kem", 0xFF704C58, 0xFFFFF3E0, 0xFFB46A83),
        PANDA("Gấu Trúc", 0xFF282B35, 0xFFF8F6EF, 0xFF454758),
        FROG("Ếch Matcha", 0xFF3B6652, 0xFFACD77D, 0xFF558361);

        final String label;
        final int outline;
        final int fur;
        final int stamp;

        Mascot(String label, int outline, int fur, int stamp) {
            this.label = label;
            this.outline = outline;
            this.fur = fur;
            this.stamp = stamp;
        }

        static Mascot fromPreference(String value) {
            for (Mascot item : values()) if (item.name().equals(value)) return item;
            return CAT;
        }

        Mascot next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (repeatingKey == null || !repeatingKey.isPressed()) return;
            press(repeatingKey, DELETE);
            handler.postDelayed(this, 65);
        }
    };

    KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        preferences = context.getSharedPreferences("appearance", Context.MODE_PRIVATE);
        mascot = Mascot.fromPreference(preferences.getString("mascot", ""));
        setBackground(round(Color.rgb(224, 225, 232), 15));
        layout = new LinearLayout(context);
        layout.setPadding(dp(3), 0, dp(3), dp(5));
        layout.setOrientation(LinearLayout.VERTICAL);
        addView(layout, new LayoutParams(-1, -1));
        mascotOverlay = new MascotOverlay(context);
        mascotOverlay.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(mascotOverlay, new LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 35) setOnApplyWindowInsetsListener((view, insets) -> {
            // The IME's own system controls can report their lower inset as a caption bar.
            var safe = insets.getInsets(WindowInsets.Type.navigationBars() | WindowInsets.Type.captionBar()
                    | WindowInsets.Type.displayCutout());
            if (getPaddingBottom() != safe.bottom || getPaddingLeft() != safe.left || getPaddingRight() != safe.right) {
                setPadding(safe.left, 0, safe.right, safe.bottom);
            }
            return insets;
        });
        rebuild();
    }

    void reset(String enterLabel, boolean numeric) {
        stopRepeat();
        this.enterLabel = enterLabel;
        shifted = capsLock = false;
        lastShift = 0;
        layer = numeric ? 1 : 0;
        mascotOverlay.clear();
        rebuild();
    }

    void stopRepeat() {
        handler.removeCallbacks(repeat);
        if (repeatingKey != null) repeatingKey.setPressed(false);
        repeatingKey = null;
    }

    void setMotionSettings(boolean powerSaving, boolean motionEnabled) {
        mascotOverlay.powerSaving = powerSaving;
        if (mascotOverlay.motionEnabled == motionEnabled) return;
        mascotOverlay.motionEnabled = motionEnabled;
        if (!motionEnabled) mascotOverlay.clear();
    }

    void suspend() {
        stopRepeat();
        mascotOverlay.clear();
    }

    @Override protected void onDetachedFromWindow() {
        suspend();
        super.onDetachedFromWindow();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int height = resolveSize(dp(landscape ? 224 : 287) + getPaddingBottom(), heightMeasureSpec);
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private class KeyView extends TextView {
        KeyView(Context context) { super(context); }

        @Override public CharSequence getAccessibilityClassName() { return Button.class.getName(); }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> setPressed(true);
                case MotionEvent.ACTION_MOVE -> {
                    if (!containsTouch(event)) setPressed(false);
                }
                case MotionEvent.ACTION_UP -> {
                    boolean clicked = isPressed() && containsTouch(event);
                    setPressed(false);
                    if (clicked) performClick();
                }
                case MotionEvent.ACTION_CANCEL -> setPressed(false);
                default -> { }
            }
            return true;
        }

        boolean containsTouch(MotionEvent event) {
            int tolerance = dp(4);
            return event.getX() >= -tolerance && event.getY() >= -tolerance
                    && event.getX() < getWidth() + tolerance && event.getY() < getHeight() + tolerance;
        }

        @Override public boolean performClick() { return super.performClick(); }
    }

    private final class DeleteKey extends KeyView {
        DeleteKey(Context context) { super(context); }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    stopRepeat();
                    repeatingKey = this;
                    setPressed(true);
                    performClick();
                    handler.postDelayed(repeat, 380);
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (!containsTouch(event)) stopRepeat();
                }
                case MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> stopRepeat();
                default -> { }
            }
            return true;
        }

    }

    private TextView key(String title, String id, String accessibility, int color, int size) {
        TextView view = DELETE.equals(id) ? new DeleteKey(getContext()) : new KeyView(getContext());
        view.setGravity(Gravity.CENTER);
        view.setText(title);
        view.setTextSize(size);
        view.setMaxLines(1);
        view.setTextColor(color == 0xFFA33960 ? Color.WHITE : INK);
        view.setContentDescription(accessibility);
        view.setFocusable(true);
        view.setElevation(dp(1));
        view.setOnClickListener(button -> press(view, id));
        return view;
    }

    private void setKeyBackground(TextView view, int color) {
        setKeyBackground(view, color, 0, 0);
    }

    private void setKeyBackground(TextView view, int color, int insetX, int insetY) {
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_pressed}, round(0xFFF5A8C3, 8));
        background.addState(new int[]{android.R.attr.state_focused}, round(0xFFF5C1D5, 8));
        background.addState(new int[]{}, round(color, 8));
        view.setBackground(new InsetDrawable(background, insetX, insetY, insetX, insetY));
    }

    private TextView add(LinearLayout row, String title, String id, String accessibility, float weight, int color, int size) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, weight);
        TextView key = key(title, id, accessibility, color, size);
        setKeyBackground(key, color, dp(2), dp(2.5f));
        row.addView(key, params);
        return key;
    }

    private LinearLayout row(float inset) {
        LinearLayout row = new LinearLayout(getContext());
        row.setPadding(dp(inset), 0, dp(inset), 0);
        layout.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
        return row;
    }

    private void letters(LinearLayout row, String values, int size) {
        for (String value : values.split(" ")) {
            TextView key = add(row, value, value, value, 1, Color.WHITE, size);
            if (layer == 0) letterButtons.put(key, value);
        }
    }

    private void reflectShift() {
        if (shiftButton == null) return;
        shiftButton.setText(capsLock ? "⇪" : "⇧");
        shiftButton.setContentDescription(capsLock ? "Khóa chữ hoa" : "Chữ hoa");
        setKeyBackground(shiftButton, shifted ? 0xFFF5C1D5 : 0xFFC9CBD5, dp(2), dp(2.5f));
        for (var entry : letterButtons.entrySet()) {
            String title = shifted ? entry.getValue().toUpperCase(Locale.ROOT) : entry.getValue();
            entry.getKey().setText(title);
            entry.getKey().setContentDescription(title);
        }
    }

    private void reflectLanguage() {
        toolbar.setText(vietnamese ? R.string.toolbar_telex : R.string.toolbar_english);
        languageButton.setText(vietnamese ? "VI" : "EN");
    }

    private void reflectMascot() {
        mascotButton.setText(getResources().getString(R.string.mascot_cycle, mascot.label));
        mascotButton.setContentDescription(getResources().getString(R.string.mascot_accessibility, mascot.label));
    }

    private void rebuild() {
        stopRepeat();
        layout.removeAllViews();
        letterButtons.clear();
        shiftButton = null;
        boolean compact = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int size = compact ? 18 : 21;
        LinearLayout bar = new LinearLayout(getContext());
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), 0, 0, 0);
        layout.addView(bar, new LinearLayout.LayoutParams(-1, dp(compact ? 34 : 44)));
        mascotButton = new KeyView(getContext());
        mascotButton.setGravity(Gravity.CENTER);
        mascotButton.setTextSize(12);
        mascotButton.setTextColor(MUTED);
        mascotButton.setFocusable(true);
        setKeyBackground(mascotButton, 0xFFF7E7ED);
        mascotButton.setOnClickListener(view -> {
            mascot = mascot.next();
            preferences.edit().putString("mascot", mascot.name()).apply();
            reflectMascot();
            mascotOverlay.clear();
        });
        bar.addView(mascotButton, new LinearLayout.LayoutParams(dp(104), dp(compact ? 27 : 32)));
        reflectMascot();

        toolbar = new TextView(getContext());
        toolbar.setPadding(dp(10), 0, 0, 0);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setTextColor(MUTED);
        toolbar.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        toolbar.setTextSize(10);
        toolbar.setLetterSpacing(.10f);
        bar.addView(toolbar, new LinearLayout.LayoutParams(-2, -1));

        String[][] rows = {
            {"q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"},
            {"1 2 3 4 5 6 7 8 9 0", "@ # ₫ % & - + ( )", "* \" ' : ; ! ?"},
            {"[ ] { } < > = / \\ |", "~ ` ^ _ € £ ¥ • …", "© ® ° § “ ” ’"}
        };
        String[] keys = rows[layer];
        letters(row(0), keys[0], size);
        letters(row(9), keys[1], size);
        LinearLayout third = row(0);
        int function = 0xFFC9CBD5;
        if (layer == 0) shiftButton = add(third, "⇧", SHIFT, "Chữ hoa", 1.5f, function, size);
        else add(third, layer == 1 ? "#+=" : "123", PAGE, "Đổi trang ký hiệu", 1.5f, function, 13);
        letters(third, keys[2], size);
        add(third, "⌫", DELETE, "Xóa", 1.65f, function, size);

        LinearLayout bottom = row(0);
        add(bottom, layer == 0 ? "123" : "ABC", MODE, "Chuyển chữ và số", 1.1f, function, 14);
        add(bottom, "◎", GLOBE, "Đổi bàn phím hệ thống", .85f, function, 19);
        languageButton = add(bottom, "VI", LANGUAGE, "Đổi tiếng Việt hoặc tiếng Anh", .9f, 0xFFF5D6E2, 13);
        add(bottom, ",", ",", "Dấu phẩy", .65f, Color.WHITE, 17);
        add(bottom, "dấu cách", SPACE, "Dấu cách", 2.5f, Color.WHITE, 13);
        add(bottom, ".", ".", "Dấu chấm", .65f, Color.WHITE, 17);
        add(bottom, enterLabel, ENTER, enterLabel.equals("↵") ? "Xuống dòng" : enterLabel, 1.7f, 0xFFA33960, 14);
        reflectShift();
        reflectLanguage();
    }

    private void press(TextView view, String id) {
        view.getDrawingRect(keyBounds);
        offsetDescendantRectToMyCoords(view, keyBounds);
        mascotOverlay.hit(keyBounds.exactCenterX() - mascotOverlay.getLeft(),
                keyBounds.exactCenterY() - mascotOverlay.getTop());
        switch (id) {
            case MODE -> layer = layer == 0 ? 1 : 0;
            case PAGE -> layer = layer == 1 ? 2 : 1;
            case LANGUAGE -> {
                vietnamese = !vietnamese;
                reflectLanguage();
                return;
            }
            case SHIFT -> {
                long now = SystemClock.uptimeMillis();
                capsLock = !capsLock && shifted && lastShift != 0 && now - lastShift < 300;
                shifted = capsLock || !shifted;
                lastShift = now;
                reflectShift();
                return;
            }
            default -> {
                String output = shifted && letterButtons.containsKey(view) ? id.toUpperCase(Locale.ROOT) : id;
                listener.key(output, vietnamese && layer == 0);
                if (id.length() != 1 || !shifted || capsLock) return;
                shifted = false;
                reflectShift();
                return;
            }
        }
        rebuild();
    }

    private final class MascotOverlay extends View {
        private static final int CONTACT_MS = 42;
        private static final int RETRACT_MS = 124;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final PointF[] targets = {new PointF(), new PointF()};
        private final long[] starts = {-1000, -1000};
        private final int[] travel = {90, 90};
        private final ArrayDeque<Stamp> stamps = new ArrayDeque<>();
        private long lastHit = -1000;
        private long lastBlink = -3900;
        private long blinkUntil;
        private long lastFrame;
        private int lastPaw = 1;
        private boolean framePending;
        private boolean powerSaving;
        private boolean motionEnabled = true;
        private final Runnable frame = () -> {
            framePending = false;
            if (isShown()) invalidate();
        };

        private record Stamp(float x, float y, long time) { }

        MascotOverlay(Context context) { super(context); }

        void clear() {
            removeCallbacks(frame);
            framePending = false;
            starts[0] = starts[1] = -1000;
            lastHit = -1000;
            blinkUntil = 0;
            stamps.clear();
            invalidate();
        }

        private void requestFrame(long now) {
            if (framePending || !isShown()) return;
            framePending = true;
            long interval = powerSaving || now - lastHit >= 240 ? 34 : 17;
            postDelayed(frame, Math.max(0, lastFrame + interval - now));
        }

        void hit(float x, float y) {
            if (!motionEnabled) return;
            long now = SystemClock.uptimeMillis();
            float center = getWidth() * .79f;
            int preferred = x < center ? 0 : 1;
            int paw = now - starts[preferred] < 155 ? 1 - lastPaw : preferred;
            lastPaw = paw;
            int duration = now - lastHit < 110 ? 43 : 77;
            lastHit = now;
            if (now - lastBlink >= 3900) {
                lastBlink = now;
                blinkUntil = now + 125;
            }
            targets[paw].set(x, y);
            starts[paw] = now;
            travel[paw] = duration;
            if (stamps.size() == 12) stamps.removeFirst();
            stamps.addLast(new Stamp(x, y, now + duration));
            requestFrame(now);
        }

        private void line(Canvas canvas, float sx, float sy, float ex, float ey, float width, int color) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(width);
            path.reset();
            path.moveTo(sx, sy);
            path.quadTo(sx + (ex - sx) * .25f, ey - dp(4), ex, ey);
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void oval(Canvas canvas, float x, float y, float width, float height, int color) {
            paint.setColor(color);
            canvas.drawOval(x - width / 2, y - height / 2, x + width / 2, y + height / 2, paint);
        }

        private void outlinedOval(Canvas canvas, float x, float y, float width, float height, int color) {
            oval(canvas, x, y, width + 2, height + 2, mascot.outline);
            oval(canvas, x, y, width, height, color);
        }

        @Override protected void onDraw(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            lastFrame = now;
            float x = getWidth() * .79f;
            boolean compact = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            long sinceHit = now - lastHit;
            float pulse = sinceHit < 220 ? (float) Math.sin(Math.PI * sinceHit / 220) : 0;
            float y = dp((compact ? 17 : 23) + (mascot == Mascot.RABBIT ? 6 : 0)) -
                    (mascot == Mascot.FROG ? dp(4) * pulse : 0);
            while (!stamps.isEmpty() && now - stamps.peekFirst().time() > 420) stamps.removeFirst();
            for (Stamp stamp : stamps) {
                long age = now - stamp.time();
                if (age < 0 || age > 420) continue;
                int tint = (Math.round(114 * (1 - age / 420f)) << 24) | (mascot.stamp & 0xFFFFFF);
                oval(canvas, stamp.x(), stamp.y() + dp(6), dp(9), dp(6), tint);
                for (int toe = -1; toe <= 1; toe++) oval(canvas, stamp.x() + dp(toe * 4),
                        stamp.y() + dp(toe == 0 ? 0 : 2), dp(3), dp(4), tint);
            }
            for (int paw = 0; paw < 2; paw++) {
                float sx = x + dp(paw == 0 ? -8 : 8), sy = y + dp(8);
                long age = now - starts[paw];
                float phase = age < travel[paw] ? age / (float) travel[paw]
                        : Math.max(0, 1 - Math.max(0, age - travel[paw] - CONTACT_MS) / (float) RETRACT_MS);
                float reach = (float) Math.sin(Math.PI * .5 * phase);
                float endX = sx + (targets[paw].x - sx) * reach;
                float endY = sy + dp(17) + (targets[paw].y - sy - dp(17)) * reach;
                line(canvas, sx, sy, endX, endY, dp(mascot == Mascot.PANDA ? 8 : 7), mascot.outline);
                if (mascot == Mascot.RABBIT || mascot == Mascot.FROG) {
                    line(canvas, sx, sy, endX, endY, dp(4), mascot.fur);
                }
            }

            canvas.save();
            canvas.translate(x, y);
            float scale = dp(100) / 100f * (mascot == Mascot.RABBIT ? (compact ? .64f : .79f) : 1f);
            canvas.scale(scale, scale);
            boolean blinking = now < blinkUntil;
            float gaze = sinceHit < 240 ? (targets[lastPaw].x < x ? -1.4f : 1.4f) : 0;
            if (mascot == Mascot.CAT) drawCat(canvas, blinking, gaze);
            else drawAnimal(canvas, blinking, gaze, pulse);
            canvas.restore();
            if (!stamps.isEmpty() || sinceHit < 240) requestFrame(now);
        }

        private void drawAnimal(Canvas canvas, boolean blinking, float gaze, float pulse) {
            switch (mascot) {
                case RABBIT -> {
                    for (int side = -1; side <= 1; side += 2) {
                        canvas.save();
                        canvas.translate(side * 9, -11);
                        canvas.rotate(side * (9 + pulse * 8));
                        outlinedOval(canvas, 0, -9, 10, 26, mascot.fur);
                        oval(canvas, 0, -9, 4.8f, 17, 0xFFECA5B3);
                        canvas.restore();
                    }
                    outlinedOval(canvas, 0, 1.5f, 37, 28, mascot.fur);
                    for (int side = -1; side <= 1; side += 2) {
                        oval(canvas, side * 7 + gaze * .45f, 1, 3.6f, blinking ? 1.2f : 5.6f, mascot.outline);
                        oval(canvas, side * 12, 7, 6, 3.1f, 0xFFF5B0B9);
                    }
                    oval(canvas, 0, 6, 4.2f, 3.3f, 0xFFBD758A);
                }
                case PANDA -> {
                    for (int side = -1; side <= 1; side += 2) oval(canvas, side * 15, -11, 14, 14, mascot.outline);
                    outlinedOval(canvas, 0, 1, 39, 30, mascot.fur);
                    for (int side = -1; side <= 1; side += 2) {
                        oval(canvas, side * 8, 0, 12, 13, mascot.outline);
                        oval(canvas, side * 8 + gaze, -.7f, 5, blinking ? 1.2f : 5.8f, Color.WHITE);
                        if (!blinking) oval(canvas, side * 8 + gaze, .15f, 2.3f, 3.3f, mascot.outline);
                    }
                    oval(canvas, 0, 6, 5, 3.8f, mascot.outline);
                }
                case FROG -> {
                    for (int side = -1; side <= 1; side += 2) outlinedOval(canvas, side * 10, -7, 16, 17, mascot.fur);
                    outlinedOval(canvas, 0, 3, 41, 24, mascot.fur);
                    for (int side = -1; side <= 1; side += 2) {
                        oval(canvas, side * 10, -5, 10, blinking ? 2 : 10, 0xFFFFFBE9);
                        if (!blinking) oval(canvas, side * 10 + gaze, -4.6f, 4, 5.8f, mascot.outline);
                        oval(canvas, side * 13, 6, 6.6f, 3.5f, 0xFFF1A69E);
                    }
                }
                default -> { }
            }
            path.reset();
            path.moveTo(-4, 9);
            path.quadTo(0, 13, 4, 9);
            paint.setColor(mascot.outline);
            paint.setStrokeWidth(1.2f);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void drawCat(Canvas canvas, boolean blinking, float gaze) {
            path.reset();
            path.moveTo(-19, 1);
            path.lineTo(-16, -17);
            path.quadTo(-15, -21, -12, -17);
            path.lineTo(-5, -10);
            path.quadTo(0, -12, 6, -10);
            path.lineTo(14, -18);
            path.quadTo(17, -20, 17, -16);
            path.lineTo(20, 1);
            path.cubicTo(24, 21, -23, 21, -19, 1);
            paint.setColor(INK);
            canvas.drawPath(path, paint);
            for (int side = -1; side <= 1; side += 2) {
                oval(canvas, side * 8, 2, 10, blinking ? 1.6f : 7, Color.WHITE);
                if (!blinking) oval(canvas, side * 8 + gaze, 2.4f, 3, 5, INK);
                line(canvas, side * 11, 8, side * 22, 7, 1, 0xFF777681);
                line(canvas, side * 12, 10, side * 20, 11, 1, 0xFF777681);
            }
            oval(canvas, 0, 7, 4, 2.5f, 0xFFF1A0BF);
        }
    }
}
