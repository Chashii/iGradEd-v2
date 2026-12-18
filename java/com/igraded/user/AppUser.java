package com.igraded.user;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class AppUser {

    public static final long DEFAULT_QUOTA_BYTES = 2L * 1024 * 1024 * 1024;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String fullName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false)
    private boolean approved = true;

    @Column(nullable = false)
    private LocalDate createdOn = LocalDate.now();

    @Column(nullable = false)
    private long storageQuotaBytes = DEFAULT_QUOTA_BYTES;

    @Column
    private Long departmentId;

    protected AppUser() {
    }

    public AppUser(String fullName, String email, String passwordHash, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public boolean isApproved() { return approved; }
    public LocalDate getCreatedOn() { return createdOn; }
    public long getStorageQuotaBytes() { return storageQuotaBytes; }

    public Long getDepartmentId() { return departmentId; }

    public void setRole(Role role) { this.role = role; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
}
