<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>

<c:forEach var="course" items="${courses }">
    <div class="card">
        <div class="card-header">
            <p><c:out value="${course.platform}" /></p>
        </div>
        <div class="card-body">
            <p>Предмет: <c:out value="${course.subjectOfStudy}" /></p>
            <a href="${pageContext.request.contextPath}/course/${course.id}" class="btn btn-primary pull-right">Подробнее</a>
        </div>
    </div>
</c:forEach>
