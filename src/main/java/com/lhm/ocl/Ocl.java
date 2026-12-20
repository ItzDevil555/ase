package com.lhm.ocl;

/** Runtime guards for the OCL invariants, pre-conditions and post-conditions. */
public final class Ocl {

    private Ocl() {
    }

    public static class Violation extends RuntimeException {
        private final String rule;

        public Violation(String kind, String rule, String message) {
            super(kind + " " + rule + ": " + message);
            this.rule = rule;
        }

        public String getRule() {
            return rule;
        }
    }

    public static final class InvariantViolation extends Violation {
        public InvariantViolation(String rule, String message) {
            super("inv", rule, message);
        }
    }

    public static final class PreconditionViolation extends Violation {
        public PreconditionViolation(String rule, String message) {
            super("pre", rule, message);
        }
    }

    public static final class PostconditionViolation extends Violation {
        public PostconditionViolation(String rule, String message) {
            super("post", rule, message);
        }
    }

    public static void inv(boolean condition, String rule, String message) {
        if (!condition) {
            throw new InvariantViolation(rule, message);
        }
    }

    public static void pre(boolean condition, String rule, String message) {
        if (!condition) {
            throw new PreconditionViolation(rule, message);
        }
    }

    public static void post(boolean condition, String rule, String message) {
        if (!condition) {
            throw new PostconditionViolation(rule, message);
        }
    }
}
