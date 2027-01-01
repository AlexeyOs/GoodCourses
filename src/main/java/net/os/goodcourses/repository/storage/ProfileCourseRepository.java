package net.os.goodcourses.repository.storage;

import java.util.List;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.entity.ProfileCourse;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfileCourseRepository extends JpaRepository<ProfileCourse, ProfileCourse.Id> {
    interface Option {
        Course getCourse();
        boolean getSelected();
    }

    @Query("""
            select c as course, case when pc.id.courseId is null then false else true end as selected
            from Course c left join ProfileCourse pc on pc.course = c and pc.profile.id = :profile
            where c.moderationStatus = :status order by c.id
            """)
    List<Option> options(@Param("profile") long profile, @Param("status") ModerationStatus status);

    @Query("""
            select c.id as id, c.subjectOfStudy as subjectOfStudy, c.platform as platform,
                   c.author as author, c.link as link, c.finishDate as finishDate
            from ProfileCourse pc join pc.course c where pc.profile.id = :profile
            and c.moderationStatus = :status order by c.id
            """)
    List<PublicCourseHeader> publicCourses(@Param("profile") long profile, @Param("status") ModerationStatus status);

    @Query("select pc.id.courseId from ProfileCourse pc where pc.id.profileId = :profile")
    List<Long> selectedIds(@Param("profile") long profile);
}
