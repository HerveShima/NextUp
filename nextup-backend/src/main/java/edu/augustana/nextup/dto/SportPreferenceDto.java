package edu.augustana.nextup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SportPreferenceDto {
    @NotBlank @Size(max = 30)
    private String sport;

    @NotBlank @Size(max = 30)
    private String comfortLevel;

    private boolean openToLearning;
}
