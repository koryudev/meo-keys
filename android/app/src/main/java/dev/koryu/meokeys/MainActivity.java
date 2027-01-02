package dev.koryu.meokeys;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFFFFF7F8);
        if (Build.VERSION.SDK_INT >= 30) scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            var ime = insets.getInsets(WindowInsets.Type.ime());
            if (Build.VERSION.SDK_INT >= 35) view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
        });
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(24), dp(24), dp(24), dp(24));
        column.setFocusableInTouchMode(true);
        scroll.addView(column, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.cat_icon);
        icon.setBackground(rounded(0xFFFBD9E6, 19));
        icon.setClipToOutline(true);
        icon.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        column.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));
        text(column, "Mèo Keys", 34, 0xFF20212B, true, 12);
        text(column, "Bàn phím mèo cho tiếng Việt và tiếng Anh. Mèo chạm theo từng phím bạn gõ.", 16, 0xFF5B4656, false, 4);

        button(column, "1. Bật Mèo Keys", true,
                () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        button(column, "2. Chọn Mèo Keys", false,
                () -> ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker());
        text(column, "Gõ thử", 21, 0xFF20212B, true, 22);
        EditText field = new EditText(this);
        field.setHint("Ví dụ: Chaof banj");
        field.setContentDescription("Ô gõ thử Mèo Keys");
        field.setGravity(Gravity.TOP);
        field.setTextSize(17);
        field.setTextColor(0xFF20212B);
        field.setHintTextColor(0xFF705C6A);
        field.setPadding(dp(15), dp(14), dp(15), dp(14));
        field.setBackground(rounded(Color.WHITE, 15));
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setSaveEnabled(false);
        field.setImportantForAutofill(EditText.IMPORTANT_FOR_AUTOFILL_NO);
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(-1, dp(86));
        fieldParams.topMargin = dp(8);
        column.addView(field, fieldParams);
        text(column, "Chạm VI/EN cạnh tên linh vật để đổi giữa Telex và tiếng Anh. Dùng nút bàn phím của Android hoặc mục 2 ở trên để chọn bàn phím hệ thống.", 14, 0xFF5B4656, false, 10);
        text(column, "Chạm nút tên linh vật ở đầu bàn phím để đổi nhân vật.", 14, 0xFF5B4656, false, 10);
        text(column, "Xử lý trên thiết bị. Mèo Keys không lưu hoặc gửi nội dung bạn gõ.", 14, 0xFF5B4656, false, 14);
        column.requestFocus();
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private void text(LinearLayout parent, String value, int size, int color, boolean bold, int top) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setLineSpacing(dp(2), 1);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        parent.addView(text, params);
    }

    private void button(LinearLayout parent, String title, boolean primary, Runnable click) {
        Button button = new Button(this);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTextColor(primary ? Color.WHITE : 0xFF512439);
        button.setBackgroundTintList(ColorStateList.valueOf(primary ? 0xFFA33960 : 0xFFF7DDE8));
        button.setOnClickListener(view -> click.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.topMargin = dp(primary ? 15 : 3);
        parent.addView(button, params);
    }
}
