package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Never surfaced back to the reported user or publicly. */
@Data
@Document(collection = "reports")
public class Report {
    @Id
    private String id;
    private String reporterId;
    private String targetUserId;
    private String reason;
    private Instant createdAt;
}
