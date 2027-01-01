<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags"%>

<c:forEach var="profile" items="${profiles }">
	<spring:url var="profileUrl" value="/{uid}"><spring:param name="uid" value="${profile.uid}"/></spring:url>
	<div class="card">
		<div class="card-body">
			<div class="media-left media-top">
				<c:choose>
					<c:when test="${not empty profile.smallPhoto}">
						<c:set var="photoUrl" value="${profile.smallPhoto}" />
					</c:when>
					<c:otherwise>
						<c:set var="photoUrl" value="${pageContext.request.contextPath}/static/img/profile-placeholder.png" />
					</c:otherwise>
				</c:choose>
				<a href="<c:out value='${profileUrl}'/>"><img alt="<c:out value="${profile.fullName}" />" src="<c:out value='${photoUrl}' />" class="photo"></a>
			</div>
			<div class="media-body search-result-item">
				<a href="<c:out value='${profileUrl}'/>" class="btn btn-primary pull-right">Детали</a>
				<h4 class="media-heading">
					<a href="<c:out value='${profileUrl}'/>">${profile.id}) <c:out value="${profile.fullName}" /></a>
				</h4>
				<c:if test="${not empty profile.aboutMe}">
					<p><c:out value="${profile.aboutMe}" /></p>
				</c:if>
				<p><c:out value="${profile.city}"/>, <c:out value="${profile.country}"/></p>
			</div>
		</div>
	</div>
</c:forEach>
