package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "checkins")
public class CheckIn {
    @Id
    private String id;
    private String userId;
    private String courtId;
    private Instant checkedInAt;
    private Instant expiresAt; // "active" = expiresAt still in the future; occupancy is computed from this, never cached
}
