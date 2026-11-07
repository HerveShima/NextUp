package edu.augustana.nextup.dto;

import lombok.Data;

import java.time.Instant;

@Data
public class JoinQueueDto {
    private Instant earliestAvailableAt;
}
