<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="gc" tagdir="/WEB-INF/tags"%>
<div class="card">
    <h1 class="card-header h4">${empty submissionKey ? 'Исправить заявку на курс' : 'Добавить курс'}</h1>
    <div class="card-body">
        <c:if test="${not empty course.decisionReason}">
            <p>Причина решения: <c:out value="${course.decisionReason}"/></p>
        </c:if>
        <form method="post">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
            <c:choose>
                <c:when test="${not empty submissionKey}"><input type="hidden" name="submissionKey" value="${submissionKey}"></c:when>
                <c:otherwise><input type="hidden" name="expectedVersion" value="${expectedVersion}"></c:otherwise>
            </c:choose>
            <gc:course-fields/>
            <button type="submit" class="btn btn-primary">Отправить на модерацию</button>
            <a class="btn btn-link" href="${pageContext.request.contextPath}/my-profile/course-submissions">Мои заявки на курсы</a>
        </form>
    </div>
</div>
