package com.studymate.studymate.controller;

import com.studymate.studymate.dto.course.CourseRequest;
import com.studymate.studymate.dto.course.CourseResponse;
import com.studymate.studymate.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// The signed-in student's own courses. Under /api/users/{userId}, so AuthInterceptor
// makes sure nobody can read or change another student's courses.
@RestController
@RequestMapping("/api/users/{userId}/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public List<CourseResponse> getCourses(@PathVariable Long userId) {
        return courseService.getCourses(userId);
    }

    @GetMapping("/{courseId}")
    public CourseResponse getCourse(@PathVariable Long userId, @PathVariable Long courseId) {
        return courseService.getCourse(userId, courseId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse createCourse(@PathVariable Long userId, @Valid @RequestBody CourseRequest request) {
        return courseService.createCourse(userId, request);
    }

    @PutMapping("/{courseId}")
    public CourseResponse updateCourse(
            @PathVariable Long userId,
            @PathVariable Long courseId,
            @Valid @RequestBody CourseRequest request) {

        return courseService.updateCourse(userId, courseId, request);
    }

    @DeleteMapping("/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long userId, @PathVariable Long courseId) {
        courseService.deleteCourse(userId, courseId);
    }
}
