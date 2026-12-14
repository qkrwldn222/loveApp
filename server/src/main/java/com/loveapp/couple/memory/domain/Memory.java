package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "memories")
public class Memory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "couple_id", nullable = false)
    private Long coupleId;

    @Column(name = "date_plan_id")
    private Long datePlanId;

    @Column(nullable = false)
    private String title;

    @Column(name = "occurred_on", nullable = false)
    private LocalDate occurredOn;

    private String caption;

    @Column(nullable = false)
    private String visibility = "COUPLE";

    @Column(nullable = false)
    private String status = "PUBLISHED";

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected Memory() {}

    public Memory(Long coupleId, String title, LocalDate occurredOn, String caption, Long createdBy) {
        this.coupleId = coupleId;
        this.title = title;
        this.occurredOn = occurredOn;
        this.caption = caption;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Long getCoupleId() { return coupleId; }
    public LocalDate getOccurredOn() { return occurredOn; }
    public boolean isPublished() { return "PUBLISHED".equals(status); }

    public void update(String title, LocalDate occurredOn, String caption) {
        if (title != null) this.title = title;
        if (occurredOn != null) this.occurredOn = occurredOn;
        if (caption != null) this.caption = caption;
    }

    public void delete() {
        this.status = "DELETED";
    }
}
