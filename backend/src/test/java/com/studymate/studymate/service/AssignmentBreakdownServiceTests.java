package com.studymate.studymate.service;

import com.studymate.studymate.dto.task.TaskSuggestion;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// What the AI answers is checked before the student sees it
class AssignmentBreakdownServiceTests {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final LocalDate DEADLINE = LocalDate.of(2026, 12, 10);

    private List<TaskSuggestion> clean(String json) {
        return AssignmentBreakdownService.clean(JsonMapper.builder().build().readTree(json), TODAY, DEADLINE);
    }

    @Test
    void keepsValidSteps() {
        List<TaskSuggestion> steps = clean("""
                {"steps":[{"title":" Read chapter 3 ","description":"Take notes","estimatedMinutes":60,"suggestedDate":"2026-12-05"}]}
                """);

        assertThat(steps).containsExactly(
                new TaskSuggestion("Read chapter 3", "Take notes", 60, LocalDate.of(2026, 12, 5)));
    }

    @Test
    void dropsEmptyTitlesAndFixesOutOfRangeValues() {
        List<TaskSuggestion> steps = clean("""
                {"steps":[
                  {"title":"  ","description":"x","estimatedMinutes":10,"suggestedDate":"2026-12-05"},
                  {"title":"Too early","description":"","estimatedMinutes":1,"suggestedDate":"2026-11-01"},
                  {"title":"Too late","description":"d","estimatedMinutes":99999,"suggestedDate":"2027-01-01"},
                  {"title":"No date","description":"d","estimatedMinutes":null,"suggestedDate":"soon"}
                ]}
                """);

        assertThat(steps).containsExactly(
                new TaskSuggestion("Too early", null, 5, TODAY),
                new TaskSuggestion("Too late", "d", 24 * 60, DEADLINE),
                new TaskSuggestion("No date", "d", null, null));
    }

    @Test
    void keepsAtMostTwelveStepsAndFitsTheTaskColumns() {
        String longTitle = "a".repeat(300);
        StringBuilder json = new StringBuilder("{\"steps\":[");
        for (int i = 0; i < 20; i++) {
            json.append(i == 0 ? "" : ",")
                    .append("{\"title\":\"").append(longTitle)
                    .append("\",\"description\":\"d\",\"estimatedMinutes\":30,\"suggestedDate\":null}");
        }
        json.append("]}");

        List<TaskSuggestion> steps = clean(json.toString());

        assertThat(steps).hasSize(AssignmentBreakdownService.MAX_STEPS);
        assertThat(steps.getFirst().title()).hasSize(255);
    }
}
