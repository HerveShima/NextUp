package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.CheckIn;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface CheckInRepository extends MongoRepository<CheckIn, String> {
    // Occupancy is always this count, never a cached field — see PRD tradeoff 9b
    long countByCourtIdAndExpiresAtAfter(String courtId, Instant now);

    List<CheckIn> findByUserIdAndExpiresAtAfter(String userId, Instant now);
}
