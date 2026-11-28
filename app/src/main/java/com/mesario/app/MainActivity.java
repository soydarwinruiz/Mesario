package com.mesario.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final int PAGE = 0xfff4f6f2;
    private static final int INK = 0xff172e27;
    private static final int MUTED = 0xff53685e;
    private static final int FOREST = 0xff16483d;
    private static final int LIME = 0xffccf1a7;
    private static final int TINT = 0xffe4ede5;
    private static final int EXPENSE = 0xffa63e32;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Ledger.LOCALE);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Ledger.LOCALE);

    private Ledger ledger;
    private YearMonth month = YearMonth.now();
    private int tab;
    private LinearLayout body;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            ledger = new Ledger(getPreferences(MODE_PRIVATE).getString("ledger", null));
        } catch (JSONException | RuntimeException error) {
            new AlertDialog.Builder(this).setTitle("Mesario")
                .setMessage("No se pudieron abrir tus datos guardados.")
                .setPositiveButton("Cerrar", (dialog, which) -> finish())
                .setCancelable(false).show();
            return;
        }
        if (state != null) {
            month = YearMonth.parse(state.getString("month", month.toString()));
            tab = state.getInt("tab");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (ledger == null) return;
        if (ledger.rollForward(LocalDate.now())) persist();
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("month", month.toString());
        state.putInt("tab", tab);
        super.onSaveInstanceState(state);
    }

    private void persist() {
        try {
            getPreferences(MODE_PRIVATE).edit().putString("ledger", ledger.encode()).apply();
        } catch (JSONException error) {
            Toast.makeText(this, "No se pudieron guardar los cambios.", Toast.LENGTH_LONG).show();
        }
    }

    private void refresh() {
        persist();
        render();
    }

    private void render() {
        LinearLayout root = vertical();
        root.setBackgroundColor(PAGE);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(light, light);
            }
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else {
            getWindow().setStatusBarColor(PAGE);
            getWindow().setNavigationBarColor(PAGE);
            View decor = getWindow().getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        setContentView(root);

        LinearLayout header = horizontal();
        header.setPadding(dp(20), dp(12), dp(20), dp(12));
        ImageView brand = new ImageView(this);
        brand.setImageResource(R.drawable.ic_mesario_tile);
        brand.setScaleType(ImageView.ScaleType.FIT_XY);
        brand.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        header.addView(brand, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView name = label("Mesario", 25, INK, true);
        name.setPadding(dp(12), 0, 0, 0);
        header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = vertical();
        body.setPadding(dp(20), dp(4), dp(20), dp(18));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        switch (tab) {
            case 0 -> overview();
            case 1 -> categories();
            case 2 -> recurring();
            default -> throw new IllegalStateException();
        }

        LinearLayout nav = horizontal();
        nav.setBackgroundColor(Color.WHITE);
        nav.setPadding(dp(10), dp(8), dp(10), dp(8));
        String[] tabs = {"Resumen", "Categorías", "Recurrentes"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            TextView item = action(tabs[i], i == tab ? FOREST : Color.WHITE,
                i == tab ? Color.WHITE : MUTED, () -> { tab = index; render(); });
            item.setSelected(i == tab);
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(48), 1));
        }
        root.addView(nav);
    }

    private void overview() {
        LinearLayout picker = horizontal();
        TextView previous = action("‹", TINT, INK, () -> { month = month.minusMonths(1); render(); });
        previous.setContentDescription("Mes anterior");
        picker.addView(previous, new LinearLayout.LayoutParams(dp(48), dp(48)));
        String period = month.format(MONTH);
        TextView title = label(period.substring(0, 1).toUpperCase(Ledger.LOCALE) + period.substring(1),
            16, INK, true);
        title.setGravity(Gravity.CENTER);
        picker.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView next = action("›", TINT, INK, () -> { month = month.plusMonths(1); render(); });
        next.setContentDescription("Mes siguiente");
        picker.addView(next, new LinearLayout.LayoutParams(dp(48), dp(48)));
        add(picker, 0);

        List<Ledger.Entry> entries = ledger.entries.stream()
            .filter(entry -> YearMonth.from(entry.date()).equals(month))
            .sorted(Comparator.comparing(Ledger.Entry::date).reversed())
            .collect(java.util.stream.Collectors.toList());
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Ledger.Entry entry : entries) {
            if (ledger.category(entry.category()).income()) income = income.add(BigDecimal.valueOf(entry.cents()));
            else expense = expense.add(BigDecimal.valueOf(entry.cents()));
        }
        LinearLayout balance = card(FOREST);
        balance.addView(label("Balance del mes · COP", 14, LIME, true));
        TextView total = label(Ledger.money(income.subtract(expense)), 34, Color.WHITE, true);
        total.setPadding(0, dp(5), 0, dp(16));
        balance.addView(total);
        LinearLayout totals = horizontal();
        metric(totals, "Ingresos", income);
        metric(totals, "Gastos", expense);
        balance.addView(totals);
        add(balance, 14);
        add(action("+  Nuevo movimiento", LIME, INK, () -> entryDialog(null)), 14);
        add(label("Movimientos", 22, INK, true), 24);
        if (entries.isEmpty()) add(label("Aún no hay movimientos en este mes.", 15, MUTED, false), 12);
        for (Ledger.Entry entry : entries) {
            Ledger.Category category = ledger.category(entry.category());
            String heading = entry.note().isEmpty() ? category.name() : entry.note();
            row(category.icon(), heading, category.name() + " · " + entry.date().format(DATE),
                (category.income() ? "+ " : "− ") + Ledger.money(entry.cents()),
                category.income() ? FOREST : EXPENSE, () -> entryDialog(entry));
        }
    }

    private void metric(LinearLayout row, String name, BigDecimal amount) {
        LinearLayout stat = vertical();
        stat.setPadding(0, 0, dp(7), 0);
        stat.addView(label(name, 13, LIME, false));
        stat.addView(label(Ledger.money(amount), 18, Color.WHITE, true));
        row.addView(stat, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void categories() {
        add(label("Categorías", 28, INK, true), 0);
        add(action("+  Nueva categoría", LIME, INK, () -> categoryDialog(null, false)), 14);
        for (boolean income : new boolean[]{false, true}) {
            add(label(income ? "Ingresos" : "Gastos", 19, INK, true), 20);
            for (Ledger.Category category : ledger.categories) {
                if (category.income() == income) {
                    row(category.icon(), category.name(), "", "›", MUTED,
                        () -> categoryDialog(category, income));
                }
            }
        }
    }

    private void recurring() {
        add(label("Recurrentes", 28, INK, true), 0);
        add(label("Los movimientos pendientes se registran al abrir Mesario.", 15, MUTED, false), 8);
        add(action("+  Nueva recurrencia", LIME, INK, () -> movementDialog(null, null, true)), 14);
        if (ledger.rules.isEmpty()) add(label("Aún no tienes movimientos recurrentes.", 15, MUTED, false), 16);
        for (Ledger.Rule rule : ledger.rules) {
            Ledger.Category category = ledger.category(rule.category());
            row(category.icon(), rule.note().isEmpty() ? category.name() : rule.note(),
                Ledger.PERIODS[rule.period()] + " · Próximo: " + rule.due().format(DATE),
                (category.income() ? "+ " : "− ") + Ledger.money(rule.cents()),
                category.income() ? FOREST : EXPENSE,
                () -> movementDialog(null, rule, true));
        }
    }

    private void row(String icon, String name, String detail, String trailing, int color, Runnable click) {
        LinearLayout row = horizontal();
        row.setPadding(dp(12), dp(11), dp(12), dp(11));
        row.setBackground(shape(Color.WHITE, 16));
        TextView badge = label(icon, 20, INK, false);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(shape(TINT, 12));
        row.addView(badge, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout text = vertical();
        text.setPadding(dp(10), 0, dp(8), 0);
        text.addView(label(name, 15, INK, true));
        if (!detail.isEmpty()) text.addView(label(detail, 12, MUTED, false));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(label(trailing, 14, color, true));
        row.setOnClickListener(view -> click.run());
        row.setFocusable(true);
        add(row, 8);
    }

    private void entryDialog(Ledger.Entry entry) {
        movementDialog(entry, null, false);
    }

    private void movementDialog(Ledger.Entry entry, Ledger.Rule rule, boolean recurring) {
        Ledger.Category initial = entry != null ? ledger.category(entry.category())
            : rule != null ? ledger.category(rule.category()) : null;
        LinearLayout fields = form();
        Spinner type = spinner("Gasto", "Ingreso");
        type.setSelection(initial != null && initial.income() ? 1 : 0);
        field(fields, "Tipo", type);
        Spinner categoryPicker = new Spinner(this);
        field(fields, "Categoría", categoryPicker);
        CategorySelection selected = new CategorySelection();
        Consumer<Boolean> updateCategories = income -> {
            selected.categories = ledger.categories.stream().filter(item -> item.income() == income)
                .collect(java.util.stream.Collectors.toList());
            String[] names = selected.categories.stream().map(item -> item.icon() + "  " + item.name())
                .toArray(String[]::new);
            populate(categoryPicker, names);
            if (initial != null && selected.categories.contains(initial)) {
                categoryPicker.setSelection(selected.categories.indexOf(initial));
            }
        };
        updateCategories.accept(type.getSelectedItemPosition() == 1);
        selected.income = type.getSelectedItemPosition() == 1;
        type.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int index, long id) {
                boolean income = index == 1;
                if (selected.income != income) {
                    selected.income = income;
                    updateCategories.accept(income);
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        int amountInputType = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        EditText amount = input(amountInputType);
        amount.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        // Keep the keyboard numeric after the key listener sets its own input type.
        amount.setRawInputType(amountInputType);
        amount.setHint("0,00");
        if (entry != null || rule != null) {
            amount.setText(Ledger.formatAmount(BigDecimal.valueOf(entry == null ? rule.cents() : entry.cents())));
        }
        formatAmountAsTyped(amount);
        field(fields, "Monto (COP)", amount);
        EditText note = input(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        note.setHint("Descripción opcional");
        if (initial != null) note.setText(entry != null ? entry.note() : rule.note());
        field(fields, "Nota", note);

        LocalDate[] date = {entry != null ? entry.date() : rule != null ? rule.due()
            : recurring || month.equals(YearMonth.now()) ? LocalDate.now() : month.atDay(1)};
        TextView dateButton = action(date[0].format(DATE), TINT, INK, () -> {});
        dateButton.setOnClickListener(view -> new DatePickerDialog(this, (picker, year, m, day) -> {
            date[0] = LocalDate.of(year, m + 1, day);
            dateButton.setText(date[0].format(DATE));
        }, date[0].getYear(), date[0].getMonthValue() - 1, date[0].getDayOfMonth()).show());
        field(fields, rule != null ? "Próximo movimiento" : "Fecha", dateButton);
        Spinner repeat = spinner(Ledger.PERIODS);
        if (recurring) {
            populate(repeat, Ledger.PERIODS[1], Ledger.PERIODS[2], Ledger.PERIODS[3]);
            repeat.setSelection(rule == null ? 1 : rule.period() - 1);
        }
        if (entry == null) field(fields, "Repetición", repeat);

        AlertDialog.Builder builder = dialog(rule != null ? "Editar recurrencia" : entry != null
            ? "Editar movimiento" : recurring ? "Nueva recurrencia" : "Nuevo movimiento", fields);
        if (entry != null || rule != null) {
            builder.setNeutralButton(rule != null ? "Detener" : "Eliminar", (dialog, which) ->
                confirm(rule != null ? "¿Detener esta recurrencia?" : "¿Eliminar este movimiento?",
                    rule != null ? "Los movimientos ya registrados se conservan." : null, () -> {
                        if (rule != null) ledger.rules.remove(rule);
                        else ledger.entries.remove(entry);
                        refresh();
                    }));
        }
        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            long cents;
            try {
                cents = Ledger.cents(amount.getText().toString());
            } catch (NumberFormatException invalid) {
                amount.setError("Ingresa un monto positivo con hasta dos decimales.");
                return;
            }
            int index = categoryPicker.getSelectedItemPosition();
            if (index < 0 || index >= selected.categories.size()) {
                Toast.makeText(this, "Crea una categoría para este tipo de movimiento.", Toast.LENGTH_LONG).show();
                return;
            }
            String category = selected.categories.get(index).id();
            String description = note.getText().toString().trim();
            int frequency = recurring ? repeat.getSelectedItemPosition() + 1 : repeat.getSelectedItemPosition();
            if (entry != null || frequency == 0) {
                Ledger.Entry updated = new Ledger.Entry(entry == null ? Ledger.id() : entry.id(),
                    category, description, cents, date[0]);
                if (entry == null) ledger.entries.add(updated);
                else ledger.entries.set(ledger.entries.indexOf(entry), updated);
                month = YearMonth.from(date[0]);
            } else {
                boolean sameSchedule = rule != null && rule.period() == frequency && rule.due().equals(date[0]);
                Ledger.Rule updated = new Ledger.Rule(sameSchedule ? rule.id() : Ledger.id(),
                    category, description, cents, sameSchedule ? rule.first() : date[0],
                    frequency, sameSchedule ? rule.next() : 0);
                if (rule == null) ledger.rules.add(updated);
                else ledger.rules.set(ledger.rules.indexOf(rule), updated);
                ledger.rollForward(LocalDate.now());
            }
            refresh();
            dialog.dismiss();
        });
    }

    private void formatAmountAsTyped(EditText amount) {
        amount.addTextChangedListener(new TextWatcher() {
            private boolean formatting;
            private boolean forwardDelete;
            private int start;
            private int inserted;

            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                if (formatting) return;
                boolean deletedGroup = count == 1 && after == 0 && text.charAt(start) == '.';
                forwardDelete = deletedGroup && amount.getSelectionStart() == start;
            }

            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                if (formatting) return;
                this.start = start;
                inserted = count;
            }

            @Override public void afterTextChanged(Editable text) {
                if (formatting) return;
                String raw = text.toString();
                int cursor = start + inserted;
                if (inserted == 1 && raw.charAt(start) == '.') {
                    // Some numeric keyboards send a period for the decimal key.
                    raw = raw.substring(0, start) + "," + raw.substring(start + 1);
                } else if (inserted > 1 && inserted == raw.length() && raw.indexOf('.') >= 0) {
                    if (raw.matches("[0-9]+\\.[0-9]{1,2}")) {
                        raw = raw.replace('.', ',');
                    } else if (!raw.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]*)?")) {
                        return;
                    }
                }
                String ungrouped = raw.replace(".", "");
                if (!ungrouped.matches("[0-9]*(,[0-9]*)?")) return;
                String grouped = Ledger.groupAmount(ungrouped);
                if (grouped.contentEquals(text)) return;

                int remaining = raw.substring(0, cursor).replace(".", "").length();
                int position = 0;
                while (position < grouped.length() && remaining > 0) {
                    if (grouped.charAt(position++) != '.') remaining--;
                }
                if (forwardDelete && position < grouped.length() && grouped.charAt(position) == '.') {
                    position++;
                }

                formatting = true;
                text.replace(0, text.length(), grouped);
                amount.setSelection(position);
                formatting = false;
            }
        });
    }

    private static final class CategorySelection {
        List<Ledger.Category> categories;
        boolean income;
    }

    private void categoryDialog(Ledger.Category current, boolean income) {
        LinearLayout fields = form();
        EditText name = input(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (current != null) name.setText(current.name());
        field(fields, "Nombre", name);
        Spinner icon = spinner(Ledger.ICONS);
        if (current != null) icon.setSelection(java.util.Arrays.asList(Ledger.ICONS).indexOf(current.icon()));
        field(fields, "Icono", icon);
        Spinner type = spinner("Gastos", "Ingresos");
        type.setSelection(income ? 1 : 0);
        if (current == null) field(fields, "Tipo", type);
        AlertDialog.Builder builder = dialog(current == null ? "Nueva categoría" : "Editar categoría", fields);
        if (current != null) {
            builder.setNeutralButton("Eliminar", (dialog, which) -> {
                boolean inUse = ledger.entries.stream().anyMatch(item -> item.category().equals(current.id()))
                    || ledger.rules.stream().anyMatch(item -> item.category().equals(current.id()));
                if (inUse) {
                    Toast.makeText(this, "Esta categoría tiene movimientos asociados.", Toast.LENGTH_LONG).show();
                } else {
                    confirm("¿Eliminar esta categoría?", null, () -> {
                        ledger.categories.remove(current);
                        refresh();
                    });
                }
            });
        }
        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String value = name.getText().toString().trim();
            boolean isIncome = current == null ? type.getSelectedItemPosition() == 1 : current.income();
            if (value.isEmpty()) {
                name.setError("Ingresa un nombre.");
                return;
            }
            if (ledger.categories.stream().anyMatch(item -> item != current && item.income() == isIncome
                && item.name().equalsIgnoreCase(value))) {
                name.setError("Ya existe una categoría con ese nombre.");
                return;
            }
            Ledger.Category updated = new Ledger.Category(current == null ? Ledger.id() : current.id(),
                value, (String) icon.getSelectedItem(), isIncome);
            if (current == null) ledger.categories.add(updated);
            else ledger.categories.set(ledger.categories.indexOf(current), updated);
            refresh();
            dialog.dismiss();
        });
    }

    private AlertDialog.Builder dialog(String title, LinearLayout fields) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(fields);
        return new AlertDialog.Builder(this).setTitle(title).setView(scroll)
            .setNegativeButton("Cancelar", null).setPositiveButton("Guardar", null);
    }

    private void confirm(String title, String message, Runnable action) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar", (dialog, which) -> action.run()).show();
    }

    private LinearLayout form() {
        LinearLayout fields = vertical();
        fields.setPadding(dp(24), dp(4), dp(24), dp(12));
        return fields;
    }

    private void field(LinearLayout fields, String name, View input) {
        TextView label = label(name, 13, MUTED, true);
        label.setPadding(0, dp(10), 0, dp(2));
        input.setId(View.generateViewId());
        label.setLabelFor(input.getId());
        fields.addView(label);
        fields.addView(input, new LinearLayout.LayoutParams(-1, -2));
    }

    private EditText input(int type) {
        EditText edit = new EditText(this);
        edit.setTextSize(17);
        edit.setSingleLine(true);
        edit.setInputType(type);
        return edit;
    }

    private Spinner spinner(String... options) {
        Spinner spinner = new Spinner(this);
        populate(spinner, options);
        return spinner;
    }

    private void populate(Spinner spinner, String... options) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setMinimumHeight(dp(46));
        spinner.setAdapter(adapter);
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout horizontal() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private LinearLayout card(int color) {
        LinearLayout card = vertical();
        card.setPadding(dp(18), dp(19), dp(18), dp(19));
        card.setBackground(shape(color, 22));
        return card;
    }

    private void add(View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        body.addView(view, params);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private TextView action(String name, int background, int foreground, Runnable click) {
        TextView button = label(name, 14, foreground, true);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(48));
        button.setBackground(shape(background, 15));
        button.setOnClickListener(view -> click.run());
        button.setFocusable(true);
        return button;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
