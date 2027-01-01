<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="gc" tagdir="/WEB-INF/tags"%>
<h1 class="h4">Модерация курсов</h1>
<nav class="nav mb-3" aria-label="Разделы модерации курсов">
    <a class="nav-link" href="?view=pending">На модерации</a>
    <a class="nav-link" href="?view=published">Опубликованные</a>
    <a class="nav-link" href="?view=changes-requested">На доработке</a>
    <a class="nav-link" href="?view=unpublished">Снятые</a>
</nav>
<h2 class="h5">Статус: <c:out value="${selection.label}"/></h2>
<c:if test="${not empty message}"><p class="alert alert-success" role="status"><c:out value="${message}"/></p></c:if>
<c:choose>
    <c:when test="${empty items.content}">
        <p>${selection.view == 'pending' ? 'Курсов на модерации нет.' : 'В этом разделе пока нет курсов.'}</p>
        <a href="${pageContext.request.contextPath}/admin/reviews">Перейти к модерации отзывов</a>
    </c:when>
    <c:otherwise>
        <ul class="list-group mb-3">
            <c:forEach var="course" items="${items.content}">
                <li class="list-group-item">
                    <a href="${pageContext.request.contextPath}/admin/courses/${course.id}?view=${selection.view}&amp;page=${items.number}">
                        <c:out value="${empty course.subjectOfStudy ? 'Курс без темы' : course.subjectOfStudy}"/>
                    </a>
                    <span class="ml-2 text-muted"><c:out value="${course.submittedAt}" default="Дата неизвестна"/></span>
                </li>
            </c:forEach>
        </ul>
    </c:otherwise>
</c:choose>
<gc:moderation-pages items="${items}" path="/admin/courses" view="${selection.view}"/>
