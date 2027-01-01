<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<h1><c:out value="${title}"/></h1>
<p><c:out value="${message}" /></p>
<a href="<c:url value='${nextPath}'/>">Открыть актуальную страницу</a>
