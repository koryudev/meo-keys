package dev.koryu.meokeys;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@SuppressLint("ViewConstructor") // Created by CatIme with an input listener.
final class KeyboardView extends FrameLayout {
    static final String DELETE = "delete", SHIFT = "shift", MODE = "mode", PAGE = "page",
            LANGUAGE = "language", SPACE = "space", ENTER = "enter", VOICE = "voice", EMOJI = "emoji";
    private static final String[] EMOJI_ROWS = {
            "😀 😄 😂 🤣 😊 😍 🤗 😘 😉 😎",
            "😇 😭 😮 😅 😆 😋 🤔 🙃 😴 😡",
            "👍 🙌 👏 🙏 💪 ❤️ ✨ 🔥 🎉"
    };
    private static final int INK = Color.rgb(32, 33, 43);
    private static final int MUTED = Color.rgb(82, 54, 71);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Listener listener;
    private final LinearLayout layout;
    private final MascotOverlay mascotOverlay;
    private final Rect keyBounds = new Rect();
    private final Vibrator vibrator;
    private final AudioManager audio;
    private SoundPool keySounds;
    private int keySound;
    private boolean keySoundReady;
    private final VibrationEffect keyPulse;
    private final SharedPreferences preferences;
    private Mascot mascot;
    private final Map<TextView, String> letterButtons = new LinkedHashMap<>();
    private KeyView shiftButton;
    private TextView languageButton;
    private TextView mascotButton;
    private KeyView repeatingKey;
    private boolean deleteRepeated;
    private boolean vietnamese = true;
    private boolean voiceAllowed;
    private boolean emojiAllowed;
    private boolean emojiOpen;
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
        FROG("Ếch Matcha", 0xFF3B6652, 0xFFACD77D, 0xFF558361),
        WOLF("Sói Xám", 0xFF26344A, 0xFF8B9CB7, 0xFF3D6287),
        BEAR("Gấu Nâu", 0xFF4A2D22, 0xFFAF7043, 0xFF8D5533);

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
            if (deleteRepeated) {
                listener.key(DELETE, false);
            } else {
                deleteRepeated = true;
                acceptKey(repeatingKey, DELETE);
            }
            handler.postDelayed(this, 65);
        }
    };

    KeyboardView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        vibrator = context.getSystemService(Vibrator.class);
        audio = context.getSystemService(AudioManager.class);
        keyPulse = vibrator != null && vibrator.hasAmplitudeControl() ? VibrationEffect.createOneShot(12, 108) : null;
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

    void reset(String enterLabel, boolean numeric, boolean voiceAllowed) {
        stopRepeat();
        this.enterLabel = enterLabel;
        this.voiceAllowed = voiceAllowed;
        emojiAllowed = !numeric;
        emojiOpen = false;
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
        deleteRepeated = false;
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

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        keySounds = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        keySounds.setOnLoadCompleteListener((pool, sample, status) -> {
            if (pool == keySounds && sample == keySound) keySoundReady = status == 0;
        });
        keySound = keySounds.load(getContext(), R.raw.meokeys_key_click, 1);
    }

    @Override protected void onDetachedFromWindow() {
        suspend();
        if (keySounds != null) {
            keySounds.release();
            keySounds = null;
            keySoundReady = false;
        }
        super.onDetachedFromWindow();
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int height = resolveSize(dp(landscape ? 224 : 292) + getPaddingBottom(), heightMeasureSpec);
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
        private final int leftGuard;
        private final int topGuard;
        private final int rightGuard;
        private final boolean guarded;
        private final Drawable icon;
        private final Runnable clearAccepted = () -> setActivated(false);

        KeyView(Context context, String id) {
            super(context);
            boolean toggle = MODE.equals(id) || LANGUAGE.equals(id) || PAGE.equals(id) || EMOJI.equals(id);
            leftGuard = dp(DELETE.equals(id) || ENTER.equals(id) ? 5 : toggle ? 3 : 0);
            topGuard = dp(ENTER.equals(id) || toggle ? 3 : 0);
            rightGuard = dp(SHIFT.equals(id) || PAGE.equals(id) ? 5 : toggle ? 3 : 0);
            guarded = leftGuard != 0 || topGuard != 0 || rightGuard != 0;
            icon = EMOJI.equals(id) && !emojiOpen ? context.getDrawable(R.drawable.key_emoji) : null;
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (icon == null) return;
            int x = (w - icon.getIntrinsicWidth()) / 2;
            int y = (h - icon.getIntrinsicHeight()) / 2;
            icon.setBounds(x, y, x + icon.getIntrinsicWidth(), y + icon.getIntrinsicHeight());
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (icon != null) icon.draw(canvas);
        }

        @Override public CharSequence getAccessibilityClassName() { return Button.class.getName(); }

        void showAccepted() {
            removeCallbacks(clearAccepted);
            setActivated(true);
            postDelayed(clearAccepted, 80);
        }

        @Override protected void onDetachedFromWindow() {
            removeCallbacks(clearAccepted);
            setActivated(false);
            super.onDetachedFromWindow();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> setPressed(startsInside(event));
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

        boolean startsInside(MotionEvent event) {
            return event.getX() >= leftGuard && event.getX() < getWidth() - rightGuard
                    && event.getY() >= topGuard;
        }

        boolean containsTouch(MotionEvent event) {
            if (guarded) return startsInside(event) && event.getY() < getHeight();
            int tolerance = dp(4);
            return event.getX() >= -tolerance && event.getY() >= -tolerance
                    && event.getX() < getWidth() + tolerance && event.getY() < getHeight() + tolerance;
        }

        @Override public boolean performClick() { return super.performClick(); }
    }

    private final class DeleteKey extends KeyView {
        DeleteKey(Context context) { super(context, DELETE); }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    stopRepeat();
                    if (!startsInside(event)) return true;
                    repeatingKey = this;
                    setPressed(true);
                    handler.postDelayed(repeat, 380);
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (!containsTouch(event)) stopRepeat();
                }
                case MotionEvent.ACTION_UP -> {
                    boolean clicked = repeatingKey == this && isPressed() && !deleteRepeated && containsTouch(event);
                    stopRepeat();
                    if (clicked) performClick();
                }
                case MotionEvent.ACTION_CANCEL -> stopRepeat();
                default -> { }
            }
            return true;
        }

    }

    private KeyView key(String title, String id, String accessibility, int color, int size) {
        KeyView view = DELETE.equals(id) ? new DeleteKey(getContext()) : new KeyView(getContext(), id);
        view.setGravity(Gravity.CENTER);
        view.setText(title);
        view.setTextSize(size);
        view.setMaxLines(1);
        view.setTextColor(color == 0xFFA33960 ? Color.WHITE : INK);
        view.setContentDescription(accessibility);
        view.setFocusable(true);
        view.setElevation(dp(1));
        view.setSoundEffectsEnabled(false);
        view.setOnClickListener(button -> acceptKey(view, id));
        return view;
    }

    private void acceptKey(KeyView view, String id) {
        view.showAccepted();
        keyHaptic(view);
        playKeySound(id);
        press(view, id);
    }

    private void playKeySound(String key) {
        if (!keySoundReady || audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        float rate = switch (key) {
            case SPACE -> 1f;
            case DELETE -> 1.22f;
            case ENTER -> .95f;
            default -> 1.14f;
        };
        keySounds.play(keySound, .92f, .92f, 1, 0, rate);
    }

    @SuppressWarnings("deprecation") // The AudioAttributes overload is needed before API 33.
    private void keyHaptic(View key) {
        if (!key.isHapticFeedbackEnabled() || Settings.System.getInt(getContext().getContentResolver(),
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0) return;
        if (keyPulse == null) {
            if (Build.VERSION.SDK_INT >= 34) {
                key.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK);
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(keyPulse, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH));
        } else {
            vibrator.vibrate(keyPulse, new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
        }
    }

    private void setKeyBackground(View view, int color) {
        setKeyBackground(view, color, 0, 0, 0);
    }

    private void setKeyBackground(View view, int color, int insetLeft, int insetY, int insetRight) {
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_pressed}, round(0xFFF5A8C3, 8));
        background.addState(new int[]{android.R.attr.state_activated}, round(0xFFF5A8C3, 8));
        background.addState(new int[]{android.R.attr.state_focused}, round(0xFFF5C1D5, 8));
        background.addState(new int[]{}, round(color, 8));
        view.setBackground(new InsetDrawable(background, insetLeft, insetY, insetRight, insetY));
    }

    private void setRowKeyBackground(KeyView key, int color) {
        setKeyBackground(key, color, Math.max(dp(2), key.leftGuard),
                Math.max(dp(2.5f), key.topGuard), Math.max(dp(2), key.rightGuard));
    }

    private KeyView add(LinearLayout row, String title, String id, String accessibility, float weight, int color, int size) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, weight);
        KeyView key = key(title, id, accessibility, color, size);
        setRowKeyBackground(key, color);
        row.addView(key, params);
        return key;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(getContext());
        layout.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
        return row;
    }

    private void halfKeySpacer(LinearLayout row) {
        row.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, .5f));
    }

    private void letters(LinearLayout row, String values, int size) {
        for (String value : values.split(" ")) {
            TextView key = add(row, value, value, value, 1, Color.WHITE, size);
            if (layer == 0 && !emojiOpen) letterButtons.put(key, value);
        }
    }

    private void reflectShift() {
        if (shiftButton == null) return;
        shiftButton.setText(capsLock ? "⇪" : "⇧");
        shiftButton.setContentDescription(capsLock ? "Khóa chữ hoa" : "Chữ hoa");
        setRowKeyBackground(shiftButton, shifted ? 0xFFF5C1D5 : 0xFFC9CBD5);
        for (var entry : letterButtons.entrySet()) {
            String title = shifted ? entry.getValue().toUpperCase(Locale.ROOT) : entry.getValue();
            entry.getKey().setText(title);
            entry.getKey().setContentDescription(title);
        }
    }

    private void reflectLanguage() {
        languageButton.setText(vietnamese ? "VI" : "EN");
        languageButton.setContentDescription(getResources().getString(
                vietnamese ? R.string.language_to_english : R.string.language_to_vietnamese));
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
        mascotButton = new KeyView(getContext(), "");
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

        languageButton = key("", LANGUAGE, "", 0xFFF0E7ED, 12);
        languageButton.setTextColor(MUTED);
        languageButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        languageButton.setPaddingRelative(dp(9), 0, dp(9), 0);
        languageButton.setCompoundDrawablePadding(dp(4));
        languageButton.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.key_language, 0, 0, 0);
        languageButton.setCompoundDrawableTintList(ColorStateList.valueOf(MUTED));
        setKeyBackground(languageButton, 0xFFF0E7ED);
        LinearLayout.LayoutParams languagePosition = new LinearLayout.LayoutParams(dp(62), dp(compact ? 27 : 32));
        languagePosition.setMarginStart(dp(6));
        bar.addView(languageButton, languagePosition);
        if (voiceAllowed) {
            ImageButton microphone = new ImageButton(getContext());
            microphone.setImageResource(R.drawable.key_microphone);
            microphone.setImageTintList(ColorStateList.valueOf(MUTED));
            microphone.setContentDescription(getResources().getString(R.string.voice_input));
            setKeyBackground(microphone, 0xFFF0E7ED);
            microphone.setOnClickListener(button -> {
                keyHaptic(button);
                listener.key(VOICE, false);
            });
            LinearLayout.LayoutParams voicePosition = new LinearLayout.LayoutParams(dp(44), dp(compact ? 27 : 32));
            voicePosition.setMarginStart(dp(4));
            bar.addView(microphone, voicePosition);
        }

        String[][] rows = {
            {"q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"},
            {"1 2 3 4 5 6 7 8 9 0", "- / : ; ( ) ₫ & @ \"", "' ? ! + = * #"},
            {"[ ] { } < > \\ | %", "~ ` ^ _ € £ ¥ • …", "© ® ° § “ ” ’"}
        };
        String[] keys = emojiOpen ? EMOJI_ROWS : rows[layer];
        letters(row(), keys[0], size);
        LinearLayout middle = row();
        boolean indent = !emojiOpen && layer != 1;
        if (indent) halfKeySpacer(middle);
        letters(middle, keys[1], size);
        if (indent) halfKeySpacer(middle);
        LinearLayout third = row();
        int function = 0xFFC9CBD5;
        if (!emojiOpen) {
            if (layer == 0) shiftButton = add(third, "⇧", SHIFT, "Chữ hoa", 1.5f, function, size);
            else add(third, layer == 1 ? "#+=" : "123", PAGE, "Đổi trang ký hiệu", 1.5f, function, 13);
        }
        letters(third, keys[2], size);
        add(third, "⌫", DELETE, "Xóa", emojiOpen ? 1 : 1.5f, function, size);

        LinearLayout bottom = row();
        if (emojiOpen) {
            add(bottom, layer == 0 ? "ABC" : "123", EMOJI, "Đóng emoji", 1.1f, function, 14);
        } else {
            add(bottom, layer == 0 ? "123" : "ABC", MODE, "Chuyển chữ và số", 1.1f, function, 14);
            if (emojiAllowed) {
                add(bottom, "", EMOJI, "Mở emoji", 1, function, 14);
            }
        }
        add(bottom, ",", ",", "Dấu phẩy", .9f, Color.WHITE, 17);
        add(bottom, "dấu cách", SPACE, "Dấu cách", emojiAllowed && !emojiOpen ? 3.1f : 3.5f, Color.WHITE, 13);
        add(bottom, ".", ".", "Dấu chấm", .9f, Color.WHITE, 17);
        boolean newline = enterLabel.equals("↵");
        add(bottom, enterLabel, ENTER, newline ? "Xuống dòng" : enterLabel,
                1.45f, newline ? function : 0xFFA33960, newline ? size : 14);
        reflectShift();
        reflectLanguage();
    }

    private void press(TextView view, String id) {
        view.getDrawingRect(keyBounds);
        offsetDescendantRectToMyCoords(view, keyBounds);
        mascotOverlay.hit(id, keyBounds.exactCenterX() - mascotOverlay.getLeft(),
                keyBounds.exactCenterY() - mascotOverlay.getTop());
        switch (id) {
            case MODE -> layer = layer == 0 ? 1 : 0;
            case PAGE -> layer = layer == 1 ? 2 : 1;
            case EMOJI -> emojiOpen = !emojiOpen;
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
                listener.key(output, vietnamese && layer == 0 && !emojiOpen);
                if (emojiOpen || id.length() != 1 || !shifted || capsLock) return;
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
        private static final int RHYTHM_GAP_MS = 230;
        private static final int WOLF_HOWL_MS = 290;
        private static final int WOLF_FLASH_MS = 175;
        private static final int FROG_FLOAT_MS = 460;
        private static final int FROG_POP_MS = 180;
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
        private long howlAt = -1000;
        private long popAt = -1000;
        private int rhythmHits;
        private int bubbleLevel;
        private int poppedLevel;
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
            howlAt = popAt = -1000;
            rhythmHits = bubbleLevel = poppedLevel = 0;
            stamps.clear();
            invalidate();
        }

        private void requestFrame(long now) {
            if (framePending || !isShown()) return;
            framePending = true;
            long interval = powerSaving || now - lastHit >= 240 ? 34 : 17;
            postDelayed(frame, Math.max(0, lastFrame + interval - now));
        }

        void hit(String key, float x, float y) {
            if (!motionEnabled || LANGUAGE.equals(key)) return;
            long now = SystemClock.uptimeMillis();
            long interval = now - lastHit;
            lastHit = now;
            if (now - lastBlink >= 3900) {
                lastBlink = now;
                blinkUntil = now + 125;
            }
            switch (mascot) {
                case WOLF -> {
                    rhythmHits = interval > RHYTHM_GAP_MS ? 1 : Math.min(4, rhythmHits + 1);
                    if (rhythmHits == 3) howlAt = now;
                    addStamp(x, y, now);
                }
                case FROG -> {
                    if (".".equals(key)) {
                        if (interval < FROG_FLOAT_MS && bubbleLevel > 0) {
                            popAt = now;
                            poppedLevel = bubbleLevel;
                        }
                        bubbleLevel = 0;
                    } else {
                        bubbleLevel = interval > RHYTHM_GAP_MS ? 1 : Math.min(5, bubbleLevel + 1);
                    }
                }
                default -> reachForKey(x, y, now, interval < 110);
            }
            requestFrame(now);
        }

        private void reachForKey(float x, float y, long now, boolean fast) {
            int preferred = x < getWidth() * .79f ? 0 : 1;
            int paw = now - starts[preferred] < 155 ? 1 - lastPaw : preferred;
            lastPaw = paw;
            int duration = mascot == Mascot.BEAR ? (fast ? 51 : 94) : (fast ? 43 : 77);
            targets[paw].set(x, y);
            starts[paw] = now;
            travel[paw] = duration;
            addStamp(x, y, now + duration);
        }

        private void addStamp(float x, float y, long time) {
            if (stamps.size() == 12) stamps.removeFirst();
            stamps.addLast(new Stamp(x, y, time));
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
            if (mascot == Mascot.WOLF || mascot == Mascot.FROG) {
                drawToolbarReaction(canvas, x, compact, now, sinceHit, pulse);
                return;
            }
            float y = dp((compact ? 17 : 23) + (mascot == Mascot.RABBIT ? 6 : 0));
            while (!stamps.isEmpty() && now - stamps.peekFirst().time() > 420) stamps.removeFirst();
            for (Stamp stamp : stamps) {
                long age = now - stamp.time();
                if (age < 0 || age > 420) continue;
                int tint = (Math.round(114 * (1 - age / 420f)) << 24) | (mascot.stamp & 0xFFFFFF);
                if (mascot == Mascot.BEAR && age < 160) {
                    paint.setColor((Math.round(145 * (1 - age / 160f)) << 24) | (mascot.stamp & 0xFFFFFF));
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(1.5f));
                    canvas.drawCircle(stamp.x(), stamp.y(), dp(6) + dp(13) * age / 160f, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
                oval(canvas, stamp.x(), stamp.y() + dp(6), dp(9), dp(6), tint);
                for (int toe = -1; toe <= 1; toe++) oval(canvas, stamp.x() + dp(toe * 4),
                        stamp.y() + dp(toe == 0 ? 0 : 2), dp(3), dp(4), tint);
            }
            for (int paw = 0; paw < 2; paw++) {
                float sx = x + dp(paw == 0 ? -8 : 8), sy = y + dp(8);
                long age = now - starts[paw];
                float phase = age < travel[paw] ? age / (float) travel[paw]
                        : Math.max(0, 1 - Math.max(0, age - travel[paw] - CONTACT_MS) / (float) RETRACT_MS);
                float reach = mascot == Mascot.BEAR ? phase * phase : (float) Math.sin(Math.PI * .5 * phase);
                float endX = sx + (targets[paw].x - sx) * reach;
                float endY = sy + dp(17) + (targets[paw].y - sy - dp(17)) * reach;
                int thickness = mascot == Mascot.BEAR ? 10 : mascot == Mascot.PANDA ? 8 : 7;
                line(canvas, sx, sy, endX, endY, dp(thickness), mascot.outline);
                if (mascot == Mascot.RABBIT) {
                    line(canvas, sx, sy, endX, endY, dp(4), mascot.fur);
                }
                if (mascot == Mascot.BEAR) {
                    line(canvas, sx, sy, endX, endY, dp(thickness - 3), mascot.fur);
                    oval(canvas, endX, endY, dp(thickness + 2), dp(thickness), mascot.outline);
                    oval(canvas, endX, endY, dp(thickness - 1), dp(thickness - 3), mascot.fur);
                }
            }

            canvas.save();
            canvas.translate(x, y);
            float scale = dp(100) / 100f * (mascot == Mascot.RABBIT ? (compact ? .64f : .79f) : 1f);
            canvas.scale(scale, scale);
            boolean blinking = now < blinkUntil;
            float gaze = sinceHit < 240 ? (targets[lastPaw].x < x ? -1.4f : 1.4f) : 0;
            if (mascot == Mascot.BEAR) {
                float impact = (now - starts[lastPaw] - travel[lastPaw]) / 145f;
                float squash = impact >= 0 && impact < 1 ? (float) Math.sin(Math.PI * impact) * .16f : 0;
                canvas.scale(1 + squash * .6f, 1 - squash, 0, 12);
            }
            if (mascot == Mascot.CAT) drawCat(canvas, blinking, gaze);
            else drawAnimal(canvas, blinking, gaze, pulse);
            canvas.restore();
            if (!stamps.isEmpty() || sinceHit < 240) requestFrame(now);
        }

        private void drawToolbarReaction(Canvas canvas, float x, boolean compact, long now, long sinceHit, float pulse) {
            boolean wolf = mascot == Mascot.WOLF;
            long howlAge = now - howlAt;
            long popAge = now - popAt;
            boolean howling = wolf && howlAge < WOLF_HOWL_MS;
            boolean bubble = !wolf && bubbleLevel > 0 && sinceHit < FROG_FLOAT_MS;
            boolean popping = !wolf && popAge < FROG_POP_MS;
            if (wolf) {
                while (!stamps.isEmpty() && now - stamps.peekFirst().time() >= WOLF_FLASH_MS) stamps.removeFirst();
                for (Stamp stamp : stamps) {
                    float progress = (now - stamp.time()) / (float) WOLF_FLASH_MS;
                    int blue = (Math.round(175 * (1 - progress)) << 24) | 0x437BC2;
                    oval(canvas, stamp.x() - dp(9), stamp.y() - dp(10), dp(9), dp(2.5f), blue);
                    oval(canvas, stamp.x() + dp(9), stamp.y() - dp(10), dp(9), dp(2.5f), blue);
                }
            }
            canvas.save();
            canvas.translate(x, dp(compact ? 17 : 23));
            float scale = dp(100) / 100f * (compact ? .82f : 1f);
            canvas.scale(scale, scale);
            if (wolf) {
                float howl = howling ? (float) Math.sin(Math.PI * howlAge / WOLF_HOWL_MS) : 0;
                canvas.save();
                canvas.translate(0, -3 * howl);
                canvas.rotate(-14 * howl);
                drawWolf(canvas, now < blinkUntil, pulse, howl);
                canvas.restore();
                if (howling) {
                    oval(canvas, 27 + 5 * howl, -7, 8, 2.6f, 0xFF5579AE);
                    oval(canvas, 31 + 5 * howl, -13, 6, 2.2f, 0xFF7896C2);
                }
            } else {
                drawAnimal(canvas, now < blinkUntil, 0, pulse);
                if (bubble && !popping) {
                    oval(canvas, 12, 7, 5, 4, mascot.outline);
                    drawBubble(canvas, sinceHit);
                }
                if (popping) drawBubblePop(canvas, popAge);
            }
            canvas.restore();
            if (sinceHit < 220 || howling || bubble || popping || !stamps.isEmpty()) requestFrame(now);
        }

        private void drawBubble(Canvas canvas, long age) {
            float size = 6 + 2.7f * (bubbleLevel - 1 + Math.min(1, age / 100f));
            float opacity = Math.min(1, (FROG_FLOAT_MS - age) / 135f);
            float cy = -2 - age / 95f;
            oval(canvas, 34, cy, size + 2, size + 2, (Math.round(205 * opacity) << 24) | 0x4D8876);
            oval(canvas, 34, cy, size, size, (Math.round(245 * opacity) << 24) | 0xC3F7E8);
            oval(canvas, 34 - size * .2f, cy - size * .24f, size * .25f, size * .22f,
                    (Math.round(230 * opacity) << 24) | 0xFFFFFF);
        }

        private void drawBubblePop(Canvas canvas, long age) {
            float progress = age / (float) FROG_POP_MS;
            float radius = 4 + poppedLevel * 1.2f + progress * 10;
            int color = (Math.round(210 * (1 - progress)) << 24) | 0x4E9E89;
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3;
                oval(canvas, 34 + radius * (float) Math.cos(angle), -4 + radius * (float) Math.sin(angle),
                        3.4f, 3.4f, color);
            }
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
                case BEAR -> drawBear(canvas, blinking, gaze);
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

        private void drawWolf(Canvas canvas, boolean blinking, float flick, float howl) {
            path.reset();
            path.moveTo(-20, -2);
            path.lineTo(-17 - 4 * flick, -20 + 4 * flick);
            path.lineTo(-7, -11);
            path.quadTo(0, -14, 7, -11);
            path.lineTo(17 + 4 * flick, -20 + 2 * flick);
            path.lineTo(20, -2);
            path.lineTo(23, 4);
            path.lineTo(15, 11);
            path.quadTo(0, 20, -15, 11);
            path.lineTo(-23, 4);
            path.close();
            paint.setColor(mascot.outline);
            canvas.drawPath(path, paint);
            oval(canvas, 0, 0, 36, 24, mascot.fur);
            oval(canvas, 0, 8, 23, 12, 0xFFDCE4EF);
            for (int side = -1; side <= 1; side += 2) {
                oval(canvas, side * 8, 1, 9, blinking || howl > .35f ? 1.4f : 5, 0xFFFFDB86);
                if (!blinking && howl <= .35f) oval(canvas, side * 8, 1, 3, 4.5f, mascot.outline);
                line(canvas, side * 12, -3, side * 5, -1, 1.6f, mascot.outline);
            }
            oval(canvas, 0, 5.7f, 6, 4, mascot.outline);
            if (howl > 0) oval(canvas, 2, 10, 2 + 5 * howl, 2 + 8 * howl, mascot.outline);
        }

        private void drawBear(Canvas canvas, boolean blinking, float gaze) {
            for (int side = -1; side <= 1; side += 2) {
                outlinedOval(canvas, side * 15, -11, 12, 12, mascot.fur);
                oval(canvas, side * 15, -11, 6, 6, 0xFFDF9E67);
            }
            outlinedOval(canvas, 0, 1, 42, 30, mascot.fur);
            oval(canvas, 0, 7, 23, 14, 0xFFE9B888);
            for (int side = -1; side <= 1; side += 2) {
                oval(canvas, side * 8 + gaze * .55f, 1, 4, blinking ? 1.2f : 5, mascot.outline);
                line(canvas, side * 12, -5, side * 5, -4, 2, mascot.outline);
            }
            oval(canvas, 0, 5, 7, 4.7f, mascot.outline);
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
