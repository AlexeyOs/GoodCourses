<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="course" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="security" uri="http://www.springframework.org/security/tags" %>

<security:authorize access= "hasAuthority('USER')" var= "isUSer"/>

<c:if test="${not empty alertMsg}"><p class="alert alert-info"><c:out value="${alertMsg}"/></p></c:if>
<c:if test="${empty courses}"><p>На этой странице пока нет опубликованных курсов.</p></c:if>

<div class="row courses">
    <div id="profileContainer" class="col-xs-12" data-profile-total="${page.totalPages }" data-profile-number="${page.number }">
        <jsp:include page="fragment/courses-items.jsp" />
    </div>
</div>

<nav aria-label="Страницы каталога">
    <c:if test="${page.number > 0}">
        <a href="${pageContext.request.contextPath}/courses?pageNum=${page.number - 1}">Предыдущая страница</a>
    </c:if>
    <c:if test="${not page.last}">
        <a href="${pageContext.request.contextPath}/courses?pageNum=${page.number + 1}">Следующая страница</a>
    </c:if>
</nav>

<c:if test= "${isUSer}">
    <br/>
    <div class="row">
        <div class="col-md-8 col-sm-6">
            <p>Если в списке, не хватает хорошего IT курса, то добавьте его</p>
        </div>
        <div class="col-md-4 col-sm-6">
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/add/course">Добавить курс</a>
        </div>
    </div>
    <br/>
</c:if>
