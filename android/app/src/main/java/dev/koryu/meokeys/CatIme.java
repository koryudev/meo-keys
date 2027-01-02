package dev.koryu.meokeys;

import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.icu.text.BreakIterator;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.view.inputmethod.SurroundingText;
import android.widget.Toast;

public final class CatIme extends InputMethodService {
    private KeyboardView keyboard;
    private boolean listeningForMotionChanges;
    private final BroadcastReceiver powerChanges = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refreshMotionSettings(); }
    };
    private final ContentObserver animationScale = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange) { refreshMotionSettings(); }
    };

    @Override public View onCreateInputView() {
        keyboard = new KeyboardView(this, this::key);
        return keyboard;
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        if (keyboard != null) {
            int type = info.inputType & InputType.TYPE_MASK_CLASS;
            keyboard.reset(label(info), type == InputType.TYPE_CLASS_NUMBER || type == InputType.TYPE_CLASS_PHONE
                    || type == InputType.TYPE_CLASS_DATETIME, canDictate(info));
        }
        startMotionUpdates();
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        suspendKeyboard();
        super.onFinishInputView(finishingInput);
    }

    @Override public void onWindowShown() {
        super.onWindowShown();
        startMotionUpdates();
    }

    @Override public void onWindowHidden() {
        suspendKeyboard();
        super.onWindowHidden();
    }

    @Override public void onDestroy() {
        suspendKeyboard();
        super.onDestroy();
    }

    private void startMotionUpdates() {
        if (!listeningForMotionChanges) {
            IntentFilter filter = new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(powerChanges, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(powerChanges, filter);
            getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, animationScale);
            listeningForMotionChanges = true;
        }
        refreshMotionSettings();
    }

    private void refreshMotionSettings() {
        if (keyboard == null) return;
        boolean powerSaving = getSystemService(PowerManager.class).isPowerSaveMode();
        // The framework animator can report disabled in Battery Saver even if the user left motion enabled.
        boolean motionEnabled = Settings.Global.getFloat(
                getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
        keyboard.setMotionSettings(powerSaving, motionEnabled);
    }

    private void suspendKeyboard() {
        if (listeningForMotionChanges) {
            unregisterReceiver(powerChanges);
            getContentResolver().unregisterContentObserver(animationScale);
            listeningForMotionChanges = false;
        }
        if (keyboard != null) keyboard.suspend();
    }

    private static int action(EditorInfo info) {
        return info.imeOptions & EditorInfo.IME_MASK_ACTION;
    }

    private static String label(EditorInfo info) {
        if ((info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "↵";
        if (info.actionLabel != null && info.actionLabel.length() <= 8) return info.actionLabel.toString();
        return switch (action(info)) {
            case EditorInfo.IME_ACTION_GO -> "Đi";
            case EditorInfo.IME_ACTION_SEND -> "Gửi";
            case EditorInfo.IME_ACTION_SEARCH -> "Tìm";
            case EditorInfo.IME_ACTION_NEXT -> "Tiếp";
            case EditorInfo.IME_ACTION_DONE -> "Xong";
            case EditorInfo.IME_ACTION_PREVIOUS -> "Trước";
            default -> "↵";
        };
    }

    private static boolean canReadContext(EditorInfo info) {
        if (info == null || (info.inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false;
        int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
        return variation != InputType.TYPE_TEXT_VARIATION_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                && variation != InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                && variation != InputType.TYPE_TEXT_VARIATION_URI;
    }

    private static boolean canDictate(EditorInfo info) {
        return canReadContext(info) && (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) == 0;
    }

    private static boolean isVoiceKeyboard(InputMethodInfo method) {
        int count = method.getSubtypeCount();
        if (count == 0) return false;
        for (int i = 0; i < count; i++) {
            if (!"voice".equalsIgnoreCase(method.getSubtypeAt(i).getMode())) return false;
        }
        return true;
    }

    private void startDictation() {
        InputMethodManager manager = getSystemService(InputMethodManager.class);
        for (var shortcut : manager.getShortcutInputMethodsAndSubtypes().entrySet()) {
            for (InputMethodSubtype subtype : shortcut.getValue()) {
                if ("voice".equalsIgnoreCase(subtype.getMode())) {
                    if (Build.VERSION.SDK_INT >= 28) switchInputMethod(shortcut.getKey().getId(), subtype);
                    else switchInputMethod(shortcut.getKey().getId());
                    return;
                }
            }
        }
        for (InputMethodInfo method : manager.getEnabledInputMethodList()) {
            if (isVoiceKeyboard(method)) {
                switchInputMethod(method.getId());
                return;
            }
        }
        Toast.makeText(this, R.string.voice_enable_provider, Toast.LENGTH_SHORT).show();
        manager.showInputMethodPicker();
    }

    private void key(String key, boolean telex) {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        switch (key) {
            case KeyboardView.VOICE -> {
                if (canDictate(info)) startDictation();
            }
            case KeyboardView.DELETE -> delete(connection, canReadContext(info));
            case KeyboardView.SPACE -> connection.commitText(" ", 1);
            case KeyboardView.ENTER -> {
                if (!sendDefaultEditorAction(true)) {
                    if (info != null && info.actionLabel != null && info.actionId != 0
                            && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
                        connection.performEditorAction(info.actionId);
                    } else if (info == null || info.inputType == InputType.TYPE_NULL) {
                        sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_ENTER);
                    } else connection.commitText("\n", 1);
                }
            }
            default -> insert(connection, key, telex && canReadContext(info));
        }
    }

    private void delete(InputConnection connection, boolean readContext) {
        CharSequence selection = connection.getSelectedText(0);
        if (selection != null && selection.length() > 0) {
            connection.commitText("", 1);
            return;
        }
        if (readContext) {
            CharSequence previous = connection.getTextBeforeCursor(128, 0);
            if (previous != null && previous.length() > 0) {
                BreakIterator iterator = BreakIterator.getCharacterInstance();
                iterator.setText(previous.toString());
                iterator.last();
                int boundary = iterator.previous();
                if (boundary >= 0 && connection.deleteSurroundingText(previous.length() - boundary, 0)) return;
            }
        }
        if (!connection.deleteSurroundingTextInCodePoints(1, 0)) sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DEL);
    }

    private static void insert(InputConnection connection, String key, boolean telex) {
        if (!telex || key.length() != 1 || !Character.isLetter(key.charAt(0))) {
            connection.commitText(key, 1);
            return;
        }
        String before = contextForTelex(connection);
        Telex.Edit edit = before.isEmpty() ? new Telex.Edit(0, key) : Telex.apply(before, key);
        if (edit.delete() == 0) {
            connection.commitText(edit.insert(), 1);
            return;
        }
        connection.beginBatchEdit();
        try {
            if (connection.deleteSurroundingText(edit.delete(), 0)) {
                if (!edit.insert().isEmpty()) connection.commitText(edit.insert(), 1);
            } else connection.commitText(key, 1);
        } finally {
            connection.endBatchEdit();
        }
    }

    private static String contextForTelex(InputConnection connection) {
        if (Build.VERSION.SDK_INT >= 31) {
            SurroundingText snapshot = connection.getSurroundingText(64, 1, 0);
            if (snapshot != null) {
                CharSequence text = snapshot.getText();
                int start = snapshot.getSelectionStart();
                if (start != snapshot.getSelectionEnd() || start < 0 || start > text.length()
                        || (start < text.length() && continuesWord(text.charAt(start)))) return "";
                return text.subSequence(Math.max(0, start - 64), start).toString();
            }
        }
        CharSequence selection = connection.getSelectedText(0);
        if (selection != null && selection.length() > 0) return "";
        CharSequence after = connection.getTextAfterCursor(1, 0);
        if (after != null && after.length() > 0 && continuesWord(after.charAt(0))) return "";
        CharSequence before = connection.getTextBeforeCursor(64, 0);
        return before == null ? "" : before.toString();
    }

    private static boolean continuesWord(char value) {
        int type = Character.getType(value);
        return Character.isLetter(value) || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK || type == Character.ENCLOSING_MARK;
    }
}
