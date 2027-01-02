package net.os.goodcourses.controller;

import jakarta.servlet.http.HttpSession;
import net.os.goodcourses.Constants;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import net.os.goodcourses.service.AddCourseService;
import net.os.goodcourses.service.FindCourseService;
import net.os.goodcourses.util.SecurityUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashSet;
import java.util.UUID;

@Controller
public class CourseController {
    private static final String MY_SUBMISSIONS = "/my-profile/course-submissions";
    private static final String FORM_KEYS = CourseController.class.getName() + ".formKeys";

    private final AddCourseService submissions;
    private final FindCourseService catalogue;

    public CourseController(AddCourseService submissions, FindCourseService catalogue) {
        this.submissions = submissions;
        this.catalogue = catalogue;
    }

    @GetMapping("/courses")
    public String catalogue(@RequestParam(defaultValue = "0") int pageNum, Model model) {
        Page<PublicCourseHeader> courses = catalogue.findPublished(PageRequest.of(Math.max(0, pageNum),
                Constants.MAX_PROFILES_PER_PAGE, Sort.by("id")));
        model.addAttribute("courses", courses.getContent());
        model.addAttribute("page", courses);
        model.addAttribute("auth", SecurityUtil.isCurrentProfileAuthentificated());
        return "courses";
    }

    @GetMapping("/add/course")
    public String newCourse(Model model, HttpSession session) {
        UUID key = UUID.randomUUID();
        synchronized (session) {
            LinkedHashSet<UUID> keys = keys(session);
            if (keys.size() >= 32) {
                keys.removeFirst();
            }
            keys.add(key);
            session.setAttribute(FORM_KEYS, keys);
        }
        model.addAttribute("submissionKey", key);
        model.addAttribute("courseForm", new CourseForm());
        return "add/course";
    }

    @PostMapping("/add/course")
    public String submit(@ModelAttribute("courseForm") CourseForm form, @RequestParam UUID submissionKey,
                         HttpSession session, Model model, RedirectAttributes redirect) {
        boolean issued;
        synchronized (session) {
            issued = keys(session).contains(submissionKey);
        }
        try {
            submissions.submit(form, submissionKey, issued);
        } catch (CourseForm.Invalid e) {
            model.addAttribute("fieldErrors", e.getErrors());
            model.addAttribute("submissionKey", submissionKey);
            return "add/course";
        }
        synchronized (session) {
            LinkedHashSet<UUID> keys = keys(session);
            keys.remove(submissionKey);
            session.setAttribute(FORM_KEYS, keys);
        }
        redirect.addFlashAttribute("message", "Курс отправлен на модерацию.");
        return "redirect:" + MY_SUBMISSIONS;
    }

    @SuppressWarnings("unchecked")
    private static LinkedHashSet<UUID> keys(HttpSession session) {
        LinkedHashSet<UUID> keys = (LinkedHashSet<UUID>) session.getAttribute(FORM_KEYS);
        return keys == null ? new LinkedHashSet<>() : keys;
    }

    @GetMapping(MY_SUBMISSIONS)
    public String submissions(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("submissions", submissions.mySubmissions(PageRequest.of(Math.max(0, page), 10)));
        return "course-submissions";
    }

    @GetMapping(MY_SUBMISSIONS + "/{id}/edit")
    public String edit(@PathVariable long id, Model model) {
        Course course = submissions.getEditable(id);
        model.addAttribute("course", course);
        model.addAttribute("expectedVersion", course.getVersion());
        model.addAttribute("courseForm", new CourseForm(course));
        return "add/course";
    }

    @PostMapping(MY_SUBMISSIONS + "/{id}/edit")
    public String resubmit(@PathVariable long id, @RequestParam long expectedVersion,
                           @ModelAttribute("courseForm") CourseForm form, Model model, RedirectAttributes redirect) {
        try {
            submissions.resubmit(id, expectedVersion, form);
        } catch (CourseForm.Invalid e) {
            model.addAttribute("course", submissions.getEditable(id));
            model.addAttribute("expectedVersion", expectedVersion);
            model.addAttribute("fieldErrors", e.getErrors());
            return "add/course";
        }
        redirect.addFlashAttribute("message", "Исправленный курс отправлен на модерацию.");
        return "redirect:" + MY_SUBMISSIONS;
    }
}
