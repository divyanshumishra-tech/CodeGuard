package com.codeguard.backend.analyzer;

public record AnalysisFinding(
        String ruleId,
        Severity severity,
        int line,
        String title,
        String evidence,
        String explanation,
        String recommendation
) {
    public enum Severity {
        INFO,
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }
}

    
