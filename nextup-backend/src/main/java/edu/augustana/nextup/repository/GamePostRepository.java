package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.GamePost;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;

public interface GamePostRepository extends MongoRepository<GamePost, String> {
    List<GamePost> findByStartTimeAfterOrderByStartTimeAsc(Instant now);
    @Query("{ '$or': [ { 'startTime': { '$gt': ?0 } }, { 'endTime': { '$gt': ?0 } } ] }")
    List<GamePost> findUpcomingOrLive(Instant now);
    List<GamePost> findByParticipantIdsContainingOrderByStartTimeAsc(String userId);
    List<GamePost> findByParticipantIdsContainingAndStatusOrderByCancelledAtDesc(String userId, String status);
}
