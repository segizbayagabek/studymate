package com.studymate.studymate.dto.task;

import java.time.LocalDate;

// One step the AI suggests. Nothing is saved until the student picks the steps they want.
// estimatedMinutes and suggestedDate may be null.
public record TaskSuggestion(
        String title,
        String description,
        Integer estimatedMinutes,
        LocalDate suggestedDate
) {
}
