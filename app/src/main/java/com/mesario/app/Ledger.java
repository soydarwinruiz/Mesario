package com.mesario.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

final class Ledger {
    static final Locale LOCALE = Locale.forLanguageTag("es-CO");
    static final String[] PERIODS = {"Sin repetición", "Semanal", "Mensual", "Anual"};
    static final String[] ICONS = {"🛒", "🏠", "🚌", "💊", "💼", "🎁", "☕", "📱",
        "🎮", "🎓", "✈️", "💡", "🐾", "💳", "🍽️", "💰", "🧾", "🛍️"};
    final ArrayList<Category> categories = new ArrayList<>();
    final ArrayList<Entry> entries = new ArrayList<>();
    final ArrayList<Rule> rules = new ArrayList<>();

    record Category(String id, String name, String icon, boolean income) {}
    record Entry(String id, String category, String note, long cents, LocalDate date) {}
    record Rule(String id, String category, String note, long cents, LocalDate first,
                int period, int next) {
        LocalDate due() {
            return switch (period) {
                case 1 -> first.plusWeeks(next);
                case 2 -> first.plusMonths(next);
                case 3 -> first.plusYears(next);
                default -> throw new IllegalStateException("Frecuencia inválida");
            };
        }
    }

    Ledger(String saved) throws JSONException {
        if (saved == null) {
            categories.add(new Category("food", "Mercado", "🛒", false));
            categories.add(new Category("home", "Vivienda", "🏠", false));
            categories.add(new Category("transit", "Transporte", "🚌", false));
            categories.add(new Category("health", "Salud", "💊", false));
            categories.add(new Category("salary", "Salario", "💼", true));
            categories.add(new Category("other-income", "Otros ingresos", "💰", true));
            return;
        }
        JSONObject state = new JSONObject(saved);
        JSONArray list = state.getJSONArray("categories");
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.getJSONObject(i);
            categories.add(new Category(item.getString("id"), item.getString("name"),
                item.getString("icon"), item.getBoolean("income")));
        }
        list = state.getJSONArray("entries");
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.getJSONObject(i);
            entries.add(new Entry(item.getString("id"), item.getString("category"),
                item.getString("note"), item.getLong("cents"), LocalDate.parse(item.getString("date"))));
        }
        list = state.getJSONArray("rules");
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.getJSONObject(i);
            rules.add(new Rule(item.getString("id"), item.getString("category"), item.getString("note"),
                item.getLong("cents"), LocalDate.parse(item.getString("first")),
                item.getInt("period"), item.getInt("next")));
        }
    }

    String encode() throws JSONException {
        JSONArray categoryData = new JSONArray();
        for (Category category : categories) {
            categoryData.put(new JSONObject().put("id", category.id()).put("name", category.name())
                .put("icon", category.icon()).put("income", category.income()));
        }
        JSONArray entryData = new JSONArray();
        for (Entry entry : entries) {
            entryData.put(base(entry.id(), entry.category(), entry.note(), entry.cents())
                .put("date", entry.date().toString()));
        }
        JSONArray ruleData = new JSONArray();
        for (Rule rule : rules) {
            ruleData.put(base(rule.id(), rule.category(), rule.note(), rule.cents())
                .put("first", rule.first().toString()).put("period", rule.period()).put("next", rule.next()));
        }
        return new JSONObject().put("categories", categoryData).put("entries", entryData)
            .put("rules", ruleData).toString();
    }

    private JSONObject base(String id, String category, String note, long cents) throws JSONException {
        return new JSONObject().put("id", id).put("category", category).put("note", note).put("cents", cents);
    }

    Category category(String id) {
        return categories.stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
    }

    boolean rollForward(LocalDate today) {
        boolean changed = false;
        for (int i = 0; i < rules.size(); i++) {
            Rule rule = rules.get(i);
            while (!rule.due().isAfter(today)) {
                entries.add(new Entry(rule.id() + "/" + rule.next(), rule.category(), rule.note(),
                    rule.cents(), rule.due()));
                rule = new Rule(rule.id(), rule.category(), rule.note(), rule.cents(), rule.first(),
                    rule.period(), rule.next() + 1);
                changed = true;
            }
            rules.set(i, rule);
        }
        return changed;
    }

    static String id() {
        return UUID.randomUUID().toString();
    }

    static long cents(String input) {
        String value = input.trim();
        if (value.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            value = value.replace(".", "");
        }
        value = value.replace(',', '.');
        if (!value.matches("[0-9]{1,12}(\\.[0-9]{1,2})?")) {
            throw new NumberFormatException();
        }
        long cents = new BigDecimal(value).movePointRight(2).longValueExact();
        if (cents <= 0) throw new NumberFormatException();
        return cents;
    }

    static String groupAmount(String text) {
        int decimal = text.indexOf(',');
        String whole = decimal < 0 ? text : text.substring(0, decimal);
        String fraction = decimal < 0 ? "" : text.substring(decimal);
        StringBuilder grouped = new StringBuilder();
        for (int i = 0; i < whole.length(); i++) {
            if (i > 0 && (whole.length() - i) % 3 == 0) grouped.append('.');
            grouped.append(whole.charAt(i));
        }
        return grouped.append(fraction).toString();
    }

    static String formatAmount(BigDecimal cents) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(LOCALE);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.##", symbols);
        return format.format(cents.movePointLeft(2));
    }

    static String money(BigDecimal cents) {
        return "$ " + formatAmount(cents);
    }

    static String money(long cents) {
        return money(BigDecimal.valueOf(cents));
    }
}
