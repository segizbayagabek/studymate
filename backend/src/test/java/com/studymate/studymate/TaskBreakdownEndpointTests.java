package com.studymate.studymate;

import com.jayway.jsonpath.JsonPath;
import com.studymate.studymate.entity.User;
import com.studymate.studymate.repository.UserRepository;
import com.studymate.studymate.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST /tasks/breakdown without an OpenAI key: the checks before the AI call still run,
// and the AI part answers 503 instead of failing. No request ever leaves for OpenAI here.
@SpringBootTest(properties = "studymate.ai.openai-api-key=")
class TaskBreakdownEndpointTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionService sessionService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void answers503WhenAiIsNotSetUp() throws Exception {
        User student = newUser();
        long courseId = newCourse(student);

        mvc.perform(post("/api/users/{id}/courses/{c}/tasks/breakdown", student.getId(), courseId)
                        .header("Authorization", bearer(student)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignment\":\"Write a 5 page essay on climate policy\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("AI features are not set up on the server yet."));
    }

    @Test
    void refusesBlankTextPastDeadlinesAndOtherStudentsCourses() throws Exception {
        User owner = newUser();
        User stranger = newUser();
        long courseId = newCourse(owner);

        mvc.perform(post("/api/users/{id}/courses/{c}/tasks/breakdown", owner.getId(), courseId)
                        .header("Authorization", bearer(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignment\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/users/{id}/courses/{c}/tasks/breakdown", owner.getId(), courseId)
                        .header("Authorization", bearer(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignment\":\"Essay\",\"deadline\":\"2000-01-01\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/users/{id}/courses/{c}/tasks/breakdown", stranger.getId(), courseId)
                        .header("Authorization", bearer(stranger)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignment\":\"Essay\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/users/{id}/courses/{c}/tasks/breakdown", owner.getId(), courseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignment\":\"Essay\"}"))
                .andExpect(status().isUnauthorized());
    }

    private long newCourse(User user) throws Exception {
        String course = mvc.perform(post("/api/users/{id}/courses", user.getId()).header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"SOE 205\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(course, "$.id")).longValue();
    }

    private User newUser() {
        String studentId = String.valueOf(100_000_000 + Math.floorMod(UUID.randomUUID().hashCode(), 900_000_000));
        return userRepository.save(new User("test-" + studentId, studentId + "@sdu.edu.kz"));
    }

    private String bearer(User user) {
        return "Bearer " + sessionService.start(user.getId());
    }
}
