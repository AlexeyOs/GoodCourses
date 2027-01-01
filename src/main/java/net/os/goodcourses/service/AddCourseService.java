package net.os.goodcourses.service;

import java.util.UUID;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.form.CourseForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AddCourseService {
    long submit(CourseForm form, UUID key, boolean issuedKey);
    Page<Course> mySubmissions(Pageable page);
    Course getEditable(long id);
    void resubmit(long id, long version, CourseForm form);
}
