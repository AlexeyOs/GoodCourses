<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form"%>
<c:url var="base" value="/admin/reviews/${review.id}"/>
<c:set var="pending" value="${review.moderationStatus.name() eq 'PENDING'}"/>
<c:set var="editBase" value="${pending ? review.proposedRevision : review.publishedRevision}"/>
<c:set var="selection" value="view=${view}&amp;page=${pageNumber}"/>
<p><a href="<c:url value='/admin/reviews'/>?${selection}">Вернуться к списку отзывов</a></p>
<h1>Отзыв на курс «<c:out value="${review.course.subjectOfStudy}"/>»</h1>
<p>Автор отзыва №${review.profileId} · <c:out value="${review.moderationStatus.label}"/></p>
<c:if test="${not review.course.published}"><p class="alert alert-warning">Курс скрыт. Публикация отзыва приостановлена.</p></c:if>
<c:if test="${empty review.publishedRevision}"><p>Публичной редакции пока нет.</p></c:if>
<c:if test="${not empty review.decisionReason}"><p>Причина решения: <c:out value="${review.decisionReason}"/></p></c:if>
<section class="card mb-3"><div class="card-body">
    <h2 class="h5">Последняя редакция</h2>
    <p class="course-feedback-text"><c:out value="${review.proposedRevision.description}"/></p>
    <p>Оценка: <c:out value="${review.proposedRevision.rating}" default="Без оценки"/></p>
</div></section>
<c:if test="${not empty review.publishedRevision and review.proposedRevision.id ne review.publishedRevision.id}">
    <section class="card mb-3"><div class="card-body">
        <h2 class="h5">Одобренная редакция</h2>
        <p class="course-feedback-text"><c:out value="${review.publishedRevision.description}"/></p>
        <p>Оценка: <c:out value="${review.publishedRevision.rating}" default="Без оценки"/></p>
    </div></section>
</c:if>
<c:if test="${pending and review.course.published}">
    <form action="${base}/publish" method="post" class="mb-3">
        <input type="hidden" name="view" value="${view}"/><input type="hidden" name="page" value="${pageNumber}"/>
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
        <input type="hidden" name="expectedVersion" value="${review.version}"/>
        <input type="hidden" name="revisionId" value="${review.proposedRevision.id}"/>
        <button class="btn btn-primary" type="submit">Опубликовать</button>
    </form>
</c:if>
<c:if test="${not empty editBase and review.course.published}">
    <section class="card mb-3"><div class="card-body"><h2 class="h5">Исправить и опубликовать</h2>
        <form:form action="${base}/edit-and-publish" method="post" modelAttribute="feedbackForm" htmlEscape="true">
            <input type="hidden" name="view" value="${view}"/><input type="hidden" name="page" value="${pageNumber}"/>
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <input type="hidden" name="expectedVersion" value="${review.version}"/>
            <input type="hidden" name="revisionId" value="${editBase.id}"/>
            <div class="form-group"><form:label path="description">Текст для публикации</form:label>
                <form:textarea path="description" cssClass="form-control" rows="5" maxlength="2000" required="required" htmlEscape="true"/>
                <form:errors path="description" cssClass="text-danger" element="div"/>
            </div>
            <div class="form-group"><form:label path="rating">Оценка от 1 до 5</form:label>
                <form:input path="rating" type="number" min="1" max="5" required="required" cssClass="form-control" htmlEscape="true"/>
                <form:errors path="rating" cssClass="text-danger" element="div"/>
            </div>
            <button type="submit" class="btn btn-primary">Исправить и опубликовать</button>
        </form:form>
    </div></section>
</c:if>
<c:forTokens var="action" items="return,unpublish" delims=",">
    <c:if test="${action eq 'return' and pending or action eq 'unpublish' and not empty review.publishedRevision}">
        <c:set var="label" value="${action eq 'return' ? 'Вернуть на доработку' : 'Снять с публикации'}"/>
        <details class="mb-3" <c:if test="${failedAction eq action}">open</c:if>>
            <summary>${label}</summary>
            <form action="${base}/${action}" method="post" class="mt-2">
                <input type="hidden" name="view" value="${view}"/><input type="hidden" name="page" value="${pageNumber}"/>
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                <input type="hidden" name="expectedVersion" value="${review.version}"/>
                <input type="hidden" name="revisionId" value="${action eq 'return' ? review.proposedRevision.id : review.publishedRevision.id}"/>
                <label for="reason-${action}">Причина для автора</label>
                <textarea class="form-control" id="reason-${action}" name="reason" maxlength="1000" required><c:if test="${failedAction eq action}"><c:out value="${reason}"/></c:if></textarea>
                <c:if test="${failedAction eq action and not empty reasonError}"><p class="text-danger"><c:out value="${reasonError}"/></p></c:if>
                <button type="submit" class="btn btn-danger mt-2">${label}</button>
            </form>
        </details>
    </c:if>
</c:forTokens>
