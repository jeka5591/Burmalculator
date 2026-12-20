package by.burmaldaculator.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final int MINT = 0xff70e8c3, INK = 0xff08241c, WHITE = 0xfff4f7f8,
            MUTED = 0xffa0a9ad, SURFACE = 0xff222629, GREEN = 0xff203b36;
    static final int MATCH = LayoutParams.MATCH_PARENT, WRAP = LayoutParams.WRAP_CONTENT;
    static final int MENU = 1;
    private Typeface regular, medium;
    private final Calculator calc = new Calculator();
    private final List<String[]> history = new ArrayList<>();
    private TextView result, formula;
    private FrameLayout frame;
    private boolean food;
    private Toast message;
    SharedPreferences prefs;
    private OrderScreen order;

    static void show(Activity activity, View root) {
        if (Build.VERSION.SDK_INT >= 35) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(edges.left, edges.top, edges.right, edges.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        activity.setContentView(root);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("local", MODE_PRIVATE);
        regular = new Typeface.Builder(getAssets(), "fonts/Onest.ttf").setFontVariationSettings("'wght' 440").build();
        medium = new Typeface.Builder(getAssets(), "fonts/Onest.ttf").setFontVariationSettings("'wght' 580").build();
        try {
            JSONArray entries = new JSONArray(prefs.getString("history", "[]"));
            for (int i = 0; i < entries.length(); i++) {
                JSONArray pair = entries.getJSONArray(i);
                history.add(new String[]{pair.getString(0), pair.getString(1)});
            }
        } catch (JSONException ignored) { history.clear(); }
        order = new OrderScreen(this);
        frame = new FrameLayout(this);
        show(this, frame);
        render(state != null && state.getBoolean("food"));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("food", food);
        super.onSaveInstanceState(state);
    }

    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        render(food);
    }

    int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    LinearLayout box(boolean vertical) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }
    static LayoutParams fill() { return new LayoutParams(MATCH, 0, 1); }
    static LayoutParams wide() { return new LayoutParams(0, MATCH, 1); }
    TextView label(String name, float size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(name);
        text.setTextColor(color);
        text.setTextSize(size);
        text.setTypeface(bold ? medium : regular);
        text.setGravity(Gravity.CENTER);
        text.setIncludeFontPadding(false);
        text.setLetterSpacing(-0.02f);
        return text;
    }
    GradientDrawable background(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    void action(View view, int color, int radius, Runnable click) {
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                background(color, radius), null));
        view.setOnClickListener(v -> click.run());
        view.setFocusable(true);
    }
    ImageView icon(int resource, int color, int size, String name) {
        ImageView view = new ImageView(this);
        Drawable drawable = getDrawable(resource).mutate();
        if (color != 0) drawable.setTint(color);
        view.setImageDrawable(drawable);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setAdjustViewBounds(true);
        view.setMaxHeight(dp(size));
        view.setMaxWidth(dp(size));
        view.setContentDescription(name);
        return view;
    }
    void toast(String text) {
        if (message != null) message.cancel();
        message = Toast.makeText(this, text, Toast.LENGTH_SHORT);
        message.show();
    }

    void render(boolean menu) {
        food = menu;
        frame.removeAllViews();
        Configuration config = getResources().getConfiguration();
        boolean landscape = config.screenWidthDp > config.screenHeightDp && config.screenHeightDp < 590;
        boolean small = config.screenHeightDp < 650;
        int pad = dp(small ? 12 : 19);
        LinearLayout root = box(!landscape);
        root.setPadding(pad, dp(small ? 8 : 16), pad, dp(small ? 10 : 18));
        frame.addView(root, new FrameLayout.LayoutParams(
                Math.min(dp(config.screenWidthDp), dp(landscape ? 920 : 520)), MATCH, Gravity.CENTER));
        LinearLayout left = root;
        if (landscape) {
            left = box(true);
            LayoutParams params = new LayoutParams(0, MATCH, .85f);
            params.rightMargin = dp(15);
            root.addView(left, params);
        }
        LinearLayout header = box(false);
        left.addView(header, MATCH, dp(small ? 40 : 44));
        header.addView(icon(R.drawable.ic_brand, 0, 32, null), dp(32), dp(32));
        TextView title = label("Burmaldaculator", config.screenWidthDp < 340 || landscape ? 17 : 19, WHITE, true);
        title.setLetterSpacing(-.04f);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        title.setPadding(dp(7), 0, 0, 0);
        title.setSingleLine();
        title.setAutoSizeTextTypeUniformWithConfiguration(12, 19, 1, TypedValue.COMPLEX_UNIT_SP);
        header.addView(title, wide());
        ImageView command = icon(menu ? R.drawable.ic_plus : R.drawable.ic_history, WHITE, 22,
                menu ? "Добавить блюдо" : "История");
        int inset = dp(small ? 9 : 11);
        command.setPadding(inset, inset, inset, inset);
        action(command, SURFACE, 24, () -> {
            if (food) order.edit(null); else showHistory();
        });
        header.addView(command, dp(small ? 40 : 44), MATCH);

        if (menu) {
            if (landscape) left.addView(new View(this), fill());
            LayoutParams params = landscape ? wide() : fill();
            if (!landscape) params.topMargin = dp(small ? 8 : 15);
            root.addView(order.create(small), params);
        } else {
            LayoutParams display = fill();
            display.weight = landscape ? 1 : .42f;
            display.topMargin = dp(small ? 5 : 14);
            display.bottomMargin = dp(small ? 12 : 24);
            left.addView(display(small), display);
            root.addView(keys(small), landscape ? wide() : fill());
            update();
        }
        LinearLayout nav = box(false);
        nav.setBackground(background(0xff191d20, 40));
        nav.setPadding(dp(5), dp(5), dp(5), dp(5));
        LayoutParams params = new LayoutParams(MATCH, dp(small ? 52 : 60));
        params.topMargin = dp(small ? 9 : 18);
        left.addView(nav, params);
        tab(nav, false, R.drawable.ic_calc, "Калькулятор");
        tab(nav, true, R.drawable.ic_bag, "Меню KFC");
    }

    private void tab(LinearLayout nav, boolean menu, int resource, String name) {
        boolean active = food == menu;
        int color = active ? MINT : MUTED;
        LinearLayout tab = box(false);
        tab.setGravity(Gravity.CENTER);
        tab.setSelected(active);
        tab.setContentDescription(name);
        tab.addView(icon(resource, color, 19, null), dp(19), dp(19));
        TextView text = label(name, 14, color, true);
        text.setPadding(dp(6), 0, 0, 0);
        text.setSingleLine();
        text.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        tab.addView(text, WRAP, MATCH);
        action(tab, active ? 0xff2b3335 : 0, 36, () -> { if (!active) render(menu); });
        nav.addView(tab, wide());
    }

    private View display(boolean small) {
        LinearLayout display = box(false);
        display.setGravity(Gravity.BOTTOM);
        ImageView copy = icon(R.drawable.ic_copy, MUTED, 22, "Копировать результат");
        copy.setPadding(dp(10),dp(10),dp(10),dp(10));
        action(copy, 0, 24, () -> {
            try {
                String value = calc.value().replace('.', ',');
                getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Burmaldaculator", value));
                if (Build.VERSION.SDK_INT < 33) toast("Результат скопирован");
            } catch (ArithmeticException e) { toast(e.getMessage()); }
        });
        LayoutParams copyParams = new LayoutParams(dp(42), dp(42));
        copyParams.bottomMargin = dp(small ? 0 : 11);
        display.addView(copy, copyParams);
        LinearLayout numbers = box(true);
        numbers.setGravity(Gravity.BOTTOM);
        display.addView(numbers, wide());
        formula = label("", small ? 17 : 22, MUTED, false);
        formula.setGravity(Gravity.END | Gravity.BOTTOM);
        formula.setMaxLines(1);
        formula.setEllipsize(TextUtils.TruncateAt.START);
        numbers.addView(formula, MATCH, WRAP);
        result = label("0", 84, WHITE, false);
        result.setLetterSpacing(-.05f);
        result.setMaxLines(1);
        result.setAutoSizeTextTypeUniformWithConfiguration(10, small ? 62 : 88, 1, TypedValue.COMPLEX_UNIT_SP);
        result.setGravity(Gravity.END | Gravity.BOTTOM);
        numbers.addView(result, fill());
        return display;
    }

    private View keys(boolean small) {
        String[] names = {"AC","back","%","÷","7","8","9","×","4","5","6","−","1","2","3","+","±","0",".","="};
        int[] icons = {0,R.drawable.ic_delete,0,R.drawable.ic_divide,0,0,0,R.drawable.ic_times,
                0,0,0,R.drawable.ic_minus,0,0,0,R.drawable.ic_plus,R.drawable.ic_sign,0,0,R.drawable.ic_equal};
        LinearLayout keypad = box(true);
        int gap = dp(small ? 8 : 11);
        for (int r = 0; r < 5; r++) {
            LinearLayout row = box(false);
            LayoutParams rowParams = fill();
            if (r > 0) rowParams.topMargin = gap;
            keypad.addView(row, rowParams);
            for (int c = 0; c < 4; c++) {
                int i = r * 4 + c;
                String key = names[i];
                String name = i == 1 ? "Удалить цифру" : i == 18 ? "," : key;
                int color = i == 19 ? INK : c == 3 ? MINT : WHITE;
                int bg = i == 19 ? MINT : c == 3 ? GREEN : r == 0 ? 0xff33383e : SURFACE;
                View face;
                if (icons[i] == 0) {
                    face = label(name, (r == 0 ? 25 : 32) - (small ? 4 : 0), color, false);
                } else {
                    FrameLayout tile = new FrameLayout(this);
                    int size = dp((c == 3 ? 32 : 27) - (small ? 4 : 0));
                    tile.addView(icon(icons[i], color, 32, null),
                            new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
                    tile.setContentDescription(name);
                    face = tile;
                }
                action(face, bg, small ? 17 : 22, () -> press(key));
                LayoutParams params = wide();
                if (c > 0) params.leftMargin = gap;
                row.addView(face, params);
            }
        }
        return keypad;
    }

    private void press(String key) {
        try {
            String entry = calc.press(key);
            if (entry != null) {
                history.add(0, new String[]{entry, calc.value()});
                if (history.size() > 30) history.remove(30);
                saveHistory();
            }
        } catch (ArithmeticException e) { toast(e.getMessage()); }
        update();
    }

    private void update() {
        formula.setText(calc.formula());
        formula.setVisibility(calc.formula().isEmpty() ? View.GONE : View.VISIBLE);
        try { result.setText(Calculator.format(calc.value())); }
        catch (ArithmeticException e) { result.setText("—"); }
    }

    void useTotal(String value) {
        calc.reset(value.replace(',', '.'), "KFC · BYN");
        render(false);
    }

    private void saveHistory() {
        JSONArray array = new JSONArray();
        for (String[] pair : history) array.put(new JSONArray().put(pair[0]).put(pair[1]));
        prefs.edit().putString("history", array.toString()).apply();
    }

    private void showHistory() {
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle("История");
        if (history.isEmpty()) dialog.setMessage("Здесь появятся последние 30 вычислений после нажатия «=».");
        else {
            String[] lines = new String[history.size()];
            for (int i = 0; i < lines.length; i++) {
                String[] pair = history.get(i);
                lines[i] = pair[0] + " " + Calculator.format(pair[1]);
            }
            dialog.setItems(lines, (d, i) -> {
                calc.reset(history.get(i)[1], history.get(i)[0]);
                update();
            }).setNeutralButton("Очистить", (d, i) -> { history.clear(); saveHistory(); });
        }
        dialog.setNegativeButton(R.string.close, null).show();
    }

    @Override protected void onActivityResult(int request, int code, Intent data) {
        super.onActivityResult(request, code, data);
        if (request == MENU && code == RESULT_OK && data != null) {
            if (!food) render(true);
            order.review(data.getStringExtra("items"));
        }
    }

    @Override public void onBackPressed() {
        if (food) render(false); else super.onBackPressed();
    }
}
