package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "places")
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String provider = "MANUAL";

    @Column(name = "provider_place_id")
    private String providerPlaceId;

    @Column(nullable = false)
    private String name;

    private Double lat;
    private Double lng;
    private String category;

    @Column(name = "date_category")
    private String dateCategory;

    protected Place() {}

    public static Place manual(String name) {
        Place p = new Place();
        p.name = name;
        return p;
    }

    /** 검색 provider에서 선택된 장소 — 좌표·분류를 함께 저장한다. */
    public static Place fromSearch(String provider, String providerPlaceId, String name,
                                   Double lat, Double lng, String category, String dateCategory) {
        Place p = new Place();
        p.provider = provider == null ? "MANUAL" : provider;
        p.providerPlaceId = providerPlaceId;
        p.name = name;
        p.lat = lat;
        p.lng = lng;
        p.category = category;
        p.dateCategory = dateCategory;
        return p;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDateCategory() { return dateCategory; }
}
