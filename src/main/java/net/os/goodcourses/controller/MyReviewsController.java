package net.os.goodcourses.controller;

import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.service.FeedbackService;
import net.os.goodcourses.exception.ModerationConflictException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.validation.Valid;

@Controller
public class MyReviewsController {
    private static final int PAGE_SIZE = 10;

    private final FeedbackService feedbackService;

    @Autowired
    public MyReviewsController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping("/my-reviews")
    public String list(@RequestParam(value = "page", defaultValue = "0") int pageNumber,
                       Model model) {
        int safePageNumber = Math.max(pageNumber, 0);
        Page<FeedBack> reviews = feedbackService.findMyReviews(
                PageRequest.of(safePageNumber, PAGE_SIZE));
        model.addAttribute("reviews", reviews);
        model.addAttribute("page", reviews);
        return "my-reviews";
    }

    @GetMapping("/my-reviews/{id}/edit")
    public String edit(@PathVariable("id") long feedbackId, Model model) {
        FeedBack feedback = feedbackService.findOwned(feedbackId);
        model.addAttribute("feedback", feedback);
        model.addAttribute("feedbackForm", new FeedbackForm(
                feedback.getProposedRevision().getDescription(), feedback.getProposedRevision().getRating()));
        return "edit/feedback";
    }

    @PostMapping("/my-reviews/{id}/edit")
    public String update(@PathVariable("id") long feedbackId,
                         @RequestParam("expectedVersion") long expectedVersion,
                         @Valid @ModelAttribute("feedbackForm") FeedbackForm form,
                         BindingResult bindingResult,
                         Model model, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            FeedBack feedback = feedbackService.findOwned(feedbackId);
            if (feedback.getVersion() != expectedVersion) {
                throw new ModerationConflictException("Данные изменились. Откройте актуальную карточку.");
            }
            model.addAttribute("feedback", feedback);
            return "edit/feedback";
        }

        feedbackService.update(feedbackId, expectedVersion, form);
        redirect.addFlashAttribute("feedbackSubmitted", true);
        return "redirect:/my-reviews";
    }

    @PostMapping("/my-reviews/{id}/delete")
    public String delete(@PathVariable("id") long feedbackId,
                         @RequestParam("expectedVersion") long expectedVersion) {
        feedbackService.delete(feedbackId, expectedVersion);
        return "redirect:/my-reviews";
    }
}
