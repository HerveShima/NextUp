package edu.augustana.nextup.dto;

import edu.augustana.nextup.model.GamePost;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class GamePostSummaryDto {
    private String id;
    private String creatorId;
    private String courtId;
    private String sport;
    private String playFormat;
    private String courtArea;
    private Instant startTime;
    private Instant endTime;
    private Integer durationMinutes;
    private String status;
    private int playersNeeded;
    private int participantCount;
    private String comfortLevel;
    private boolean beginnerFriendly;
    private String note;

    public static GamePostSummaryDto from(GamePost post) {
        return new GamePostSummaryDto(post.getId(), post.getCreatorId(), post.getCourtId(), post.getSport(),
                post.getPlayFormat(), post.getCourtArea(),
                post.getStartTime(), post.getEndTime(), post.getDurationMinutes(), post.getStatus(),
                post.getPlayersNeeded(), post.getParticipantIds().size(),
                post.getComfortLevel(), post.isBeginnerFriendly(), post.getNote());
    }
}
