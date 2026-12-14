package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

/** 데이트 지출 한 건 — 커플 공동 장부. */
@Entity
@Table(name = "date_expenses")
public class DateExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "memory_id")
    private Long memoryId;

    @Column(name = "spent_on", nullable = false)
    private LocalDate spentOn;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private Long amount;

    @Column(name = "payer_user_id", nullable = false)
    private Long payerUserId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected DateExpense() {}

    public DateExpense(Long coupleId, Long memoryId, LocalDate spentOn,
                       String title, Long amount, Long payerUserId, Long createdBy) {
        this.coupleId = coupleId;
        this.memoryId = memoryId;
        this.spentOn = spentOn;
        this.title = title;
        this.amount = amount;
        this.payerUserId = payerUserId;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public LocalDate getSpentOn() { return spentOn; }
    public String getTitle() { return title; }
    public Long getAmount() { return amount; }
    public Long getPayerUserId() { return payerUserId; }
}
