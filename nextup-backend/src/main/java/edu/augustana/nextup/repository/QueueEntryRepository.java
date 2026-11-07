package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.QueueEntry;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface QueueEntryRepository extends MongoRepository<QueueEntry, String> {
    List<QueueEntry> findByCourtIdOrderByJoinedAtAsc(String courtId);
    List<QueueEntry> findByUserIdOrderByJoinedAtDesc(String userId);
}
