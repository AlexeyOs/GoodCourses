package net.os.goodcourses.form;

import net.os.goodcourses.entity.Course;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashMap;
import java.util.Map;

public class CourseForm {
    private String platform;
    private String author;
    private String subjectOfStudy;
    private String link;

    public CourseForm() {
    }

    public CourseForm(Course course) {
        platform = course.getPlatform();
        author = course.getAuthor();
        subjectOfStudy = course.getSubjectOfStudy();
        link = course.getLink();
    }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = clean(platform); }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = clean(author); }
    public String getSubjectOfStudy() { return subjectOfStudy; }
    public void setSubjectOfStudy(String subjectOfStudy) { this.subjectOfStudy = clean(subjectOfStudy); }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = clean(link); }

    public void validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (length(platform) > 60) {
            errors.put("platform", "Укажите не более 60 символов.");
        }
        if (length(author) > 60) {
            errors.put("author", "Укажите не более 60 символов.");
        }
        if (subjectOfStudy == null || subjectOfStudy.isBlank() || length(subjectOfStudy) > 120) {
            errors.put("subjectOfStudy", "Укажите тему курса длиной до 120 символов.");
        }
        if (!validLink()) {
            errors.put("link", "Укажите ссылку на курс с http:// или https:// без имени пользователя и пароля.");
        }
        if (!errors.isEmpty()) {
            throw new Invalid(errors);
        }
    }

    private boolean validLink() {
        if (link == null) {
            return false;
        }
        try {
            URI uri = new URI(link);
            return uri.getHost() != null && uri.getRawUserInfo() == null
                    && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()));
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    public void copyTo(Course course) {
        course.setPlatform(platform);
        course.setAuthor(author);
        course.setSubjectOfStudy(subjectOfStudy);
        course.setLink(URI.create(link).toASCIIString());
    }

    public static String requiredReason(String raw) {
        String reason = clean(raw);
        if (reason == null || reason.isBlank() || length(reason) > 1000) {
            throw new Invalid(Map.of("reason", "Укажите причину длиной от 1 до 1000 символов."));
        }
        return reason;
    }

    private static String clean(String value) {
        return value == null ? null : value.strip();
    }

    private static int length(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }

    public static final class Invalid extends IllegalArgumentException {
        private final Map<String, String> errors;

        public Invalid(Map<String, String> errors) {
            super("Проверьте поля формы.");
            this.errors = Map.copyOf(errors);
        }

        public Map<String, String> getErrors() { return errors; }
    }
}
