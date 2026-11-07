package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "queue_entries")
public class QueueEntry {
    @Id
    private String id;
    private String userId;
    private String courtId;
    private int position;
    private Instant joinedAt;

    // Fixes the "queued hours early" bug from the PRD — no confirm notification fires before this
    private Instant earliestAvailableAt;

    private Instant confirmDeadline;   // ~10 min to tap "I'm coming"
    private Instant arrivalDeadline;   // ~15 min to physically check in
    private boolean extensionUsed;     // one-time +5 min only
    private String status;             // "waiting" | "confirmed" | "checked_in" | "expired"
}
