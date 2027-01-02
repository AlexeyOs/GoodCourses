package net.os.goodcourses.controller;

import jakarta.servlet.http.HttpServletRequest;
import net.os.goodcourses.exception.ModerationConflictException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice(assignableTypes = {AdminCoursesController.class, ReviewModerationController.class,
        CourseController.class, FeedbackController.class, MyReviewsController.class, EditProfileController.class})
public class ModerationErrors {
    private static final Logger LOG = LoggerFactory.getLogger(ModerationErrors.class);

    @ExceptionHandler(ModerationConflictException.class)
    public ModelAndView conflict(ModerationConflictException error, HttpServletRequest request) {
        return failure(request, HttpStatus.CONFLICT, "Данные изменились", error.getMessage());
    }

    @ExceptionHandler(DataAccessException.class)
    public ModelAndView databaseFailure(DataAccessException error, HttpServletRequest request) {
        LOG.error("Database operation failed on {} {} ({})", request.getMethod(), request.getServletPath(),
                error.getMostSpecificCause().getClass().getSimpleName());
        return failure(request, HttpStatus.INTERNAL_SERVER_ERROR, "Не удалось выполнить запрос",
                "Откройте страницу снова, чтобы проверить текущее состояние.");
    }

    private ModelAndView failure(HttpServletRequest request, HttpStatus status, String title, String message) {
        String path = request.getServletPath();
        String next = "/courses";
        if (path.matches("/admin/(courses|reviews)/[0-9]+/[a-z-]+")) {
            next = path.substring(0, path.lastIndexOf('/'));
        } else if (path.matches("/admin/(courses|reviews)(/[0-9]+)?")) {
            next = path;
        } else if (path.startsWith("/my-profile/course-submissions") || path.equals("/add/course")) {
            next = "/my-profile/course-submissions";
        } else if (path.startsWith("/my-reviews") || path.equals("/add/feedback")) {
            next = "/my-reviews";
        } else if (path.matches("/edit/(courses|skills|about)")) {
            next = path;
        }
        ModelAndView view = new ModelAndView("exception/moderation");
        view.setStatus(status);
        view.addObject("title", title);
        view.addObject("message", message);
        view.addObject("nextPath", next);
        return view;
    }
}
