package com.lhy.wcwt.gametest.client;

import java.util.HashMap;
import java.util.Map;

/** Counts GPU draw calls, which dominate the cost of a GUI made of many small pieces. */
public final class DrawCalls {
    private static long total;
    private static Map<String, Integer> trace;

    private DrawCalls() {
    }

    public static void count() {
        total++;
        if (trace != null) {
            trace.merge(describe(), 1, Integer::sum);
        }
    }

    static long total() {
        return total;
    }

    static void startTrace() {
        trace = new HashMap<>();
    }

    static Map<String, Integer> stopTrace() {
        var result = trace;
        trace = null;
        return result;
    }

    /** The innermost mod frames, from the outside in. */
    private static String describe() {
        return StackWalker.getInstance().walk(frames -> {
            var names = frames
                    .filter(frame -> frame.getClassName().startsWith("com.lhy.wcwt.") && !frame.getClassName().contains("gametest")
                            || frame.getClassName().startsWith("appeng.") || frame.getClassName().startsWith("de.mari"))
                    .limit(4)
                    .map(frame -> frame.getClassName().substring(frame.getClassName().lastIndexOf('.') + 1) + "."
                            + frame.getMethodName() + ":" + frame.getLineNumber())
                    .toList();
            return names.isEmpty() ? "vanilla" : String.join(" < ", names);
        });
    }
}
