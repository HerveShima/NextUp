package edu.augustana.nextup.dto;

import edu.augustana.nextup.model.GamePost;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
public class GamePostDetailDto {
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
    private String comfortLevel;
    private boolean beginnerFriendly;
    private String note;
    private List<GameParticipantDto> participants;

    public static GamePostDetailDto from(GamePost post, List<GameParticipantDto> participants) {
        return new GamePostDetailDto(post.getId(), post.getCreatorId(), post.getCourtId(), post.getSport(),
                post.getPlayFormat(), post.getCourtArea(),
                post.getStartTime(), post.getEndTime(), post.getDurationMinutes(), post.getStatus(),
                post.getPlayersNeeded(), post.getComfortLevel(),
                post.isBeginnerFriendly(), post.getNote(), participants);
    }
}
