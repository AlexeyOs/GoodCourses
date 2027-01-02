package net.os.goodcourses.service.impl;

import java.util.Optional;
import java.util.UUID;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.service.AddCourseService;
import net.os.goodcourses.util.SecurityUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddCourseServiceImpl implements AddCourseService {
    private final CourseRepository courses;

    public AddCourseServiceImpl(CourseRepository courses) {
        this.courses = courses;
    }

    @Override
    @Transactional
    public long submit(CourseForm form, UUID key, boolean issuedKey) {
        long owner = currentOwner();
        Optional<Course> previous = courses.findBySubmitterIdAndSubmissionKey(owner, key);
        if (previous.isPresent()) {
            return previous.get().getId();
        }
        if (!issuedKey) {
            throw new ModerationConflictException("Срок действия формы истёк. Откройте форму добавления курса ещё раз.");
        }
        form.validate();
        courses.insertSubmission(owner, key, form.getPlatform(), form.getAuthor(), form.getSubjectOfStudy(),
                java.net.URI.create(form.getLink()).toASCIIString());
        // Another transaction may already have inserted this exact submission key.
        return courses.findBySubmitterIdAndSubmissionKey(owner, key).orElseThrow().getId();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Course> mySubmissions(Pageable page) {
        return courses.findBySubmitterIdOrderBySubmittedAtDescIdDesc(currentOwner(), page);
    }

    @Override
    @Transactional(readOnly = true)
    public Course getEditable(long id) {
        Course course = courses.findByIdAndSubmitterId(id, currentOwner()).orElseThrow(AddCourseServiceImpl::missing);
        requireEditable(course);
        return course;
    }

    @Override
    @Transactional
    public void resubmit(long id, long version, CourseForm form) {
        Course course = courses.lockByIdAndSubmitterId(id, currentOwner()).orElseThrow(AddCourseServiceImpl::missing);
        requireEditable(course);
        if (course.getVersion() != version) {
            throw new ModerationConflictException("Заявка уже изменилась. Откройте актуальную карточку.");
        }
        form.validate();
        form.copyTo(course);
        course.resubmit();
    }

    private static long currentOwner() {
        Long owner = SecurityUtil.getCurrentIdProfile();
        if (owner == null) {
            throw new AccessDeniedException("Требуется вход.");
        }
        return owner;
    }

    private static void requireEditable(Course course) {
        if (!course.isResubmittable()) {
            throw new ModerationConflictException("Исправить можно заявку на доработке или снятый с публикации курс.");
        }
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Заявка не найдена.");
    }
}
