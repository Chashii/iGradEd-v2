package com.igraded.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SignupForm {

    @NotBlank(message = "Choose one")
    private String accountType = "STUDENT";

    @Size(max = 80, message = "Use 80 characters or fewer")
    private String fullName;
    
    @Size(max = 60, message = "Use 60 characters or fewer")
    private String firstName;

    @Size(max = 60, message = "Use 60 characters or fewer")
    private String middleName;

    @Size(max = 60, message = "Use 60 characters or fewer")
    private String lastName;

    private String sex;

    @Size(max = 20, message = "Use 20 characters or fewer")
    private String schoolId;

    @NotBlank(message = "Enter your email")
    @Email(message = "Enter a valid email address")
    @Size(max = 120, message = "Use 120 characters or fewer")
    private String email;

    @NotBlank(message = "Choose a password")
    @Size(min = 8, max = 72, message = "Use 8 to 72 characters")
    private String password;

    @NotBlank(message = "Type the password again")
    private String confirmPassword;

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }

    public String getSchoolId() { return schoolId; }
    public void setSchoolId(String schoolId) { this.schoolId = schoolId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
