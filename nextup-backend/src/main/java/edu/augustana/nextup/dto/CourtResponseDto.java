package edu.augustana.nextup.dto;

import edu.augustana.nextup.model.ScheduleBlock;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CourtResponseDto {
    private String id;
    private String name;
    private String sportType;
    private int capacity;
    private long currentOccupancy;
    private String scheduleStatus; // "open" | "booked" | "in_session"
    private ScheduleBlock relevantScheduleBlock; // null when fully open with nothing upcoming
    private boolean facilityOpen;
    private String facilityHoursToday;
    private String facilityWeeklyHours;
}
