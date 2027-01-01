package net.os.goodcourses.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.io.Serializable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.entity.ProfileCourse;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import net.os.goodcourses.repository.storage.ProfileCourseRepository;
import net.os.goodcourses.repository.storage.ProfileCourseRepository.Option;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileCourses {
    private final ProfileCourseRepository links;
    private final CourseRepository courses;
    private final EntityManager entities;

    public ProfileCourses(ProfileCourseRepository links, CourseRepository courses, EntityManager entities) {
        this.links = links;
        this.courses = courses;
        this.entities = entities;
    }

    public record Snapshot(long owner, Map<Long, Boolean> selections) implements Serializable {
        public Snapshot {
            selections = Map.copyOf(selections);
        }
    }

    public record Form(List<Course> courses, Snapshot snapshot) {}

    @Transactional(readOnly = true)
    public Form form(long owner) {
        List<Option> options = links.options(owner, ModerationStatus.PUBLISHED);
        Snapshot snapshot = new Snapshot(owner, options.stream().collect(
                Collectors.toMap(option -> option.getCourse().getId(), Option::getSelected)));
        return new Form(options.stream().map(Option::getCourse).toList(), snapshot);
    }

    @Transactional(readOnly = true)
    public List<PublicCourseHeader> published(long owner) {
        return links.publicCourses(owner, ModerationStatus.PUBLISHED);
    }

    @Transactional
    public void save(long owner, Snapshot snapshot, Set<Long> requested) {
        if (snapshot == null || snapshot.owner() != owner || !snapshot.selections().keySet().containsAll(requested)) {
            throw new ModerationConflictException("Обновите форму и выберите курсы из доступного списка.");
        }
        Profile profile = entities.find(Profile.class, owner, LockModeType.PESSIMISTIC_WRITE);
        if (profile == null) {
            throw new ResourceNotFoundException("Профиль не найден");
        }
        Set<Long> current = new HashSet<>(links.selectedIds(owner));
        for (long id : new TreeSet<>(snapshot.selections().keySet())) {
            boolean initial = snapshot.selections().get(id);
            boolean desired = requested.contains(id);
            if (current.contains(id) == desired) {
                continue;
            }
            if (desired == initial) {
                throw new ModerationConflictException("Выбор курсов изменился в другой вкладке.");
            }
            Course course = courses.lockById(id).filter(Course::isPublished)
                    .orElseThrow(() -> new ModerationConflictException("Доступность курса изменилась."));
            if (desired) {
                entities.persist(new ProfileCourse(profile, course));
            } else {
                links.deleteById(new ProfileCourse.Id(id, owner));
            }
        }
    }
}
