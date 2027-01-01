package net.os.goodcourses.service.impl;

import net.os.goodcourses.repository.projection.PublicCourseHeader;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.service.FindCourseService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class FindCourseServiceImpl implements FindCourseService {
    private final CourseRepository courses;

    public FindCourseServiceImpl(CourseRepository courses) {
        this.courses = courses;
    }

    @Override
    public Page<PublicCourseHeader> findPublished(Pageable pageable) {
        return courses.published(pageable);
    }
}
