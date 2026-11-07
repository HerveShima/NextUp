package edu.augustana.nextup.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "courts")
public class Court {
    @Id
    private String id;
    private String name;
    private String sportType;
    private int capacity;

    // Optimistic lock used to serialize capacity-affecting check-in and queue transactions.
    @Version
    private Long version;
}
