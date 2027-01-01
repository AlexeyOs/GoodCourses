package net.os.goodcourses.service;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.repository.storage.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseModerationService {
    private final CourseRepository courses;
    private final AdminAccess access;

    public CourseModerationService(CourseRepository courses, AdminAccess access) {
        this.courses = courses;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Page<Course> list(ModerationStatus status, Pageable page) {
        access.requireModeratorRead();
        if (status == ModerationStatus.LEGACY_HIDDEN) {
            throw missing();
        }
        return courses.findQueue(status, page);
    }

    @Transactional(readOnly = true)
    public Course detail(long id) {
        access.requireModeratorRead();
        return courses.findById(id).filter(c -> c.getModerationStatus() != ModerationStatus.LEGACY_HIDDEN)
                .orElseThrow(CourseModerationService::missing);
    }

    @Transactional
    public void decide(long id, long version, String action, CourseForm form, String reason) {
        long moderator = access.requireModerator();
        Course course = courses.lockById(id).filter(c -> c.getModerationStatus() != ModerationStatus.LEGACY_HIDDEN)
                .orElseThrow(CourseModerationService::missing);
        if (course.getVersion() != version) {
            throw new ModerationConflictException("Курс уже изменился. Откройте актуальную карточку.");
        }
        switch (action) {
            case "publish", "edit-and-publish" -> {
                requireStatus(course, ModerationStatus.PENDING);
                CourseForm accepted = "publish".equals(action) ? new CourseForm(course) : form;
                accepted.validate();
                accepted.copyTo(course);
                course.recordDecision(ModerationStatus.PUBLISHED, moderator, null);
            }
            case "return" -> {
                requireStatus(course, ModerationStatus.PENDING);
                course.recordDecision(ModerationStatus.CHANGES_REQUESTED, moderator, CourseForm.requiredReason(reason));
            }
            case "unpublish" -> {
                requireStatus(course, ModerationStatus.PUBLISHED);
                course.recordDecision(ModerationStatus.UNPUBLISHED, moderator, CourseForm.requiredReason(reason));
            }
            case "requeue" -> {
                if (course.getSubmitterId() != null || !course.isResubmittable()) {
                    throw conflict();
                }
                course.recordDecision(ModerationStatus.PENDING, moderator, null);
            }
            default -> throw missing();
        }
    }

    private static void requireStatus(Course course, ModerationStatus expected) {
        if (course.getModerationStatus() != expected) {
            throw conflict();
        }
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Карточка модерации не найдена.");
    }

    private static ModerationConflictException conflict() {
        return new ModerationConflictException("Это действие недоступно для текущего состояния курса.");
    }
}
