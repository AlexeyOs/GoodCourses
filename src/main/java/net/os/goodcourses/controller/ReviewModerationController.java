package net.os.goodcourses.controller;

import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.service.impl.ReviewModerationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequestMapping("/admin/reviews")
public class ReviewModerationController {
    private static final Set<String> VIEWS = Set.of("pending", "published", "changes-requested", "unpublished");
    private final ReviewModerationService moderation;
    private final Validator validator;

    public ReviewModerationController(ReviewModerationService moderation,
                                      @Qualifier("localValidatorFactoryBean") Validator validator) {
        this.moderation = moderation;
        this.validator = validator;
    }

    @GetMapping
    public String queue(@RequestParam(value = "view", defaultValue = "pending") String view,
                        @RequestParam(value = "page", defaultValue = "0") int page, Model model) {
        selection(view, page, model);
        Page<FeedBack> reviews = moderation.list(view, page);
        model.addAttribute("reviews", reviews);
        return "admin/reviews";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable("id") long id,
                          @RequestParam(value = "view", defaultValue = "pending") String view,
                          @RequestParam(value = "page", defaultValue = "0") int page, Model model) {
        selection(view, page, model);
        FeedBack review = moderation.get(id);
        FeedbackRevision base = review.getModerationStatus() == ModerationStatus.PENDING
                ? review.getProposedRevision() : review.getPublishedRevision();
        model.addAttribute("review", review);
        model.addAttribute("feedbackForm", base == null ? new FeedbackForm()
                : new FeedbackForm(base.getDescription(), base.getRating()));
        return "admin/review";
    }

    @PostMapping("/{id}/{action:publish|edit-and-publish|return|unpublish}")
    public String decide(@PathVariable("id") long id, @PathVariable("action") String action,
                         @RequestParam("expectedVersion") long expectedVersion,
                         @RequestParam("revisionId") long revisionId,
                         @RequestParam(value = "reason", required = false) String reason,
                         @ModelAttribute("feedbackForm") FeedbackForm form, BindingResult errors,
                         @RequestParam(value = "view", defaultValue = "pending") String view,
                         @RequestParam(value = "page", defaultValue = "0") int page,
                         Model model, RedirectAttributes redirect) {
        selection(view, page, model);
        if ("edit-and-publish".equals(action)) {
            validator.validate(form, errors);
        }
        if (!errors.hasErrors()) {
            try {
                moderation.decide(id, action, expectedVersion, revisionId, form, reason);
                redirect.addAttribute("view", view);
                redirect.addAttribute("page", Math.max(0, page));
                redirect.addFlashAttribute("decisionSaved", true);
                return "redirect:/admin/reviews";
            } catch (IllegalArgumentException invalid) {
                model.addAttribute("reasonError", invalid.getMessage());
            }
        }
        // Preserve the reviewed version on validation errors, even if the material
        // changed in another tab while this form was being submitted.
        FeedBack review = moderation.get(id);
        if (review.getVersion() != expectedVersion) {
            throw new ModerationConflictException("Данные изменились. Откройте актуальную карточку.");
        }
        model.addAttribute("review", review);
        model.addAttribute("reason", reason);
        model.addAttribute("failedAction", action);
        return "admin/review";
    }

    private static void selection(String view, int page, Model model) {
        if (!VIEWS.contains(view)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неизвестный раздел");
        }
        model.addAttribute("view", view);
        model.addAttribute("pageNumber", Math.max(0, page));
    }
}
