package com.igraded.attendance;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "attendance_sessions")
public class AttendanceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long classId;

    @Column(nullable = false)
    private LocalDate heldOn;

    @Column(nullable = false)
    private LocalDateTime openedAt;

    @Column(nullable = false)
    private int lateAfterMinutes;

    @Column
    private LocalDateTime closedAt;

    @Column(nullable = false, length = 64)
    private String secret;

    @Column
    private Long openedBy;

    protected AttendanceSession() {
    }

    public AttendanceSession(Long classId, LocalDateTime now, int lateAfterMinutes, String secret, Long openedBy) {
        this.classId = classId;
        this.heldOn = now.toLocalDate();
        this.openedAt = now;
        this.lateAfterMinutes = lateAfterMinutes;
        this.secret = secret;
        this.openedBy = openedBy;
    }

    public boolean isOpen() { return closedAt == null; }

    public Long getId() { return id; }
    public Long getClassId() { return classId; }
    public LocalDate getHeldOn() { return heldOn; }
    public LocalDateTime getOpenedAt() { return openedAt; }
    public int getLateAfterMinutes() { return lateAfterMinutes; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public String getSecret() { return secret; }

    public void close(LocalDateTime now) { this.closedAt = now; }
}
