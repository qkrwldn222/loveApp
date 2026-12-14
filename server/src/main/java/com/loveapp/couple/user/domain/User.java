package com.loveapp.couple.user.domain;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String status = "ACTIVE";

    private String email;

    @Column(name = "auth_provider", nullable = false)
    private String authProvider;

    @Column(name = "provider_subject")
    private String providerSubject;

    @Column(name = "created_at", nullable = false, updatable = false, insertable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false)
    private OffsetDateTime updatedAt;

    protected User() {}

    public static User socialUser(String authProvider, String providerSubject, String email) {
        User u = new User();
        u.authProvider = authProvider;
        u.providerSubject = providerSubject;
        u.email = email;
        return u;
    }

    public Long getId() { return id; }
    public String getStatus() { return status; }
    public String getAuthProvider() { return authProvider; }

    public void markDeleted() { this.status = "DELETED"; }
}
