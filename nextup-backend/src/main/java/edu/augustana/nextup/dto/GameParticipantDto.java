package edu.augustana.nextup.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class GameParticipantDto {
    private String id;
    private String displayName;
    private String comfortLevel;
}
