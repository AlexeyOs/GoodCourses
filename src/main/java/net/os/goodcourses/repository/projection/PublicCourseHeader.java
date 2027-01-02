package net.os.goodcourses.repository.projection;

/** Public fields used by the course card and the review submission form. */
public interface PublicCourseHeader {
    long getId();
    String getSubjectOfStudy();
    String getPlatform();
    String getAuthor();
    String getLink();
    java.sql.Date getFinishDate();
}
