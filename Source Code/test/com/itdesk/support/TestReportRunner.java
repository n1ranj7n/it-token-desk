package com.itdesk.support;

import org.junit.runner.Description;
import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs every test class with JUnit 4 and writes test-results.csv:
 * ID, technique, class, method, input, expected, outcome.
 * The outcome column comes from the actual run, nothing is typed in by hand.
 */
public final class TestReportRunner {
    private static final String[] CLASSES = {
        "com.itdesk.blackbox.PriorityCalculatorBlackBoxTest",
        "com.itdesk.blackbox.TokenValidatorBlackBoxTest",
        "com.itdesk.blackbox.WorkflowRulesBlackBoxTest",
        "com.itdesk.blackbox.AuthServiceBlackBoxTest",
        "com.itdesk.blackbox.SlaMonitorBlackBoxTest",
        "com.itdesk.blackbox.ReportAndUserBlackBoxTest",
        "com.itdesk.whitebox.AssignmentEngineWhiteBoxTest",
        "com.itdesk.whitebox.CanReopenWhiteBoxTest",
        "com.itdesk.whitebox.LoginWhiteBoxTest",
        "com.itdesk.whitebox.TokenServiceFlowTest"
    };

    private TestReportRunner() { }

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "test-results.csv";
        Map<String, String> outcome = new LinkedHashMap<>();
        List<Description> order = new ArrayList<>();
        JUnitCore core = new JUnitCore();
        core.addListener(new RunListener() {
            @Override
            public void testStarted(Description d) {
                order.add(d);
                outcome.put(key(d), "PASS");
            }

            @Override
            public void testFailure(Failure f) {
                outcome.put(key(f.getDescription()), "FAIL: " + f.getMessage());
            }
        });
        Class<?>[] classes = new Class<?>[CLASSES.length];
        for (int i = 0; i < CLASSES.length; i++) {
            classes[i] = Class.forName(CLASSES[i]);
        }
        Result result = core.run(classes);

        List<String> lines = new ArrayList<>();
        lines.add("id,technique,class,method,input,expected,outcome");
        for (Description d : order) {
            TestCase tc = d.getAnnotation(TestCase.class);
            String id = tc == null ? "" : tc.id();
            String tech = tc == null ? "" : tc.technique();
            String in = tc == null ? "" : tc.input();
            String exp = tc == null ? "" : tc.expected();
            String cls = d.getTestClass().getSimpleName();
            lines.add(String.join(",", csv(id), csv(tech), csv(cls), csv(d.getMethodName()), csv(in), csv(exp),
                    csv(outcome.get(key(d)))));
        }
        try {
            Files.write(Paths.get(out), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not write " + out + ": " + e.getMessage());
        }
        System.out.println("Tests run: " + result.getRunCount() + ", Passed: "
                + (result.getRunCount() - result.getFailureCount()) + ", Failed: " + result.getFailureCount()
                + ", Time: " + result.getRunTime() + " ms");
        for (Failure f : result.getFailures()) {
            System.out.println("FAILED " + f.getTestHeader() + " -> " + f.getMessage());
        }
        System.out.println("Results written to " + out);
        System.exit(result.wasSuccessful() ? 0 : 1);
    }

    private static String key(Description d) { return d.getClassName() + "#" + d.getMethodName(); }

    private static String csv(String s) {
        if (s == null) {
            return "";
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
