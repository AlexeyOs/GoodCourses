package net.os.goodcourses.service;

import net.os.goodcourses.repository.projection.PublicCourseHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FindCourseService {
    Page<PublicCourseHeader> findPublished(Pageable pageable);
}
