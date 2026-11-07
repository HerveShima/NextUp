package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.Vouch;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VouchRepository extends MongoRepository<Vouch, String> {
}
