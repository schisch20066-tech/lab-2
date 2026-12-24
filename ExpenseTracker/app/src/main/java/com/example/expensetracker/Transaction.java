package com.example.expensetracker;
public class Transaction {

    private final long id;
    private final String title;
    private final long amountKopecks;
    private final boolean income;

    public Transaction(
            long id,
            String title,
            long amountKopecks,
            boolean income
    ) {
        this.id = id;
        this.title = title;
        this.amountKopecks = amountKopecks;
        this.income = income;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public long getAmountKopecks() {
        return amountKopecks;
    }

    public boolean isIncome() {
        return income;
    }
}
