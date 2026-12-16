package com.pcmc.bwg.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated counterpart to UserUpdateRequest for officer creation - the
 * controller previously bound these as raw @RequestParam strings with no
 * constraints at all (unlike update), so e.g. an empty password or a
 * malformed mobile number would be accepted and stored.
 */
public class UserCreateRequest {

    @NotNull(message = "agencyId is required")
    private Long agencyId;

    @NotBlank(message = "fullName is required")
    @Size(max = 150)
    private String fullName;

    @NotBlank(message = "mobileNo is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "mobileNo must be exactly 10 digits")
    private String mobileNo;

    @NotBlank(message = "email is required")
    @Email(message = "email must be valid")
    private String email;

    @NotBlank(message = "aadhaarNo is required")
    @Pattern(regexp = "^[0-9]{12}$", message = "aadhaarNo must be exactly 12 digits")
    private String aadhaarNo;

    @NotBlank(message = "address is required")
    @Size(max = 500)
    private String address;

    @NotBlank(message = "pinCode is required")
    @Pattern(regexp = "^[0-9]{6}$", message = "pinCode must be exactly 6 digits")
    private String pinCode;

    @NotBlank(message = "password is required")
    @Size(min = 8, message = "password must be at least 8 characters")
    private String password;

    public Long getAgencyId() {
        return agencyId;
    }

    public void setAgencyId(Long agencyId) {
        this.agencyId = agencyId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getMobileNo() {
        return mobileNo;
    }

    public void setMobileNo(String mobileNo) {
        this.mobileNo = mobileNo;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAadhaarNo() {
        return aadhaarNo;
    }

    public void setAadhaarNo(String aadhaarNo) {
        this.aadhaarNo = aadhaarNo;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPinCode() {
        return pinCode;
    }

    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
