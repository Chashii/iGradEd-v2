package com.igraded.school;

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
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String firstName;

    @Column
    private String middleName;

    @Column(nullable = false, length = 60)
    private String lastName;

    @Column
    private String studentNo;

    @Column
    private String lrn;

    @Enumerated(EnumType.STRING)
    @Column
    private Sex sex;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StudentStatus status = StudentStatus.ACTIVE;

    @Column
    private Long sectionId;

    @Column
    private Long userId;

    @Column(nullable = false)
    private LocalDate createdOn = LocalDate.now();

    protected Student() {

    }

    public Student(String firstName, String middleName, String lastName, Sex sex) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.sex = sex;
    }

    public String getDisplayName() {
        String mid = (middleName == null || middleName.isBlank()) ? "" : " " + middleName.trim().charAt(0) + ".";
        return lastName + ", " + firstName + mid;
    }

    public String getFullName() {
        String mid = (middleName == null || middleName.isBlank()) ? "" : " " + middleName.trim();
        return firstName + mid + " " + lastName;
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getStudentNo() { return studentNo; }
    public String getLrn() { return lrn; }
    public Sex getSex() { return sex; }
    public StudentStatus getStatus() { return status; }
    public Long getSectionId() { return sectionId; }
    public Long getUserId() { return userId; }
    public LocalDate getCreatedOn() { return createdOn; }

    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public void setLrn(String lrn) { this.lrn = lrn; }
    public void setSex(Sex sex) { this.sex = sex; }
    public void setStatus(StudentStatus status) { this.status = status; }
    public void setSectionId(Long sectionId) { this.sectionId = sectionId; }
    public void setUserId(Long userId) { this.userId = userId; }
}
