<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="course" tagdir="/WEB-INF/tags"%>
<nav class="navbar navbar-light bg-light" aria-label="Главная навигация">
    <a class="navbar-brand" href="<c:url value='/courses'/>">GoodCourses</a>
    <ul class="navbar-nav mr-auto"><course:link-on-courses/></ul>
    <ul class="navbar-nav ml-auto"><course:menu/></ul>
</nav>
