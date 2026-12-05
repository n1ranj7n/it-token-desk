package com.itdesk.support;

import com.sun.jdi.Bootstrap;
import com.sun.jdi.Location;
import com.sun.jdi.Method;
import com.sun.jdi.ReferenceType;
import com.sun.jdi.ThreadReference;
import com.sun.jdi.VirtualMachine;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.connect.LaunchingConnector;
import com.sun.jdi.event.BreakpointEvent;
import com.sun.jdi.event.ClassPrepareEvent;
import com.sun.jdi.event.Event;
import com.sun.jdi.event.EventSet;
import com.sun.jdi.event.VMDeathEvent;
import com.sun.jdi.event.VMDisconnectEvent;
import com.sun.jdi.request.ClassPrepareRequest;
import com.sun.jdi.request.EventRequestManager;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Measures statement and branch coverage of the white-box target methods while the whole test
 * suite runs. It uses the JDK's own debugger interface (JDI): it launches the tests in a second
 * JVM, puts a breakpoint on every source line of each target method, and records which lines run
 * and which line follows which. A decision ("if"/"for") counts as fully covered when both of its
 * outcomes were observed, i.e. it was followed by at least two different lines.
 *
 * Usage: java -cp build/test-classes:build/classes:lib/* com.itdesk.support.CoverageTracer [report.txt]
 */
public final class CoverageTracer {

    /** class name -> method names to trace. */
    private static final Map<String, String[]> TARGETS = new LinkedHashMap<>();

    static {
        TARGETS.put("com.itdesk.logic.AssignmentEngine", new String[] {"selectTechnician", "isEligible"});
        TARGETS.put("com.itdesk.logic.WorkflowRules", new String[] {"canReopen"});
        TARGETS.put("com.itdesk.service.AuthService", new String[] {"login"});
        TARGETS.put("com.itdesk.logic.PriorityCalculator", new String[] {"computePriority"});
        TARGETS.put("com.itdesk.logic.TokenValidator", new String[] {"validate"});
    }

    private static final Map<String, TreeSet<Integer>> ALL_LINES = new LinkedHashMap<>();
    private static final Map<String, TreeSet<Integer>> HIT = new HashMap<>();
    private static final Map<String, Map<Integer, Set<Integer>>> SUCC = new HashMap<>();
    private static final Map<String, Integer> FIRST_LINE = new HashMap<>();
    private static final Map<String, String> SOURCE = new HashMap<>();
    private static final Map<String, Integer> LAST = new HashMap<>();

    private CoverageTracer() { }

    public static void main(String[] args) throws Exception {
        String out = args.length > 0 ? args[0] : "coverage-report.txt";
        LaunchingConnector lc = Bootstrap.virtualMachineManager().defaultConnector();
        Map<String, Connector.Argument> a = lc.defaultArguments();
        a.get("main").setValue("com.itdesk.support.TestReportRunner build/test-results-traced.csv");
        a.get("options").setValue("-cp " + System.getProperty("java.class.path"));
        VirtualMachine vm = lc.launch(a);
        drain(vm.process().getInputStream());
        drain(vm.process().getErrorStream());

        EventRequestManager erm = vm.eventRequestManager();
        for (String cls : TARGETS.keySet()) {
            ClassPrepareRequest cpr = erm.createClassPrepareRequest();
            cpr.addClassFilter(cls);
            cpr.enable();
        }

        boolean running = true;
        while (running) {
            EventSet set = vm.eventQueue().remove();
            for (Event e : set) {
                if (e instanceof ClassPrepareEvent) {
                    ReferenceType type = ((ClassPrepareEvent) e).referenceType();
                    for (String name : TARGETS.get(type.name())) {
                        for (Method m : type.methodsByName(name)) {
                            String key = type.name().substring(type.name().lastIndexOf('.') + 1) + "." + name;
                            SOURCE.put(key, type.name());
                            TreeSet<Integer> lines = ALL_LINES.computeIfAbsent(key, k -> new TreeSet<>());
                            for (Location loc : m.allLineLocations()) {
                                if (lines.add(loc.lineNumber())) {
                                    erm.createBreakpointRequest(loc).enable();
                                }
                            }
                            FIRST_LINE.put(key, lines.first());
                        }
                    }
                } else if (e instanceof BreakpointEvent) {
                    BreakpointEvent b = (BreakpointEvent) e;
                    record(b.location(), b.thread());
                } else if (e instanceof VMDeathEvent || e instanceof VMDisconnectEvent) {
                    running = false;
                }
            }
            if (running) {
                set.resume();
            }
        }
        report(out);
    }

