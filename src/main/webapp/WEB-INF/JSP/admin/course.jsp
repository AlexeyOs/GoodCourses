<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="gc" tagdir="/WEB-INF/tags"%>
<c:set var="base" value="${pageContext.request.contextPath}/admin/courses/${course.id}"/>
<a href="${pageContext.request.contextPath}/admin/courses?view=${selection.view}&amp;page=${requestScope.page}">Вернуться к списку курсов</a>
<h1 class="h4 mt-3"><c:out value="${empty course.subjectOfStudy ? 'Курс без темы' : course.subjectOfStudy}"/></h1>
<p>Статус: <strong><c:out value="${course.moderationStatus.label}"/></strong></p>
<gc:course-info/>
<c:if test="${not empty course.decisionReason}"><p>Причина: <c:out value="${course.decisionReason}"/></p></c:if>

<c:if test="${course.moderationStatus.view == 'pending'}">
    <form method="post" action="${base}/publish" class="my-3">
        <gc:course-decision-inputs/>
        <button class="btn btn-primary" type="submit">Опубликовать курс</button>
    </form>
    <section class="card my-3"><div class="card-body">
        <h2 class="h5">Исправить и опубликовать</h2>
        <form method="post" action="${base}/edit-and-publish">
            <gc:course-decision-inputs/>
            <gc:course-fields/>
            <button class="btn btn-primary" type="submit">Сохранить исправления и опубликовать</button>
        </form>
    </div></section>
</c:if>
<c:if test="${course.moderationStatus.view == 'pending' || course.published}">
    <c:set var="decision" value="${course.published ? 'Снять курс с публикации' : 'Вернуть курс на доработку'}"/>
    <section class="card my-3"><div class="card-body">
        <h2 class="h5"><c:out value="${decision}"/></h2>
        <p><c:out value="${course.subjectOfStudy}"/></p>
        <form method="post" action="${base}/${course.published ? 'unpublish' : 'return'}">
            <gc:course-decision-inputs/>
            <label for="reason">Причина решения</label>
            <textarea class="form-control" id="reason" name="reason" maxlength="1000" required><c:out value="${reason}"/></textarea>
            <c:if test="${not empty fieldErrors.reason}"><p class="text-danger" role="alert"><c:out value="${fieldErrors.reason}"/></p></c:if>
            <button class="btn btn-outline-danger mt-2" type="submit"><c:out value="${decision}"/></button>
        </form>
    </div></section>
</c:if>
<c:if test="${course.resubmittable && empty course.submitterId}">
    <form method="post" action="${base}/requeue">
        <gc:course-decision-inputs/>
        <button class="btn btn-primary" type="submit">Вернуть в очередь</button>
    </form>
</c:if>
