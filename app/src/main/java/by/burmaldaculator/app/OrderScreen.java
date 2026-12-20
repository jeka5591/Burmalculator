package by.burmaldaculator.app;

import static by.burmaldaculator.app.MainActivity.*;
import static by.burmaldaculator.app.Order.*;

import android.app.AlertDialog;
import android.content.Intent;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

final class OrderScreen {
    private static final String[] GROUPS = {"Все","Бургеры","Роллы","Курица","Снэки","Напитки","Другое"};
    private final MainActivity a;
    private final Order order = new Order();
    private LinearLayout items, filters;
    private EditText query;
    private TextView count, total;
    private int group;

    OrderScreen(MainActivity activity) {
        a = activity;
        String json = a.prefs.getString("menu", null);
        if (json == null) {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(a.getAssets().open("examples.json")))) {
                json = r.lines().collect(Collectors.joining());
            } catch (IOException e) { json = "[]"; }
        }
        order.items.addAll(read(json, false));
    }

    private List<Item> read(String json, boolean fromWebsite) {
        List<Item> list = new ArrayList<>();
        if (json == null) return list;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null || !(obj.opt("name") instanceof String) || !(obj.opt("cents") instanceof Integer)) continue;
                String name = obj.getString("name").trim();
                int cents = obj.getInt("cents");
                if (name.isEmpty() || name.length() > 90 || cents <= 0 || cents >= 100000) continue;
                list.add(new Item(name, cents, fromWebsite ? "kfc.by" : obj.getString("source"),
                        fromWebsite ? 0 : obj.getInt("qty")));
            }
        } catch (JSONException e) { list.clear(); }
        return list;
    }

    private void save() {
        JSONArray array = new JSONArray();
        try {
            for (Item item : order.items) array.put(new JSONObject().put("name", item.name)
                    .put("cents", item.cents).put("qty", item.qty).put("source", item.source));
            a.prefs.edit().putString("menu", array.toString()).apply();
        } catch (JSONException e) { a.toast("Не удалось сохранить заказ"); }
    }

    private int dp(int size) { return a.dp(size); }
    private TextView text(String string, float size, int color, boolean bold) {
        TextView t = a.label(string, size, color, bold);
        t.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        return t;
    }
    private TextView chip(String string, boolean active, Runnable click) {
        TextView button = a.label(string, 14, active ? MINT : WHITE, false);
        button.setPadding(dp(13), 0, dp(13), 0);
        a.action(button, active ? GREEN : SURFACE, 22, click);
        return button;
    }

    View create(boolean compact) {
        group = 0;
        LinearLayout root = a.box(true);
        LinearLayout heading = a.box(false);
        heading.addView(text("KFC Беларусь", compact ? 19 : 23, WHITE, true), wide());
        heading.addView(chip("С сайта", true, () -> a.startActivityForResult(
                new Intent(a, MenuActivity.class), MENU)), WRAP, MATCH);
        root.addView(heading, MATCH, dp(compact ? 34 : 40));
        boolean examples = order.items.stream().anyMatch(Item::example);
        String date = a.prefs.getString("date", "");
        String note = examples ? "Цены примерные. Загрузите меню с сайта или нажмите на блюдо, чтобы уточнить цену."
                : (date.isEmpty() ? "" : "Импорт с kfc.by · " + date + ". ") + "Нажмите на блюдо, чтобы изменить цену.";
        TextView help = text(note, compact ? 12 : 13, MUTED, false);
        int gap = dp(compact ? 6 : 11);
        help.setPadding(0, gap, 0, gap);
        root.addView(help, MATCH, WRAP);
        query = new EditText(a);
        query.setHint("Найти блюдо");
        query.setHintTextColor(MUTED);
        query.setTextSize(15);
        query.setSingleLine();
        query.setBackground(a.background(SURFACE, 14));
        query.setPadding(dp(14), 0, dp(14), 0);
        query.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        query.setCompoundDrawablePadding(dp(10));
        root.addView(query, MATCH, dp(compact ? 38 : 46));
        HorizontalScrollView bar = new HorizontalScrollView(a);
        bar.setHorizontalScrollBarEnabled(false);
        filters = a.box(false);
        bar.addView(filters, WRAP, MATCH);
        LayoutParams params = new LayoutParams(MATCH, dp(compact ? 32 : 37));
        params.topMargin = gap;
        params.bottomMargin = gap / 2;
        root.addView(bar, params);
        ScrollView scroll = new ScrollView(a);
        items = a.box(true);
        scroll.addView(items, MATCH, WRAP);
        root.addView(scroll, fill());
        LinearLayout cart = a.box(false);
        cart.setPadding(dp(17), 0, dp(17), 0);
        count = text("", 16, INK, true);
        total = text("", 16, INK, true);
        cart.addView(count, wide());
        cart.addView(total, WRAP, MATCH);
        a.action(cart, MINT, 17, this::summary);
        params = new LayoutParams(MATCH, dp(compact ? 44 : 54));
        params.topMargin = gap;
        root.addView(cart, params);
        query.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) { products(); }
        });
        drawFilters();
        products();
        updateBill();
        return root;
    }

    private void drawFilters() {
        filters.removeAllViews();
        for (int i = 0; i < GROUPS.length; i++) {
            int index = i;
            if (i != 0 && order.items.stream().noneMatch(item -> item.group() == index)) continue;
            LayoutParams params = new LayoutParams(WRAP, MATCH);
            params.rightMargin = dp(7);
            filters.addView(chip(GROUPS[i], group == i, () -> {
                group = index;
                drawFilters();
                products();
            }), params);
        }
    }

    private void products() {
        items.removeAllViews();
        String key = query.getText().toString().trim().toLowerCase(Locale.ROOT);
        for (Item item : order.items) {
            if (group != 0 && item.group() != group || !item.name.toLowerCase(Locale.ROOT).contains(key)) continue;
            LinearLayout row = a.box(false);
            row.setPadding(0, dp(14), 0, dp(14));
            LinearLayout info = a.box(true);
            info.addView(text(item.name, 16, WHITE, true));
            TextView price = text(item.price(1) + " BYN", 14, MUTED, false);
            price.setPadding(0, dp(4), 0, 0);
            info.addView(price);
            a.action(info, 0, 10, () -> edit(item));
            row.addView(info, new LayoutParams(0, WRAP, 1));
            LinearLayout controls = a.box(false);
            stepper(item, controls);
            row.addView(controls, WRAP, dp(40));
            items.addView(row, MATCH, WRAP);
            View line = new View(a);
            line.setBackgroundColor(0x18ffffff);
            items.addView(line, MATCH, dp(1));
        }
        if (items.getChildCount() == 0) items.addView(text("Ничего не найдено. Добавьте блюдо кнопкой «+» вверху.", 15, MUTED, false));
    }

    private void stepper(Item item, LinearLayout controls) {
        controls.removeAllViews();
        if (item.qty > 0) {
            controls.addView(step(item, controls, -1), dp(40), MATCH);
            controls.addView(a.label(String.valueOf(item.qty), 16, WHITE, true), dp(35), MATCH);
        }
        controls.addView(step(item, controls, 1), dp(40), MATCH);
    }

    private View step(Item item, LinearLayout controls, int amount) {
        boolean add = amount > 0;
        TextView button = a.label(add ? "+" : "−", 22, add ? MINT : WHITE, false);
        button.setContentDescription((add ? "Добавить " : "Убрать ") + item.name);
        a.action(button, add ? GREEN : SURFACE, 14, () -> {
            if (item.qty + amount > 99) { a.toast("Максимум 99 порций"); return; }
            item.qty = Math.max(0, item.qty + amount);
            stepper(item, controls);
            save();
            updateBill();
        });
        return button;
    }

    private void updateBill() {
        Bill bill = order.total();
        count.setText(bill.count > 0 ? "Заказ · " + bill.count : "Заказ");
        total.setText(bill.display());
    }

    private void summary() {
        Bill bill = order.total();
        if (bill.count == 0) { a.toast("Добавьте блюда кнопкой «+» рядом с ценой"); return; }
        StringBuilder text = new StringBuilder();
        for (Item i : order.items) {
            if (i.qty > 0) text.append(i.qty).append(" × ").append(i.name)
                    .append("   ").append(i.price(i.qty)).append(" BYN\n\n");
        }
        text.append("Без доставки и скидок.");
        if (bill.estimated) text.append(" В заказе есть примерные цены.");
        new AlertDialog.Builder(a).setTitle("Итого " + bill.display()).setMessage(text)
                .setPositiveButton("В калькулятор", (d, w) -> a.useTotal(money(bill.cents)))
                .setNeutralButton("Очистить", (d, w) -> {
                    for (Item item : order.items) item.qty = 0;
                    save();
                    updateBill();
                    products();
                }).setNegativeButton(R.string.close, null).show();
    }

    void edit(Item item) {
        LinearLayout form = a.box(true);
        form.setPadding(dp(20),dp(10),dp(20),0);
        EditText name = new EditText(a), price = new EditText(a);
        name.setSingleLine();
        name.setHint("Название");
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(90)});
        price.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        price.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789,."));
        price.setHint("Цена за порцию, BYN");
        price.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        if (item != null) {
            name.setText(item.name);
            price.setText(money(item.cents));
        }
        form.addView(name, MATCH, WRAP);
        form.addView(price, MATCH, WRAP);
        AlertDialog.Builder builder = new AlertDialog.Builder(a).setTitle(item == null ? "Новое блюдо" : "Изменить блюдо")
                .setView(form).setPositiveButton("Сохранить", null).setNegativeButton("Отмена", null);
        if (item != null) builder.setNeutralButton("Удалить", (d, w) -> {
            order.items.remove(item);
            save();
            a.render(true);
        });
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            String raw = price.getText().toString().trim().replace(',', '.');
            if (title.isEmpty()) { name.setError("Укажите название"); return; }
            Item old = order.find(title);
            if (old != null && item != old) { name.setError("Блюдо уже есть"); return; }
            if (!raw.matches("[0-9]{1,3}([.][0-9]{1,2})?") || new BigDecimal(raw).signum() == 0) {
                price.setError("От 0,01 до 999,99 BYN");
                return;
            }
            int cents = new BigDecimal(raw).movePointRight(2).intValueExact();
            if (item == null) order.items.add(0, new Item(title, cents, "manual", 0));
            else { item.name = title; item.cents = cents; item.source = "manual"; }
            save();
            dialog.dismiss();
            a.render(true);
        });
    }

    void review(String json) {
        List<Item> items = read(json, true);
        if (items.isEmpty()) { a.toast("Не удалось распознать цены"); return; }
        boolean[] selected = new boolean[items.size()];
        String[] names = new String[items.size()];
        for (int i = 0; i < items.size(); i++) {
            selected[i] = true;
            names[i] = items.get(i).name + "  ·  " + items.get(i).price(1) + " BYN";
        }
        new AlertDialog.Builder(a).setTitle("Сверьте цены с kfc.by")
                .setMultiChoiceItems(names, selected, (d, i, value) -> selected[i] = value)
                .setNegativeButton("Отмена", null).setPositiveButton("Обновить цены", (d, w) -> {
                    List<Item> incoming = new ArrayList<>();
                    for (int i = 0; i < selected.length; i++) if (selected[i]) incoming.add(items.get(i));
                    if (incoming.isEmpty()) return;
                    order.merge(incoming);
                    a.prefs.edit().putString("date", DateFormat.getDateInstance().format(new Date())).apply();
                    save();
                    a.render(true);
                }).show();
    }
}
