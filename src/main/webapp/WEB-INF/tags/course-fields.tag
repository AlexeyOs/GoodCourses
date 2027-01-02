<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:forEach var="field" items="${['subjectOfStudy','platform','author','link']}">
    <div class="form-group">
        <label for="${field}">
            <c:choose>
                <c:when test="${field == 'subjectOfStudy'}">Тема курса</c:when>
                <c:when test="${field == 'platform'}">Платформа</c:when>
                <c:when test="${field == 'author'}">Преподаватель</c:when>
                <c:otherwise>Ссылка на курс</c:otherwise>
            </c:choose>
        </label>
        <input class="form-control" id="${field}" name="${field}"
               type="${field == 'link' ? 'url' : 'text'}" value="<c:out value='${courseForm[field]}'/>"
               ${field == 'subjectOfStudy' || field == 'link' ? 'required' : ''}>
        <c:if test="${not empty fieldErrors[field]}">
            <p class="text-danger" role="alert"><c:out value="${fieldErrors[field]}"/></p>
        </c:if>
    </div>
</c:forEach>
