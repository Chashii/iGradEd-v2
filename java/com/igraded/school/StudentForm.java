package com.igraded.school;

public class StudentForm {

    private String firstName;
    private String middleName;
    private String lastName;
    private String sex;
    private String lrn;
    private String studentNo;
    private String status = "ACTIVE";

    public static StudentForm of(Student s) {
        StudentForm f = new StudentForm();
        f.firstName = s.getFirstName();
        f.middleName = s.getMiddleName();
        f.lastName = s.getLastName();
        f.sex = s.getSex() == null ? "" : s.getSex().name();
        f.lrn = s.getLrn();
        f.studentNo = s.getStudentNo();
        f.status = s.getStatus().name();
        return f;
    }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }
    public String getLrn() { return lrn; }
    public void setLrn(String lrn) { this.lrn = lrn; }
    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
