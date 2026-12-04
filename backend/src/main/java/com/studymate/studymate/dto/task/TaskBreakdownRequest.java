package com.studymate.studymate.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// The assignment text a student pasted, and when it is due (optional)
public record TaskBreakdownRequest(
        @NotBlank @Size(max = 8000) String assignment,
        LocalDate deadline
) {
}
