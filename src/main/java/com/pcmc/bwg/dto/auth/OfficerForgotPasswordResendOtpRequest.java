package com.pcmc.bwg.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class OfficerForgotPasswordResendOtpRequest {

    @NotBlank(message = "mobileNo is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "mobileNo must be exactly 10 digits")
    private String mobileNo;

    public String getMobileNo() {
        return mobileNo;
    }

    public void setMobileNo(String mobileNo) {
        this.mobileNo = mobileNo;
    }
}
