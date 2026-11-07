package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** One-directional, no reverse link — positive-only, matches the no-public-negative-ratings rule. */
@Data
@Document(collection = "vouches")
public class Vouch {
    @Id
    private String id;
    private String fromUserId;
    private String toUserId;
    private Instant createdAt;
}
