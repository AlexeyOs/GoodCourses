package net.os.goodcourses.controller;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.service.CourseModerationService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/courses")
public class AdminCoursesController {
    private final CourseModerationService moderation;

    public AdminCoursesController(CourseModerationService moderation) {
        this.moderation = moderation;
    }

    @GetMapping
    public String queue(@RequestParam(defaultValue = "pending") String view,
                        @RequestParam(defaultValue = "0") int page, Model model) {
        ModerationStatus status = selected(view);
        model.addAttribute("items", moderation.list(status, PageRequest.of(Math.max(0, page), 10)));
        model.addAttribute("selection", status);
        return "admin/courses";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable long id, @RequestParam(defaultValue = "pending") String view,
                         @RequestParam(defaultValue = "0") int page, Model model) {
        Course course = moderation.detail(id);
        model.addAttribute("courseForm", new CourseForm(course));
        return card(course, course.getVersion(), selected(view), page, model);
    }

    @PostMapping("/{id}/{action:publish|edit-and-publish|return|unpublish|requeue}")
    public String decide(@PathVariable long id, @PathVariable String action,
                         @RequestParam long expectedVersion, @RequestParam(required = false) String reason,
                         @RequestParam(defaultValue = "pending") String view, @RequestParam(defaultValue = "0") int page,
                         @ModelAttribute("courseForm") CourseForm form, Model model, RedirectAttributes redirect) {
        ModerationStatus status = selected(view);
        try {
            moderation.decide(id, expectedVersion, action, form, reason);
        } catch (CourseForm.Invalid e) {
            Course course = moderation.detail(id);
            if (!"edit-and-publish".equals(action)) {
                model.addAttribute("courseForm", new CourseForm(course));
            }
            model.addAttribute("reason", reason);
            model.addAttribute("fieldErrors", e.getErrors());
            return card(course, expectedVersion, status, page, model);
        }
        redirect.addAttribute("view", status.getView());
        redirect.addAttribute("page", Math.max(0, page));
        redirect.addFlashAttribute("message", "Решение по курсу сохранено.");
        return "redirect:/admin/courses";
    }

    private static String card(Course course, long version, ModerationStatus status, int page, Model model) {
        model.addAttribute("course", course);
        model.addAttribute("expectedVersion", version);
        model.addAttribute("selection", status);
        model.addAttribute("page", Math.max(0, page));
        return "admin/course";
    }

    private static ModerationStatus selected(String view) {
        for (ModerationStatus status : ModerationStatus.values()) {
            if (view.equals(status.getView())) {
                return status;
            }
        }
        throw new ResourceNotFoundException("Раздел модерации не найден.");
    }
}
