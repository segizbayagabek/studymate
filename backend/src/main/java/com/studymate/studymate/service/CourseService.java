package com.studymate.studymate.service;

import com.studymate.studymate.dto.course.CourseRequest;
import com.studymate.studymate.dto.course.CourseResponse;
import com.studymate.studymate.entity.Course;
import com.studymate.studymate.entity.User;
import com.studymate.studymate.exception.ResourceNotFoundException;
import com.studymate.studymate.repository.CourseRepository;
import com.studymate.studymate.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Courses belong to one student; another student's course is reported as "not found"
@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public CourseService(CourseRepository courseRepository, UserRepository userRepository) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    public List<CourseResponse> getCourses(Long userId) {
        return courseRepository.findByUserIdOrderByIdAsc(userId).stream()
                .map(CourseService::toResponse)
                .toList();
    }

    public CourseResponse getCourse(Long userId, Long courseId) {
        return toResponse(findUserCourse(userId, courseId));
    }

    @Transactional
    public CourseResponse createCourse(Long userId, CourseRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        return toResponse(courseRepository.save(new Course(request.name(), request.description(), user)));
    }

    @Transactional
    public CourseResponse updateCourse(Long userId, Long courseId, CourseRequest request) {
        Course course = findUserCourse(userId, courseId);
        course.update(request.name(), request.description());
        return toResponse(course);
    }

    @Transactional
    public void deleteCourse(Long userId, Long courseId) {
        courseRepository.delete(findUserCourse(userId, courseId));
    }

    private Course findUserCourse(Long userId, Long courseId) {
        return courseRepository.findByIdAndUserId(courseId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Course", courseId));
    }

    private static CourseResponse toResponse(Course course) {
        return new CourseResponse(course.getId(), course.getName(), course.getDescription());
    }
}
