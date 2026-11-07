package edu.augustana.nextup.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateProfileDto {
    @NotBlank
    @Size(max = 32)
    @Pattern(regexp = "^[\\p{L}\\p{N} ._'-]+$", message = "Use letters, numbers, spaces, apostrophes, periods, or hyphens.")
    private String displayName;

    @Size(max = 30)
    private String year;

    @Valid
    @Size(max = 8)
    private List<SportPreferenceDto> sports;
}
