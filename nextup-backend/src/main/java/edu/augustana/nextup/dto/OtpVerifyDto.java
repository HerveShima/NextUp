package edu.augustana.nextup.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpVerifyDto {
    @NotBlank
    private String email;

    @NotBlank
    private String otp;
}
