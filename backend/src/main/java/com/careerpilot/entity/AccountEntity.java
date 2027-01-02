package com.careerpilot.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "careerpilot_accounts")
public class AccountEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(unique = true, length = 254)
    private String email;

    @Column(name="full_name",length=100)
    private String fullName;
    public void setFullName(String name) { fullName=name; }
    public String getFullName() { return fullName; }

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public void setEmail(String email) { this.email = email; }
    public String getEmail() { return email; }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
