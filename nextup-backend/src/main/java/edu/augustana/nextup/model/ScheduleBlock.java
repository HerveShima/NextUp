package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "schedule_blocks")
public class ScheduleBlock {
    @Id
    private String id;
    private String courtId;
    private Instant startTime;
    private Instant endTime;
    private String eventName; // e.g. "IM volleyball"
    /** null means the reservation occupies the full court (including legacy schedule blocks). */
    private String courtArea;
}
