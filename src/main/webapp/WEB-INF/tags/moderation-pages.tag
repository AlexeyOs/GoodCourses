<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ attribute name="items" required="true" type="org.springframework.data.domain.Page" %>
<%@ attribute name="path" required="true" %>
<%@ attribute name="view" required="false" %>
<c:if test="${items.totalPages > 1 || items.number > 0}">
    <nav aria-label="Страницы списка">
        <c:if test="${items.number > 0}">
            <c:url var="prevUrl" value="${path}">
                <c:param name="page" value="${items.number - 1}"/>
                <c:if test="${not empty view}"><c:param name="view" value="${view}"/></c:if>
            </c:url>
            <a href="<c:out value='${prevUrl}'/>">Предыдущая</a>
        </c:if>
        <span class="mx-2">Страница ${items.number + 1}</span>
        <c:if test="${not items.last}">
            <c:url var="nextUrl" value="${path}">
                <c:param name="page" value="${items.number + 1}"/>
                <c:if test="${not empty view}"><c:param name="view" value="${view}"/></c:if>
            </c:url>
            <a href="<c:out value='${nextUrl}'/>">Следующая</a>
        </c:if>
    </nav>
</c:if>
