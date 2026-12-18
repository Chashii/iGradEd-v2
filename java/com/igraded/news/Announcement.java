package com.igraded.news;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "announcements")
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AnnouncementKind kind;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 500)
    private String body;

    @Column(nullable = false)
    private LocalDate publishedOn;

    @Column
    private LocalDate expiresOn;

    @Column
    private LocalDate eventOn;

    @Column
    private Long departmentId;

    @Column
    private Long createdBy;

    @Column
    private LocalDateTime createdAt;

    protected Announcement() {

    }

    public Announcement(AnnouncementKind kind, String title, String body, LocalDate publishedOn,
                        LocalDate expiresOn, LocalDate eventOn, Long departmentId, Long createdBy,
                        LocalDateTime createdAt) {
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.publishedOn = publishedOn;
        this.expiresOn = expiresOn;
        this.eventOn = eventOn;
        this.departmentId = departmentId;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public void update(AnnouncementKind kind, String title, String body, LocalDate publishedOn,
                       LocalDate expiresOn, LocalDate eventOn, Long departmentId) {
        this.kind = kind;
        this.title = title;
        this.body = body;
        this.publishedOn = publishedOn;
        this.expiresOn = expiresOn;
        this.eventOn = eventOn;
        this.departmentId = departmentId;
    }

    public Long getId() { return id; }
    public AnnouncementKind getKind() { return kind; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public LocalDate getPublishedOn() { return publishedOn; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public LocalDate getEventOn() { return eventOn; }
    public Long getDepartmentId() { return departmentId; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
