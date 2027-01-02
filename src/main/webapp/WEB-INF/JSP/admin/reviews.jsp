<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%@ taglib prefix="gc" tagdir="/WEB-INF/tags"%>
<c:url var="base" value="/admin/reviews"/>
<h1>Модерация отзывов</h1>
<nav class="mb-3" aria-label="Разделы модерации отзывов">
    <a class="btn btn-outline-primary" href="${base}">На модерации</a>
    <a class="btn btn-outline-primary" href="${base}?view=published">Опубликованные</a>
    <a class="btn btn-outline-primary" href="${base}?view=changes-requested">На доработке</a>
    <a class="btn btn-outline-primary" href="${base}?view=unpublished">Снятые</a>
</nav>
<c:if test="${decisionSaved}"><p class="alert alert-success" role="status">Решение сохранено.</p></c:if>
<c:choose>
    <c:when test="${empty reviews.content}">
        <p><c:choose><c:when test="${view eq 'pending'}">Отзывов на модерации нет.</c:when><c:otherwise>В этом разделе отзывов нет.</c:otherwise></c:choose></p>
        <a href="<c:url value='/admin/courses'/>">Открыть очередь курсов</a>
    </c:when>
    <c:otherwise>
        <ul class="list-group">
            <c:forEach var="review" items="${reviews.content}">
                <li class="list-group-item">
                    <a href="${base}/${review.id}?view=${view}&amp;page=${pageNumber}"><c:out value="${review.course.subjectOfStudy}"/> · Отзыв №${review.id}</a>
                    <span> — <c:out value="${review.moderationStatus.label}"/></span>
                    <span> · <c:choose><c:when test="${not empty review.submissionDate}"><fmt:formatDate value="${review.submissionDate}" pattern="dd.MM.yyyy HH:mm"/></c:when><c:otherwise>Дата неизвестна</c:otherwise></c:choose></span>
                    <c:if test="${not review.course.published}"><span> · Курс скрыт</span></c:if>
                </li>
            </c:forEach>
        </ul>
    </c:otherwise>
</c:choose>
<gc:moderation-pages items="${reviews}" path="/admin/reviews" view="${view}"/>
