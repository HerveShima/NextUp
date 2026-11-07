package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.Court;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CourtRepository extends MongoRepository<Court, String> {
    List<Court> findBySportType(String sportType);
    boolean existsByName(String name);
}
