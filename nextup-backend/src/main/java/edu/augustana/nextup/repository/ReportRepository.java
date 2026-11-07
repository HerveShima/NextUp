package edu.augustana.nextup.repository;

import edu.augustana.nextup.model.Report;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReportRepository extends MongoRepository<Report, String> {
}
