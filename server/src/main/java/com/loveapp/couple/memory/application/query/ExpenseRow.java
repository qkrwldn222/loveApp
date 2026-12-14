package com.loveapp.couple.memory.application.query;

import java.time.LocalDate;

/** 가계부 읽기 모델 (MyBatis) — setter·비즈니스 로직 없음. */
public class ExpenseRow {
    private long expenseId;
    private String title;
    private long amount;
    private LocalDate spentOn;
    private long payerUserId;

    public long getExpenseId() { return expenseId; }
    public String getTitle() { return title; }
    public long getAmount() { return amount; }
    public LocalDate getSpentOn() { return spentOn; }
    public long getPayerUserId() { return payerUserId; }
}
