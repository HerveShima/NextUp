package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.ScheduleBlock;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScheduleBlockRepository extends MongoRepository<ScheduleBlock, String> {
    List<ScheduleBlock> findByCourtIdOrderByStartTimeAsc(String courtId);

    // The single block relevant "right now" or "coming up next" for a court
    Optional<ScheduleBlock> findFirstByCourtIdAndEndTimeAfterOrderByStartTimeAsc(String courtId, Instant now);
}
