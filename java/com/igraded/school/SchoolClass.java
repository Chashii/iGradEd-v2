package com.igraded.school;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "classes")
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long teacherId;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 80)
    private String subject;

    @Column(nullable = false, length = 9)
    private String schoolYear;

    @Column
    private Long sectionId;

    @Column(nullable = false)
    private LocalDate createdOn = LocalDate.now();

    protected SchoolClass() {
    }

    public SchoolClass(Long teacherId, Section section, String subject) {
        this.teacherId = teacherId;
        this.name = section.getDisplayName();
        this.subject = subject;
        this.schoolYear = section.getSchoolYear();
        this.sectionId = section.getId();
    }

    public Long getId() { return id; }
    public Long getTeacherId() { return teacherId; }
    public String getName() { return name; }
    public String getSubject() { return subject; }
    public String getSchoolYear() { return schoolYear; }
    public Long getSectionId() { return sectionId; }
}
