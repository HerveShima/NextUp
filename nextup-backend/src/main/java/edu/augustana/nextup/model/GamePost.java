package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "game_posts")
public class GamePost {
    @Id
    private String id;
    private String creatorId;
    private String courtId;
    private String sport;
    /** full_court or half_court */
    private String playFormat = "full_court";
    /** full, half_a, or half_b; null legacy posts reserve the full court */
    private String courtArea = "full";
    private Instant startTime;
    private Instant endTime;
    private Integer durationMinutes;
    private int playersNeeded;
    private String comfortLevel;
    private boolean beginnerFriendly;
    private String note;

    // References by id only, never embedded copies — see PRD tradeoff 9a (avoids stale names/comfort levels)
    private List<String> participantIds = new ArrayList<>();

    private Instant createdAt;

    // "open" | "cancelled"; null on old documents is treated as open.
    private String status = "open";
    private Instant cancelledAt;

    @Version
    private Long version;
}
