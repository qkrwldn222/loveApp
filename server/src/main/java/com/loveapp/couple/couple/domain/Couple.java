package com.loveapp.couple.couple.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "couples")
public class Couple {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "started_on")
    private LocalDate startedOn;

    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    private String name;

    @Column(name = "cover_asset_id")
    private Long coverAssetId;

    @Version
    private Long version;

    protected Couple() {}

    public static Couple start(LocalDate startedOn) {
        Couple c = new Couple();
        c.startedOn = startedOn;
        return c;
    }

    public Long getId() { return id; }
    public String getStatus() { return status; }
    public LocalDate getStartedOn() { return startedOn; }

    /** 연결 후 두 사람이 시작일·커플명·커버 사진을 수정할 수 있다. */
    public void updateProfile(String name, LocalDate startedOn, Long coverAssetId) {
        if (name != null) this.name = name;
        if (startedOn != null) this.startedOn = startedOn;
        if (coverAssetId != null) this.coverAssetId = coverAssetId;
    }

    public void end(OffsetDateTime at) {
        this.status = "ENDED";
        this.endedAt = at;
    }
}