    private static void record(Location loc, ThreadReference thread) throws Exception {
        String cls = loc.declaringType().name();
        String key = cls.substring(cls.lastIndexOf('.') + 1) + "." + loc.method().name();
        int line = loc.lineNumber();
        String frameKey = thread.uniqueID() + ":" + thread.frameCount() + ":" + key;
        HIT.computeIfAbsent(key, k -> new TreeSet<>()).add(line);
        if (line == FIRST_LINE.get(key)) {
            LAST.put(frameKey, line);          // a new call of the method starts here
            return;
        }
        Integer prev = LAST.get(frameKey);
        if (prev != null) {
            SUCC.computeIfAbsent(key, k -> new HashMap<>()).computeIfAbsent(prev, k -> new TreeSet<>()).add(line);
        }
        LAST.put(frameKey, line);
    }

    private static void report(String out) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("Coverage of white-box target methods (measured with JDI line breakpoints)");
        lines.add("==========================================================================");
        for (Map.Entry<String, TreeSet<Integer>> e : ALL_LINES.entrySet()) {
            String key = e.getKey();
            TreeSet<Integer> all = e.getValue();
            TreeSet<Integer> hit = HIT.getOrDefault(key, new TreeSet<>());
            List<String> src = Files.readAllLines(Paths.get("src", SOURCE.get(key).replace('.', '/') + ".java"),
                    StandardCharsets.UTF_8);
            Map<Integer, Set<Integer>> succ = SUCC.getOrDefault(key, new HashMap<>());
            TreeMap<Integer, String> decisions = new TreeMap<>();
            int decisionsCovered = 0;
            for (int ln : all) {
                String code = src.get(ln - 1).trim();
                boolean isDecision = code.startsWith("if (") || code.startsWith("for (")
                        || code.startsWith("return ") && (code.contains("&&") || code.contains("||"));
                if (isDecision) {
                    int outcomes = succ.getOrDefault(ln, new TreeSet<>()).size();
                    boolean full = code.startsWith("return ") ? hit.contains(ln) : outcomes >= 2;
                    if (full) {
                        decisionsCovered++;
                    }
                    decisions.put(ln, (full ? "both outcomes" : "ONE outcome only") + "  | " + code);
                }
            }
            int covered = 0;
            for (int ln : all) {
                if (hit.contains(ln)) {
                    covered++;
                }
            }
            lines.add("");
            lines.add(key + "()");
            lines.add(String.format("  Statement (line) coverage: %d / %d = %.0f%%", covered, all.size(), 100.0 * covered / all.size()));
            if (!decisions.isEmpty()) {
                lines.add(String.format("  Branch (decision) coverage: %d / %d = %.0f%%", decisionsCovered, decisions.size(),
                        100.0 * decisionsCovered / decisions.size()));
                for (Map.Entry<Integer, String> d : decisions.entrySet()) {
                    lines.add("    line " + d.getKey() + ": " + d.getValue());
                }
            }
            TreeSet<Integer> missed = new TreeSet<>(all);
            missed.removeAll(hit);
            if (!missed.isEmpty()) {
                lines.add("  Lines never executed: " + missed);
            }
        }
        Files.write(Paths.get(out), lines, StandardCharsets.UTF_8);
        for (String l : lines) {
            System.out.println(l);
        }
    }

    private static void drain(InputStream in) {
        Thread t = new Thread(() -> {
            byte[] buf = new byte[4096];
            try {
                while (in.read(buf) >= 0) {
                    // discard the test JVM's console output
                }
            } catch (Exception ignored) {
                // stream closed
            }
        });
        t.setDaemon(true);
        t.start();
    }
}
