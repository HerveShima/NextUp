package edu.augustana.nextup.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class CreateGamePostDto {
    @NotBlank private String courtId;
    @NotBlank private String sport;
    private String playFormat = "full_court";
    @NotNull @Future private Instant startTime;
    @Min(15) @Max(240) private Integer durationMinutes = 90;
    @Min(1) @Max(10) private int playersNeeded;
    @NotBlank private String comfortLevel;
    private boolean beginnerFriendly;
    private String note;
}
