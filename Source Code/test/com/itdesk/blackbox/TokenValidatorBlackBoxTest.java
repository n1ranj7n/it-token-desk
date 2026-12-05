package com.itdesk.blackbox;

import com.itdesk.logic.TokenValidator;
import com.itdesk.model.Category;
import com.itdesk.support.TestCase;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import java.util.List;

import static com.itdesk.support.Fixtures.repeat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Black-box boundary value tests for token input validation.
 * Title: valid 5..100 characters. Description: valid 10..1000. Rating: valid 1..5.
 */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class TokenValidatorBlackBoxTest {
    private static final String GOOD_TITLE = "Laptop will not start";
    private static final String GOOD_DESC = "The laptop shows a black screen after the update.";

    private static List<String> errorsFor(String title, String desc) {
        return TokenValidator.validate(title, desc, Category.HARDWARE, 2, 2);
    }

    @Test
    @TestCase(id = "BB-16", technique = "Boundary value (title min-1)", input = "title of 4 characters", expected = "Rejected: title length error")
    public void bb16_title4Rejected() {
        assertEquals(1, errorsFor(repeat('a', 4), GOOD_DESC).size());
    }

    @Test
    @TestCase(id = "BB-17", technique = "Boundary value (title min)", input = "title of 5 characters", expected = "Accepted")
    public void bb17_title5Accepted() {
        assertTrue(errorsFor(repeat('a', 5), GOOD_DESC).isEmpty());
    }

    @Test
    @TestCase(id = "BB-18", technique = "Boundary value (title max)", input = "title of 100 characters", expected = "Accepted")
    public void bb18_title100Accepted() {
        assertTrue(errorsFor(repeat('a', 100), GOOD_DESC).isEmpty());
    }

    @Test
    @TestCase(id = "BB-19", technique = "Boundary value (title max+1)", input = "title of 101 characters", expected = "Rejected: title length error")
    public void bb19_title101Rejected() {
        assertEquals(1, errorsFor(repeat('a', 101), GOOD_DESC).size());
    }

    @Test
    @TestCase(id = "BB-20", technique = "Boundary value (description min-1)", input = "description of 9 characters", expected = "Rejected: description length error")
    public void bb20_desc9Rejected() {
        assertEquals(1, errorsFor(GOOD_TITLE, repeat('d', 9)).size());
    }

    @Test
    @TestCase(id = "BB-21", technique = "Boundary value (description min)", input = "description of 10 characters", expected = "Accepted")
    public void bb21_desc10Accepted() {
        assertTrue(errorsFor(GOOD_TITLE, repeat('d', 10)).isEmpty());
    }

    @Test
    @TestCase(id = "BB-22", technique = "Boundary value (description max)", input = "description of 1000 characters", expected = "Accepted")
    public void bb22_desc1000Accepted() {
        assertTrue(errorsFor(GOOD_TITLE, repeat('d', 1000)).isEmpty());
    }

    @Test
    @TestCase(id = "BB-23", technique = "Boundary value (description max+1)", input = "description of 1001 characters", expected = "Rejected: description length error")
    public void bb23_desc1001Rejected() {
        assertEquals(1, errorsFor(GOOD_TITLE, repeat('d', 1001)).size());
    }

    @Test
    @TestCase(id = "BB-24", technique = "Equivalence class (invalid category)", input = "category not selected (null)", expected = "Rejected: select a category")
    public void bb24_missingCategoryRejected() {
        List<String> e = TokenValidator.validate(GOOD_TITLE, GOOD_DESC, null, 2, 2);
        assertEquals(1, e.size());
        assertTrue(e.get(0).contains("category"));
    }

    @Test
    @TestCase(id = "BB-25", technique = "Equivalence class (blank input)", input = "title of 8 spaces", expected = "Rejected: spaces are trimmed, length 0")
    public void bb25_blankTitleRejected() {
        assertEquals(1, errorsFor("        ", GOOD_DESC).size());
    }

    @Test
    @TestCase(id = "BB-26", technique = "Equivalence class (all invalid)", input = "empty title, empty description, no category, impact 0, urgency 5",
            expected = "Rejected with 5 errors")
    public void bb26_everythingInvalid() {
        assertEquals(5, TokenValidator.validate("", "", null, 0, 5).size());
    }

    @Test
    @TestCase(id = "BB-27", technique = "Boundary value (rating)", input = "rating 0, 1, 5, 6", expected = "invalid, valid, valid, invalid")
    public void bb27_ratingBoundaries() {
        assertFalse(TokenValidator.isValidRating(0));
        assertTrue(TokenValidator.isValidRating(1));
        assertTrue(TokenValidator.isValidRating(5));
        assertFalse(TokenValidator.isValidRating(6));
    }

    @Test
    @TestCase(id = "BB-28", technique = "Boundary value (comment length)", input = "comment of 0, 1, 500, 501 characters",
            expected = "invalid, valid, valid, invalid")
    public void bb28_commentBoundaries() {
        assertFalse(TokenValidator.isValidComment(""));
        assertTrue(TokenValidator.isValidComment("x"));
        assertTrue(TokenValidator.isValidComment(repeat('c', 500)));
        assertFalse(TokenValidator.isValidComment(repeat('c', 501)));
    }
}
