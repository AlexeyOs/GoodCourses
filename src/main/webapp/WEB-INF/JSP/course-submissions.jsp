<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="gc" tagdir="/WEB-INF/tags"%>
<h1 class="h4">Мои заявки на курсы</h1>
<c:if test="${not empty message}"><p class="alert alert-success" role="status"><c:out value="${message}"/></p></c:if>
<c:if test="${empty submissions.content}"><p>На этой странице пока нет заявок.</p></c:if>
<c:forEach var="course" items="${submissions.content}">
    <article class="card mb-3">
        <div class="card-body">
            <h2 class="h5"><c:out value="${course.subjectOfStudy}"/></h2>
            <p>Статус: <strong><c:out value="${course.moderationStatus.label}"/></strong></p>
            <c:if test="${not empty course.decisionReason}">
                <p>Причина последнего решения: <c:out value="${course.decisionReason}"/></p>
            </c:if>
            <c:if test="${course.resubmittable}">
                <a href="${pageContext.request.contextPath}/my-profile/course-submissions/${course.id}/edit">Исправить заявку</a>
            </c:if>
            <c:if test="${course.published}">
                <a href="${pageContext.request.contextPath}/course/${course.id}">Перейти к курсу</a>
            </c:if>
        </div>
    </article>
</c:forEach>
<gc:moderation-pages items="${submissions}" path="/my-profile/course-submissions"/>
<a class="btn btn-primary my-3" href="${pageContext.request.contextPath}/add/course">Добавить курс</a>
