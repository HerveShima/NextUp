package edu.augustana.nextup.config;

import edu.augustana.nextup.model.Court;
import edu.augustana.nextup.repository.CourtRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** Idempotently installs the three known PepsiCo basketball courts and removes the named test court. */
@Component
public class PepsiCoCourtCatalog implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PepsiCoCourtCatalog.class);
    private static final String[] COURT_NAMES = {
            "PepsiCo Basketball Court 1",
            "PepsiCo Basketball Court 2",
            "PepsiCo Basketball Court 3"
    };

    private final CourtRepository courtRepository;
    private final MongoTemplate mongoTemplate;
    @Value("${nextup.catalog.clean-q-test-data:false}")
    private boolean cleanQTestData;

    public PepsiCoCourtCatalog(CourtRepository courtRepository, MongoTemplate mongoTemplate) {
        this.courtRepository = courtRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (cleanQTestData) {
            courtRepository.findAll().stream()
                    .filter(court -> isTestCourtName(court.getName()))
                    .forEach(court -> removeTestCourtAndItsData(court.getId()));
        }

        for (String name : COURT_NAMES) {
            if (courtRepository.existsByName(name)) continue;
            Court court = new Court();
            court.setName(name);
            court.setSportType("basketball");
            court.setCapacity(10);
            courtRepository.save(court);
            log.info("Added campus court listing: {}", name);
        }
    }

    private static boolean isTestCourtName(String name) {
        if (name == null) return false;
        String normalized = name.toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("q-test") && normalized.contains("court");
    }

    private void removeTestCourtAndItsData(String courtId) {
        if (courtId == null) return;
        Query byCourt = Query.query(Criteria.where("courtId").is(courtId));
        mongoTemplate.remove(byCourt, "checkins");
        mongoTemplate.remove(byCourt, "queue_entries");
        mongoTemplate.remove(byCourt, "game_posts");
        mongoTemplate.remove(byCourt, "schedule_blocks");
        mongoTemplate.remove(Query.query(Criteria.where("_id").is(courtId)), "courts");
        log.info("Removed the Q-Test court and its test records.");
    }
}
