package com.igraded.school;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sections")
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 20)
    private String gradeLevel;

    @Column(nullable = false, length = 9)
    private String schoolYear;

    @Column
    private Long adviserId;

    @Column
    private String joinCode;

    @Column
    private LocalDateTime joinExpiresAt;

    @Column(nullable = false)
    private LocalDate createdOn = LocalDate.now();

    protected Section() {
    }

    public Section(String name, String gradeLevel, String schoolYear, Long adviserId) {
        this.name = name;
        this.gradeLevel = gradeLevel;
        this.schoolYear = schoolYear;
        this.adviserId = adviserId;
    }

    public String getDisplayName() { return gradeLevel + " - " + name; }

    public boolean isJoinOpen(LocalDateTime now) {
        return joinCode != null && (joinExpiresAt == null || joinExpiresAt.isAfter(now));
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getGradeLevel() { return gradeLevel; }
    public String getSchoolYear() { return schoolYear; }
    public Long getAdviserId() { return adviserId; }
    public String getJoinCode() { return joinCode; }
    public LocalDateTime getJoinExpiresAt() { return joinExpiresAt; }

    public void setAdviserId(Long adviserId) { this.adviserId = adviserId; }
    public void setJoinCode(String joinCode) { this.joinCode = joinCode; }
    public void setJoinExpiresAt(LocalDateTime joinExpiresAt) { this.joinExpiresAt = joinExpiresAt; }
}
