package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "users")
public class User {
    @Id
    private String id;

    @Indexed(unique = true)
    private String email; // must be @augustana.edu, enforced at the auth layer

    private String displayName;
    private String year;

    private List<SportPreference> sports = new ArrayList<>();

    private Instant createdAt;

    @Version
    private Long version;
}
