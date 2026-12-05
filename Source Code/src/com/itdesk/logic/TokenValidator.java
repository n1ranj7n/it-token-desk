package com.itdesk.logic;

import com.itdesk.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the details an employee enters when raising a token, and comment text.
 * Returns a list of error messages; an empty list means the input is valid.
 */
public final class TokenValidator {
    public static final int TITLE_MIN = 5;
    public static final int TITLE_MAX = 100;
    public static final int DESC_MIN = 10;
    public static final int DESC_MAX = 1000;
    public static final int COMMENT_MIN = 1;
    public static final int COMMENT_MAX = 500;

    private TokenValidator() { }

    public static List<String> validate(String title, String description, Category category,
                                        int impact, int urgency) {
        List<String> errors = new ArrayList<>();
        int titleLen = title == null ? 0 : title.trim().length();
        if (titleLen < TITLE_MIN || titleLen > TITLE_MAX) {
            errors.add("Title must be " + TITLE_MIN + " to " + TITLE_MAX + " characters");
        }
        int descLen = description == null ? 0 : description.trim().length();
        if (descLen < DESC_MIN || descLen > DESC_MAX) {
            errors.add("Description must be " + DESC_MIN + " to " + DESC_MAX + " characters");
        }
        if (category == null) {
            errors.add("Select a category");
        }
        if (impact < PriorityCalculator.MIN_LEVEL || impact > PriorityCalculator.MAX_LEVEL) {
            errors.add("Impact must be Low, Medium or High");
        }
        if (urgency < PriorityCalculator.MIN_LEVEL || urgency > PriorityCalculator.MAX_LEVEL) {
            errors.add("Urgency must be Low, Medium or High");
        }
        return errors;
    }

    public static boolean isValidComment(String text) {
        int len = text == null ? 0 : text.trim().length();
        return len >= COMMENT_MIN && len <= COMMENT_MAX;
    }

    public static boolean isValidRating(int rating) {
        return rating >= 1 && rating <= 5;
    }
}
