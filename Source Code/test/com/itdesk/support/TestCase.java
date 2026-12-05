package com.itdesk.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes a test the way the test case tables in the documentation do.
 * TestReportRunner reads these annotations and writes them, with the real pass/fail
 * outcome, to test-results.csv.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface TestCase {
    String id();

    String technique();

    String input();

    String expected();
}
