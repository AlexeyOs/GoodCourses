package net.os.goodcourses.controller;

import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.service.FeedbackService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class CourseCardController {
    private final FeedbackService reviews;

    public CourseCardController(FeedbackService reviews) {
        this.reviews = reviews;
    }

    @GetMapping("/course/{id}")
    public String getCourse(@PathVariable("id") long id,
                            @RequestParam(value = "page", defaultValue = "0") int page,
                            Model model) {
        FeedbackService.CourseCard card = reviews.readCard(id, PageRequest.of(Math.max(0, page), 10));
        model.addAttribute("course", card.course());
        model.addAttribute("feedbacks", card.reviews().getContent());
        model.addAttribute("reviewPage", card.reviews());
        model.addAttribute("editFeedback", card.hasReview());
        model.addAttribute("ratingSummary", card.rating());
        if (!model.containsAttribute("feedbackForm")) {
            model.addAttribute("feedbackForm", new FeedbackForm());
        }
        return "course";
    }
}
