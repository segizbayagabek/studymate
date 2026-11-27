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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A student's own courses and the tasks inside them, through the real endpoints
@SpringBootTest
class CourseTaskFlowTests {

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
    void studentManagesOwnCoursesAndTasks() throws Exception {
        User student = newUser();
        String auth = bearer(student);

        String course = mvc.perform(post("/api/users/{id}/courses", student.getId()).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"MATH 161\",\"description\":\"Calculus\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("MATH 161"))
                .andReturn().getResponse().getContentAsString();
        long courseId = ((Number) JsonPath.read(course, "$.id")).longValue();

        mvc.perform(put("/api/users/{id}/courses/{c}", student.getId(), courseId).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"MATH 162\",\"description\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("MATH 162"));

        String task = mvc.perform(post("/api/users/{id}/courses/{c}/tasks", student.getId(), courseId)
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Homework 1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.courseId").value(courseId))
                .andReturn().getResponse().getContentAsString();
        long taskId = ((Number) JsonPath.read(task, "$.id")).longValue();

        mvc.perform(put("/api/users/{id}/courses/{c}/tasks/{t}", student.getId(), courseId, taskId)
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Homework 1\",\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        mvc.perform(get("/api/users/{id}/courses", student.getId()).header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Deleting the course also deletes its tasks
        mvc.perform(delete("/api/users/{id}/courses/{c}", student.getId(), courseId).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/users/{id}/courses/{c}/tasks", student.getId(), courseId).header("Authorization", auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void coursesArePrivateToTheirOwner() throws Exception {
        User owner = newUser();
        User stranger = newUser();

        String course = mvc.perform(post("/api/users/{id}/courses", owner.getId()).header("Authorization", bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CSS 101\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long courseId = ((Number) JsonPath.read(course, "$.id")).longValue();

        // No login
        mvc.perform(get("/api/users/{id}/courses", owner.getId()))
                .andExpect(status().isUnauthorized());

        // Someone else's token on the owner's URL
        mvc.perform(get("/api/users/{id}/courses", owner.getId()).header("Authorization", bearer(stranger)))
                .andExpect(status().isForbidden());

        // The owner's course through the stranger's own URL
        mvc.perform(get("/api/users/{id}/courses/{c}/tasks", stranger.getId(), courseId)
                        .header("Authorization", bearer(stranger)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/users/{id}/courses/{c}", stranger.getId(), courseId)
                        .header("Authorization", bearer(stranger)))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankNamesAreRefused() throws Exception {
        User student = newUser();
        mvc.perform(post("/api/users/{id}/courses", student.getId()).header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    private User newUser() {
        String studentId = String.valueOf(100_000_000 + Math.floorMod(UUID.randomUUID().hashCode(), 900_000_000));
        return userRepository.save(new User("test-" + studentId, studentId + "@sdu.edu.kz"));
    }

    private String bearer(User user) {
        return "Bearer " + sessionService.start(user.getId());
    }
}
