package edu.augustana.nextup.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

import java.util.List;

/** Initializes optimistic-lock version fields on documents created before versioning was added. */
@Component
public class MongoVersionMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MongoVersionMigration.class);
    private static final List<String> VERSIONED_COLLECTIONS = List.of("users", "courts", "game_posts");

    private final MongoTemplate mongoTemplate;

    public MongoVersionMigration(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Backstop the @Indexed annotation: account creation relies on one unique record per email.
        mongoTemplate.indexOps("users").ensureIndex(new Index().on("email", Sort.Direction.ASC).unique());
        Query missingVersion = Query.query(Criteria.where("version").is(null));
        Update initializeVersion = new Update().set("version", 0L);

        for (String collection : VERSIONED_COLLECTIONS) {
            if (!mongoTemplate.collectionExists(collection)) continue;
            long updated = mongoTemplate.updateMulti(missingVersion, initializeVersion, collection)
                    .getModifiedCount();
            if (updated > 0) {
                log.info("Initialized version fields on {} existing {} documents", updated, collection);
            }
        }
    }
}
