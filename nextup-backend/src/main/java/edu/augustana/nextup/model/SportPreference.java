package edu.augustana.nextup.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Embedded inside User — no independent existence, matches PRD tradeoff 9a. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SportPreference {
    private String sport;          // "basketball" | "volleyball" | "racquetball" | "badminton" | "pickleball"
    private String comfortLevel;   // "new_to_this" | "casual" | "competitive" — a vibe, not a skill ranking
    private boolean openToLearning;
}
