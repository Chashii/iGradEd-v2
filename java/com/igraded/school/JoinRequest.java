package com.igraded.school;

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
@Table(name = "join_requests")
public class JoinRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long sectionId;

    @Column(nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JoinStatus status = JoinStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column
    private Long decidedBy;

    @Column
    private LocalDateTime decidedAt;

    protected JoinRequest() {
    }

    public JoinRequest(Long sectionId, Long studentId, LocalDateTime createdAt) {
        this.sectionId = sectionId;
        this.studentId = studentId;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getSectionId() { return sectionId; }
    public Long getStudentId() { return studentId; }
    public JoinStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void reopen(LocalDateTime now) {
        this.status = JoinStatus.PENDING;
        this.createdAt = now;
        this.decidedBy = null;
        this.decidedAt = null;
    }

    public void decide(JoinStatus status, Long by, LocalDateTime now) {
        this.status = status;
        this.decidedBy = by;
        this.decidedAt = now;
    }
}
