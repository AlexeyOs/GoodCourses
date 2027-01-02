<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
<input type="hidden" name="expectedVersion" value="${expectedVersion}">
<input type="hidden" name="view" value="${selection.view}">
<input type="hidden" name="page" value="${requestScope.page}">
