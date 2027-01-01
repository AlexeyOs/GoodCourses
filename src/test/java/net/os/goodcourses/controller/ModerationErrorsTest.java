package net.os.goodcourses.controller;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ModerationErrorsTest {
    @Test
    void failedAuditWriteReturnsAnErrorAndAnInternalLinkToTheReviewedItem() {
        var request = new MockHttpServletRequest("POST", "/catalog/admin/reviews/42/edit-and-publish");
        request.setContextPath("/catalog");
        request.setServletPath("/admin/reviews/42/edit-and-publish");
        var response = new ModerationErrors().databaseFailure(
                new DataAccessResourceFailureException("database detail"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatus());
        assertEquals("exception/moderation", response.getViewName());
        assertEquals("/admin/reviews/42", response.getModel().get("nextPath"));
        assertFalse(response.getModel().toString().contains("database detail"));
    }
}
