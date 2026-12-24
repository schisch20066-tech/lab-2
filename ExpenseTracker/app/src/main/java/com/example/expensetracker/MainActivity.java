package com.example.expensetracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;

public class MainActivity extends Activity {
    private final ArrayList<Transaction> transactions = new ArrayList<>();
    private long nextId = 1, totalIncome, totalExpense;
    private EditText titleInput, amountInput;
    private Spinner typeSpinner;
    private TextView balanceText, incomeText, expenseText;
    private LinearLayout transactionsContainer;
    AlertDialog confirmation;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        titleInput = findViewById(R.id.titleInput);
        amountInput = findViewById(R.id.amountInput);
        // Keep the numeric keyboard but validate the entire pasted string ourselves.
        amountInput.setKeyListener(android.text.method.TextKeyListener.getInstance());
        amountInput.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        typeSpinner = findViewById(R.id.typeSpinner);
        balanceText = findViewById(R.id.balanceText);
        incomeText = findViewById(R.id.incomeText);
        expenseText = findViewById(R.id.expenseText);
        transactionsContainer = findViewById(R.id.transactionsContainer);
        findViewById(R.id.addButton).setOnClickListener(v -> addOperation());
        restore();
        refresh();
    }

    private long parseAmountToKopecks(String value) {
        String normalized = value.trim().replace(',', '.');
        if (!normalized.matches("[0-9]+([.][0-9]{1,2})?")) throw new NumberFormatException();
        return new BigDecimal(normalized).movePointRight(2).longValueExact();
    }

    private void addOperation() {
        String title = titleInput.getText().toString().trim();
        String value = amountInput.getText().toString().trim();
        if (title.isEmpty()) {
            titleInput.setError("Введите название операции");
            titleInput.requestFocus();
            return;
        }
        if (value.isEmpty()) {
            amountInput.setError("Введите сумму");
            amountInput.requestFocus();
            return;
        }
        boolean income = typeSpinner.getSelectedItemPosition() == 1;
        long amount;
        try {
            amount = parseAmountToKopecks(value);
            if (amount <= 0) throw new NumberFormatException();
            if (Long.MAX_VALUE - (income ? totalIncome : totalExpense) < amount)
                throw new ArithmeticException();
        } catch (NumberFormatException | ArithmeticException e) {
            String message = e instanceof ArithmeticException ? "Слишком большая сумма" :
                    "Введите сумму больше нуля с точностью до копейки";
            amountInput.setError(message);
            amountInput.requestFocus();
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return;
        }
        transactions.add(new Transaction(nextId++, title, amount, income));
        titleInput.setText("");
        amountInput.setText("");
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(amountInput.getWindowToken(), 0);
        save();
        refresh();
    }

    private void refresh() {
        updateSummary();
        updateTransactionList();
    }

    private String formatMoney(long kopecks) {
        NumberFormat f = NumberFormat.getNumberInstance(new Locale("ru", "RU"));
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(BigDecimal.valueOf(kopecks, 2)) + " ₽";
    }

    private void updateSummary() {
        totalIncome = totalExpense = 0;
        for (Transaction t : transactions) {
            if (t.isIncome()) totalIncome += t.getAmountKopecks();
            else totalExpense += t.getAmountKopecks();
        }
        incomeText.setText("Доходы: " + formatMoney(totalIncome));
        expenseText.setText("Расходы: " + formatMoney(totalExpense));
        balanceText.setText("Баланс: " + formatMoney(totalIncome - totalExpense));
    }

    private void updateTransactionList() {
        transactionsContainer.removeAllViews();
        for (Transaction t : transactions) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(8, 12, 8, 12);
            TextView info = new TextView(this);
            info.setText(t.getTitle() + "\n" + (t.isIncome() ? "Доход: " : "Расход: ")
                    + formatMoney(t.getAmountKopecks()));
            info.setTextColor(t.isIncome() ? 0xff188038 : 0xffd93025);
            row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
            Button remove = new Button(this);
            remove.setText("Удалить");
            remove.setOnClickListener(v -> askDelete(t));
            row.addView(remove, new LinearLayout.LayoutParams(-2, -2));
            transactionsContainer.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void askDelete(Transaction t) {
        confirmation = new AlertDialog.Builder(this)
                .setTitle("Удалить операцию?")
                .setMessage(t.getTitle() + " — " + formatMoney(t.getAmountKopecks()))
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> {
                    transactions.remove(t);
                    save();
                    refresh();
                }).show();
    }

    private void save() {
        JSONArray data = new JSONArray();
        for (Transaction t : transactions) {
            data.put(new JSONArray().put(t.getId()).put(t.getTitle())
                    .put(t.getAmountKopecks()).put(t.isIncome()));
        }
        getPreferences(MODE_PRIVATE).edit().putString("history", data.toString()).apply();
    }

    private void restore() {
        try {
            JSONArray data = new JSONArray(getPreferences(MODE_PRIVATE).getString("history", "[]"));
            for (int i = 0; i < data.length(); i++) {
                JSONArray item = data.getJSONArray(i);
                long id = item.getLong(0);
                transactions.add(new Transaction(id, item.getString(1), item.getLong(2), item.getBoolean(3)));
                nextId = Math.max(nextId, id + 1);
            }
        } catch (JSONException e) {
            transactions.clear();
            Toast.makeText(this, "Не удалось прочитать историю", Toast.LENGTH_LONG).show();
        }
    }
}
