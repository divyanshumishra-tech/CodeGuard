
package com.codeguard.backend.analyzer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class JavaCodeAnalyzerTest {

    private final JavaCodeAnalyzer analyzer = new JavaCodeAnalyzer();

    @Test
    void shouldDetectEmptyStatement() {
        String source = """
                class Example {
                    void run() {
                        ;
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream()
                .anyMatch(finding -> finding.ruleId().equals("JAVA-001")));

        AnalysisFinding finding = findings.stream()
                .filter(item -> item.ruleId().equals("JAVA-001"))
                .findFirst()
                .orElseThrow();

        assertEquals(3, finding.line());
        assertEquals(AnalysisFinding.Severity.LOW, finding.severity());
    }

    @Test
    void shouldDetectSystemOutCall() {
        String source = """
                class Example {
                    void run() {
                        System.out.println("Hello");
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        AnalysisFinding finding = findings.stream()
                .filter(item -> item.ruleId().equals("JAVA-002"))
                .findFirst()
                .orElseThrow();

        assertEquals(3, finding.line());
        assertEquals(AnalysisFinding.Severity.INFO, finding.severity());
    }

    @Test
    void shouldReturnNoFindingsForCleanCode() {
        String source = """
                class Example {
                    int add(int a, int b) {
                        return a + b;
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.isEmpty());
    }

    @Test
    void shouldRejectEmptySource() {
        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.analyze(" "));
    }

    @Test
    void shouldRejectInvalidJavaSource() {
        assertThrows(
                IllegalArgumentException.class,
                () -> analyzer.analyze("class {"));
    }

    @Test
    void shouldDetectSystemErrCall() {
        String source = """
                class Example {
                    void run() {
                        System.err.println("Error");
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream()
                .anyMatch(finding -> finding.ruleId().equals("JAVA-002")));
    }

    @Test
    void shouldReturnMultipleFindings() {
        String source = """
                class Example {
                    void run() {
                        ;
                        System.out.println("Hello");
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertEquals(2, findings.size());
    }

    @Test
    void shouldDetectUnusedLocalVariable() {
        String source = """
                class Example {
                    void run() {
                        int unusedValue = 10;
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        AnalysisFinding finding = findings.stream()
                .filter(item -> item.ruleId().equals("JAVA-003"))
                .findFirst()
                .orElseThrow();

        assertEquals(3, finding.line());
        assertEquals(AnalysisFinding.Severity.LOW, finding.severity());
    }

    @Test
    void shouldNotFlagUsedLocalVariable() {
        String source = """
                class Example {
                    void run() {
                        int total = 10;
                        System.out.println(total);
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream()
                .anyMatch(item -> item.ruleId().equals("JAVA-003")));
    }

    @Test
    void shouldDetectUnusedVariableEvenWhenAnotherMethodUsesTheSameName() {
        String source = """
                class Example {
                    void first() {
                        int count = 10;
                    }

                    void second() {
                        System.out.println(count);
                    }
                }
                """;

        JavaCodeAnalyzer analyzer = new JavaCodeAnalyzer();

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-003")
                && finding.line() == 3
                && finding.evidence().contains("count")));
    }

    @Test
    void shouldDetectHardcodedPassword() {
        String source = """
                class Example {
                    void connect() {
                        String password = "SuperSecret123";
                    }
                }
                """;

        JavaCodeAnalyzer analyzer = new JavaCodeAnalyzer();

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-004")
                && finding.line() == 3));
    }

    @Test
    void shouldNotFlagOrdinaryStringAsHardcodedCredential() {
        String source = """
                class Example {
                    void greet() {
                        String message = "Welcome to CodeGuard";
                    }
                }
                """;

        JavaCodeAnalyzer analyzer = new JavaCodeAnalyzer();

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-004")));
    }

    @Test
    void shouldDetectStatementAfterReturn() {
        String source = """
                class Example {
                    int run() {
                        return 10;
                        System.out.println("Unreachable");
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")
                && finding.title().equals("Unreachable code detected")));
    }

    @Test
    void shouldNotFlagReachableCode() {
        String source = """
                class Example {
                    int run(boolean condition) {
                        if (condition) {
                            return 10;
                        }
                        return 20;
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")));

    }

    @Test
    void shouldDetectStatementAfterThrow() {
        String source = """
                class Example {
                    void run() {
                        throw new IllegalStateException();
                        System.out.println("Unreachable");
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")
                && finding.title().equals("Unreachable code detected")));
    }

    @Test
    void shouldNotFlagStatementAfterConditionalReturn() {
        String source = """
                class Example {
                    int run(boolean condition) {
                        if (condition) {
                            return 10;
                        }
                        int result = 20;
                        return result;
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")));
    }

    @Test
    void shouldDetectUnreachableCodeInsideNestedBlock() {
        String source = """
                class Example {
                    void run() {
                        {
                            return;
                            System.out.println("Unreachable");
                        }
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")
                && finding.title().equals("Unreachable code detected")));
    }

    @Test
    void shouldNotFlagFinallyBlockAfterReturnInTry() {
        String source = """
                class Example {
                    int run() {
                        try {
                            return 10;
                        } finally {
                            System.out.println("Cleanup");
                        }
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")));
    }

   
    @Test
    void shouldDetectStatementAfterBreak() {
        String source = """
                class Example {
                    void run() {
                        while (true) {
                            break;
                            System.out.println("Unreachable");
                        }
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertTrue(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")
                && finding.title().equals("Unreachable code detected")));
    }

    @Test
    void shouldNotFlagReachableStatementAfterConditionalBreak() {
        String source = """
                class Example {
                    void run(boolean condition) {
                        while (true) {
                            if (condition) {
                                break;
                            }
                            System.out.println("Still reachable");
                        }
                    }
                }
                """;

        List<AnalysisFinding> findings = analyzer.analyze(source);

        assertFalse(findings.stream().anyMatch(finding -> finding.ruleId().equals("JAVA-005")
                && finding.evidence().contains("Still reachable")));
    }

    
@Test
void shouldNotFlagReachableStatementAfterConditionalContinue() {
    String source = """
            class Example {
                void run(boolean condition) {
                    while (true) {
                        if (condition) {
                            continue;
                        }
                        System.out.println("Still reachable");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Still reachable")
    ));
}



@Test
void shouldNotFlagReachableCodeAfterSwitchBreak() {
    String source = """
            class Example {
                void run(int value) {
                    switch (value) {
                        case 1:
                            break;
                        default:
                            System.out.println("Default");
                    }
                    System.out.println("After switch");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("After switch")
    ));
}

@Test
void shouldNotFlagReachableCodeAfterInnerLoopBreak() {
    String source = """
            class Example {
                void run() {
                    for (int i = 0; i < 3; i++) {
                        while (true) {
                            break;
                        }
                        System.out.println("After inner loop");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("After inner loop")
    ));
}


@Test
void shouldDetectStatementAfterContinue() {
    String source = """
            class Example {
                void run() {
                    while (true) {
                        continue;
                        System.out.println("Unreachable");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.title().equals("Unreachable code detected")
                    && finding.evidence().contains("Unreachable")
    ));
}


@Test
void shouldNotFlagFinallyStatementAfterReturnInTry() {
    String source = """
            class Example {
                int run() {
                    try {
                        return 1;
                    } finally {
                        System.out.println("Cleanup");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Cleanup")
    ));
}


@Test
void shouldNotFlagCodeAfterConditionalReturnInsideTry() {
    String source = """
            class Example {
                int run(boolean condition) {
                    try {
                        if (condition) {
                            return 1;
                        }
                        System.out.println("Reachable");
                        return 2;
                    } finally {
                        System.out.println("Cleanup");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && (finding.evidence().contains("Reachable")
                    || finding.evidence().contains("Cleanup"))
    ));
}

@Test
void shouldDetectStatementAfterContinueInNestedBlock() {
    String source = """
            class Example {
                void run() {
                    while (true) {
                        {
                            continue;
                            System.out.println("Unreachable");
                        }
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Unreachable")
    ));
}

@Test
void shouldDetectStatementAfterBreakInsideSwitchCase() {
    String source = """
            class Example {
                void run(int value) {
                    switch (value) {
                        case 1:
                            break;
                            System.out.println("Unreachable");
                        default:
                            System.out.println("Default");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Unreachable")
    ));
}

@Test
void shouldNotDuplicateUnreachableFindingInsideSwitchCaseBlock() {
    String source = """
            class Example {
                void run(int value) {
                    switch (value) {
                        case 1: {
                            return;
                            System.out.println("Unreachable");
                        }
                        default:
                            break;
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    long matchingFindings = findings.stream()
            .filter(finding -> finding.ruleId().equals("JAVA-005"))
            .filter(finding ->
                    finding.evidence().contains("Unreachable"))
            .count();

    assertEquals(1, matchingFindings);
}

@Test
void shouldDetectUnreachableCodeInArrowStyleSwitchCase() {
    String source = """
            class Example {
                void run(int value) {
                    switch (value) {
                        case 1 -> {
                            return;
                            System.out.println("Unreachable");
                        }
                        default -> System.out.println("Default");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Unreachable")
    ));
}


@Test
void shouldDetectUnreachableCodeWhenBothIfElseBranchesReturn() {
    String source = """
            class Example {
                int run(boolean condition) {
                    if (condition) {
                        return 1;
                    } else {
                        return 2;
                    }
                    System.out.println("Unreachable after both branches");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains(
                            "Unreachable after both branches")));
}

@Test
void shouldNotFlagCodeAfterBreakInsideInnerLoop() {
    String source = """
            class Example {
                void run() {
                    for (int i = 0; i < 3; i++) {
                        while (true) {
                            break;
                        }
                        System.out.println("Still reachable");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains("Still reachable")));
}



@Test
void shouldDetectUnreachableCodeWhenIfReturnsAndElseThrows() {
    String source = """
            class Example {
                int run(boolean condition) {
                    if (condition) {
                        return 1;
                    } else {
                        throw new IllegalStateException();
                    }
                    System.out.println("Unreachable after conditional");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-005")
                    && finding.evidence().contains(
                            "Unreachable after conditional")));
}

@Test
void shouldDetectMethodCallOnVariableInitializedToNull() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-006")
                    && finding.title().equals("Possible null dereference")
                    && finding.evidence().contains("name.trim()")));
}


@Test
void shouldNotFlagMethodCallAfterVariableIsReassigned() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name = "CodeGuard";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-006")
                    && finding.evidence().contains("name.trim()")));
}


@Test
void shouldDetectStringComparisonUsingDoubleEquals() {
    String source = """
            class Example {
                boolean check(String name) {
                    return name == "CodeGuard";
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-007")
                    && finding.title().equals("Suspicious string comparison")));
}



@Test
void shouldNotFlagNumericEqualityComparison() {
    String source = """
            class Example {
                boolean check(int a, int b) {
                    return a == b;
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-007")));
}



@Test
void shouldDetectFileInputStreamThatIsNotClosed() {
    String source = """
            import java.io.FileInputStream;

            class Example {
                void readFile() throws Exception {
                    FileInputStream input =
                            new FileInputStream("data.txt");
                    input.read();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-008")
                    && finding.title().equals("Resource may not be closed")));
}

@Test
void shouldNotFlagFileInputStreamInsideTryWithResources() {
    String source = """
            import java.io.FileInputStream;

            class Example {
                void readFile() throws Exception {
                    try (FileInputStream input =
                            new FileInputStream("data.txt")) {
                        input.read();
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-008")));
}


@Test
void shouldDetectPossibleNullDereferenceAfterMethodCallAssignment() {
    String source = """
            class Example {
                String findName() {
                    return null;
                }

                void run() {
                    String name = findName();
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-009")
                    && finding.title().equals("Possible null dereference")));
}
@Test
void shouldNotFlagNullDereferenceWhenMethodReturnsNonNullValue() {
    String source = """
            class Example {
                String findName() {
                    return "Krishna";
                }

                void run() {
                    String name = findName();
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-009")));
}

@Test
void shouldDetectStringComparisonBetweenTwoVariables() {
    String source = """
            class Example {
                void check(String first, String second) {
                    if (first == second) {
                        System.out.println("Same");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-010")));
}

@Test
void shouldNotFlagNumericComparisonAsStringComparison() {
    String source = """
            class Example {
                void check(int first, int second) {
                    if (first == second) {
                        System.out.println("Same");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-010")));
}
@Test
void shouldDetectStringComparisonBetweenLocalVariables() {
    String source = """
            class Example {
                void check() {
                    String first = "hello";
                    String second = new String("hello");

                    if (first == second) {
                        System.out.println("Same");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(findings.stream().anyMatch(finding ->
            finding.ruleId().equals("JAVA-010")));
}
@Test
void shouldReportStringReferenceComparisonOnlyOnce() {
    String source = """
            class Example {
                boolean check(String name) {
                    return name == "CodeGuard";
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    long matchingFindings = findings.stream()
            .filter(finding ->
                    finding.ruleId().equals("JAVA-007")
                            || finding.ruleId().equals("JAVA-010"))
            .filter(finding ->
                    finding.evidence().equals("name == \"CodeGuard\""))
            .count();

    assertEquals(
            1,
            matchingFindings,
            "A single String comparison should produce exactly one finding"
    );
}


@Test
void shouldReportStringLiteralComparisonOnlyAsJava007() {
    String source = """
            class Example {
                boolean check(String name) {
                    return name == "CodeGuard";
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    long java007Count = findings.stream()
            .filter(f -> f.ruleId().equals("JAVA-007"))
            .filter(f -> f.evidence().equals("name == \"CodeGuard\""))
            .count();

    long java010Count = findings.stream()
            .filter(f -> f.ruleId().equals("JAVA-010"))
            .filter(f -> f.evidence().equals("name == \"CodeGuard\""))
            .count();

    assertEquals(1, java007Count);
    assertEquals(0, java010Count);
}

@Test
void shouldReportStringVariableComparisonOnlyAsJava010() {
    String source = """
            class Example {
                boolean check(String first, String second) {
                    return first == second;
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    long java007Count = findings.stream()
            .filter(f -> f.ruleId().equals("JAVA-007"))
            .filter(f -> f.evidence().equals("first == second"))
            .count();

    long java010Count = findings.stream()
            .filter(f -> f.ruleId().equals("JAVA-010"))
            .filter(f -> f.evidence().equals("first == second"))
            .count();

    assertEquals(0, java007Count);
    assertEquals(1, java010Count);
}




@Test
void shouldNotFlagNumericComparisonBetweenLocalVariablesAsStringComparison() {
    String source = """
            class Example {
                void check() {
                    int first = 10;
                    int second = 20;
                    if (first == second) {
                        System.out.println("Same");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

   assertTrue(
        findings.stream()
                .noneMatch(finding -> finding.ruleId().equals("JAVA-010"))
);
}


@Test
void shouldDetectUnusedVariableWhenAnotherVariableHasSameNameInNestedScope() {
    String source = """
            class Example {
                void check() {
                    int value = 10;
                    {
                        int value2 = 20;
                        System.out.println(value2);
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("value = 10"))
    );
}




@Test
void shouldDetectUnusedVariableIndependentlyOfSameNameInAnotherMethod() {
    String source = """
            class Example {
                void first() {
                    int value = 10;
                }

                void second() {
                    int value = 20;
                    System.out.println(value);
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.line() == 3)
    );
}


@Test
void shouldNotCountReferenceBeforeDeclarationAsVariableUsage() {
    String source = """
            class Example {
                void check() {
                    System.out.println("value");
                    int value = 10;
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.line() == 4)
    );
}

@Test
void shouldDetectUnusedVariableInMultiVariableDeclaration() {
    String source = """
            class Example {
                void check() {
                    int used = 10, unused = 20;
                    System.out.println(used);
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("unused = 20"))
    );
}

@Test
void shouldDetectUnusedVariableWhenOnlyAnotherVariableWithSameNameIsUsed() {
    String source = """
            class Example {
                void check(boolean condition) {
                    int value = 10;
                    if (condition) {
                        System.out.println("value");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.line() == 3)
    );
}

@Test
void shouldDetectUnusedVariableWhenOnlyItsInitializerUsesSameName() {
    String source = """
            class Example {
                void check() {
                    int value = 10;
                    int result = value + 5;
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("result ="))
    );
}

@Test
void shouldNotFlagCodeAfterConditionalReturnInsideNestedBlock() {
    String source = """
            class Example {
                void check(boolean condition) {
                    {
                        if (condition) {
                            return;
                        }
                        System.out.println("Still reachable");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .noneMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Still reachable"))
    );
}


@Test
void shouldNotFlagReachableCodeAfterNestedBlockInsideLoop() {
    String source = """
            class Example {
                void check(boolean condition, boolean stopEarly) {
                    while (condition) {
                        {
                            if (stopEarly) {
                                break;
                            }
                        }
                        System.out.println("Reachable after nested block");
                        break;
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .noneMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("Reachable after nested block"))
    );
}

@Test
void shouldNotFlagCodeAfterIfElseWhenOneBranchCanContinue() {
    String source = """
            class Example {
                void run(boolean condition) {
                    if (condition) {
                        throw new IllegalStateException();
                    } else {
                        System.out.println("Continue");
                    }

                    System.out.println("Still reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .noneMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("Still reachable"))
    );
}
@Test
void shouldDetectNullDereferenceBeforeVariableIsReassigned() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name.trim();
                    name = "CodeGuard";
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()"))
    );
}

@Test
void shouldNotFlagNullDereferenceForDifferentShadowedVariable() {
    String source = """
            class Example {
                void run() {
                    String name = "CodeGuard";
                    {
                        String name2 = null;
                        name2 = "Safe";
                        name2.trim();
                    }
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()"))
    );
}

@Test
void shouldNotFlagNullVariableFromAnotherMethod() {
    String source = """
            class Example {
                void first() {
                    String name = null;
                }

                void second() {
                    String name = "CodeGuard";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()"))
    );
}
@Test
void shouldNotCountReferenceToDifferentVariableAsUsage() {
    String source = """
            class Example {
                void check() {
                    int value = 10;
                    {
                        int other = 20;
                        System.out.println(other);
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("value = 10"))
    );
}


@Test
void shouldDetectUnusedVariableWhenLocalClassHasFieldWithSameName() {
    String source = """
            class Example {
                void check() {
                    int value = 10;

                    class Inner {
                        int value = 20;

                        void show() {
                            System.out.println(value);
                        }
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("value = 10")),
            "The outer local variable should be reported as unused"
    );
}
@Test
void shouldDetectUnreachableCodeAfterTryFinallyThatAlwaysThrows() {
    String source = """
            class Example {
                void run() {
                    try {
                        System.out.println("Try");
                    } finally {
                        throw new IllegalStateException();
                    }

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Unreachable")),
            "Code after a try-finally that always throws should be reported"
    );
}

@Test
void shouldNotFlagReachableCodeAfterTryFinallyThatCompletesNormally() {
    String source = """
            class Example {
                void run() {
                    try {
                        System.out.println("Try");
                    } finally {
                        System.out.println("Cleanup");
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable")),
            "Code after a normally completing try-finally should remain reachable"
    );
}


@Test
void shouldNotFlagReachableCodeAfterTryCatchFinally() {
    String source = """
            class Example {
                void run() {
                    try {
                        throw new IllegalStateException();
                    } catch (IllegalStateException exception) {
                        System.out.println("Caught");
                    } finally {
                        System.out.println("Cleanup");
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable")),
            "Code after a normally completing try-catch-finally should remain reachable"
    );
}


@Test
void shouldNotFlagReachableCodeWhenTryReturnsButCatchCompletesNormally() {
    String source = """
            class Example {
                void run(boolean condition) {
                    try {
                        if (condition) {
                            return;
                        }
                        throw new IllegalStateException();
                    } catch (IllegalStateException exception) {
                        System.out.println("Caught");
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable")),
            "Code after a try-catch with a normally completing catch should remain reachable"
    );
}

@Test
void shouldNotFlagNullDereferenceWhenVariableIsInitializedInDifferentMethod() {
    String source = """
            class Example {
                void first() {
                    String name = null;
                }

                void second() {
                    String name = "CodeGuard";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A non-null variable in another method should not be flagged"
    );
}

@Test
void shouldDetectPossibleNullDereferenceWhenReassignmentIsConditional() {
    String source = """
            class Example {
                void run(boolean condition) {
                    String name = null;

                    if (condition) {
                        name = "CodeGuard";
                    }

                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable that may remain null after conditional reassignment should be flagged"
    );
}

@Test
void shouldDetectPossibleNullDereferenceWhenReassignmentIsConditionalOnLoop() {
    String source = """
            class Example {
                void run(boolean condition) {
                    String name = null;

                    while (condition) {
                        name = "CodeGuard";
                    }

                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable may remain null when reassignment occurs only inside a loop"
    );
}


@Test
void shouldDetectPossibleNullDereferenceWhenReassignmentIsConditionalOnSwitch() {
    String source = """
            class Example {
                void run(int choice) {
                    String name = null;

                    switch (choice) {
                        case 1:
                            name = "CodeGuard";
                            break;
                        default:
                            break;
                    }

                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable may remain null when reassignment occurs in only one switch branch"
    );
}

@Test
void shouldNotFlagNullDereferenceAfterUnconditionalReassignment() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name = "CodeGuard";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable reassigned to a non-null value before the method call should not be flagged"
    );
}

@Test
void shouldNotFlagNullDereferenceAfterReassignmentInsideSameBranch() {
    String source = """
            class Example {
                void run(boolean condition) {
                    String name = null;

                    if (condition) {
                        name = "CodeGuard";
                        name.trim();
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable reassigned before the method call in the same branch should not be flagged"
    );
}

@Test
void shouldNotFlagNullDereferenceAfterReassignmentInNestedIfBranch() {
    String source = """
            class Example {
                void run(boolean outer, boolean inner) {
                    String name = null;

                    if (outer) {
                        if (inner) {
                            name = "CodeGuard";
                            name.trim();
                        }
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable reassigned before the method call in nested branches should not be flagged"
    );
}

@Test
void shouldDetectNullDereferenceAfterConditionalNestedReassignment() {
    String source = """
            class Example {
                void run(boolean outer, boolean inner) {
                    String name = null;

                    if (outer) {
                        if (inner) {
                            name = "CodeGuard";
                        }
                    }

                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable may remain null when reassignment occurs only in nested conditional branches"
    );
}

@Test
void shouldNotFlagNullDereferenceAfterReassignmentInElseBranch() {
    String source = """
            class Example {
                void run(boolean condition) {
                    String name = null;

                    if (condition) {
                        System.out.println("Unchanged");
                    } else {
                        name = "CodeGuard";
                        name.trim();
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A variable reassigned before the method call in the same else branch should not be flagged"
    );
}


@Test
void shouldDetectNullDereferenceWhenOnlyElseBranchReassigns() {
    String source = """
            class Example {
                void run(boolean condition) {
                    String name = null;

                    if (condition) {
                        System.out.println("Unchanged");
                    } else {
                        name = "CodeGuard";
                    }

                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "The variable may remain null when only the else branch reassigns it"
    );
}

@Test
void shouldDetectNullDereferenceWhenReassignmentOccursAfterCallOnSameLine() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name.trim(); name = "CodeGuard";
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "A reassignment after the method call must not suppress the null-dereference warning"
    );
}

@Test
void shouldNotLetFieldAssignmentSuppressLocalNullDereference() {
    String source = """
            class Example {
                String name;

                void run() {
                    String name = null;
                    this.name = "CodeGuard";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "Assigning to a field with the same name must not suppress the local variable warning"
    );
}

@Test
void shouldNotLetDifferentVariableAssignmentSuppressNullDereference() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    String other = "CodeGuard";
                    other = "Updated";
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "Reassigning a different local variable must not suppress the null-dereference warning"
    );
}

@Test
void shouldDetectNullDereferenceAfterReassignmentToNull() {
    String source = """
            class Example {
                void run() {
                    String name = null;
                    name = null;
                    name.trim();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-006")
                                    && finding.evidence().contains("name.trim()")),
            "Reassigning null must not suppress the null-dereference warning"
    );
}

@Test
void shouldDetectUnusedOuterVariableWhenLambdaUsesSameNamedParameter() {
    String source = """
            import java.util.function.Function;

            class Example {
                void run() {
                    int value = 10;

                    Function<Integer, Integer> mapper =
                            valueFromLambda -> valueFromLambda + 1;

                    System.out.println(mapper.apply(2));
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("value = 10")),
            "The unused outer variable should be reported when another variable is used instead"
    );
}

@Test
void shouldDetectUnusedOuterVariableWhenLocalClassUsesSameNamedField() {
    String source = """
            class Example {
                void run() {
                    int value = 10;

                    class Inner {
                        int value = 20;

                        void show() {
                            System.out.println(value);
                        }
                    }

                    new Inner().show();
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-003")
                                    && finding.evidence().contains("value = 10")),
            "The unused outer variable should be reported when a local class uses its own same-named field"
    );
}

@Test
void shouldDetectUnreachableCodeAfterInfiniteWhileLoop() {
    String source = """
            class Example {
                void run() {
                    while (true) {
                        System.out.println("Loop");
                    }

                    System.out.println("Unreachable after loop");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("Unreachable after loop"))
    );
}
@Test
void shouldNotDetectUnreachableCodeAfterWhileLoopWithBreak() {
    String source = """
            class Example {
                void run() {
                    while (true) {
                        break;
                    }
                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}

@Test
void shouldNotTreatNestedLoopBreakAsExitFromOuterInfiniteLoop() {
    String source = """
            class Example {
                void run() {
                    while (true) {
                        while (true) {
                            break;
                        }
                    }
                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Unreachable"))
    );
}
@Test
void shouldNotTreatSwitchBreakAsExitFromOuterInfiniteLoop() {
    String source = """
            class Example {
                void run(int value) {
                    while (true) {
                        switch (value) {
                            case 1:
                                break;
                            default:
                                break;
                        }
                    }
                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Unreachable"))
    );
}



@Test
void shouldNotDetectUnreachableCodeAfterFalseWhileLoop() {
    String source = """
            class Example {
                void run() {
                    while (false) {
                        System.out.println("Never executed");
                    }
                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}

@Test
void shouldNotDetectUnreachableCodeAfterLabeledBreakExitsInfiniteLoop() {
    String source = """
            class Example {
                void run() {
                    outer:
                    while (true) {
                        while (true) {
                            break outer;
                        }
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldDetectUnreachableCodeAfterInfiniteDoWhileLoop() {
    String source = """
            class Example {
                void run() {
                    do {
                        System.out.println("Loop");
                    } while (true);

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Unreachable"))
    );
}

@Test
void shouldDetectUnreachableCodeAfterInfiniteForLoop() {
    String source = """
            class Example {
                void run() {
                    for (;;) {
                        System.out.println("Loop");
                    }

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Unreachable"))
    );
}

@Test
void shouldNotDetectUnreachableCodeAfterConditionalForLoop() {
    String source = """
            class Example {
                void run(int count) {
                    for (; count > 0; count--) {
                        System.out.println("Loop");
                    }
                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldNotDetectUnreachableCodeAfterConditionalDoWhileLoop() {
    String source = """
            class Example {
                void run(boolean condition) {
                    do {
                        System.out.println("Loop");
                    } while (condition);

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}


@Test
void shouldNotDetectUnreachableCodeAfterConditionalWhileLoop() {
    String source = """
            class Example {
                void run(boolean condition) {
                    while (condition) {
                        System.out.println("Loop");
                    }
                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}



@Test
void shouldNotDetectUnreachableCodeAfterInfiniteWhileWithConditionalBreak() {
    String source = """
            class Example {
                void run(boolean shouldExit) {
                    while (true) {
                        if (shouldExit) {
                            break;
                        }
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldNotDetectUnreachableCodeAfterInfiniteDoWhileWithConditionalBreak() {
    String source = """
            class Example {
                void run(boolean shouldExit) {
                    do {
                        if (shouldExit) {
                            break;
                        }
                    } while (true);

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldNotDetectUnreachableCodeAfterInfiniteForWithConditionalBreak() {
    String source = """
            class Example {
                void run(boolean shouldExit) {
                    for (;;) {
                        if (shouldExit) {
                            break;
                        }
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldNotDetectUnreachableCodeAfterLabeledBreakFromNestedLoop() {
    String source = """
            class Example {
                void run(boolean shouldExit) {
                    outer:
                    while (true) {
                        while (true) {
                            if (shouldExit) {
                                break outer;
                            }
                        }
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}
@Test
void shouldNotTreatBreakFromDifferentLabelAsExitFromCurrentLoop() {
    String source = """
            class Example {
                void run(boolean condition) {
                    outer: {
                        while (true) {
                            if (condition) {
                                break outer;
                            }
                        }
                    }

                    System.out.println("Reachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertFalse(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence().contains("Reachable"))
    );
}

@Test
void shouldNotTreatBreakToNestedLabelAsExitFromInfiniteLoop() {
    String source = """
            class Example {
                void run(boolean condition) {
                    while (true) {
                        inner: {
                            if (condition) {
                                break inner;
                            }
                        }
                    }

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("System.out.println")
                    ),
            "Code after the infinite loop should be reported as unreachable"
    );
}


@Test
void shouldDetectUnreachableCodeAfterTryFinallyThatAlwaysReturns() {
    String source = """
            class Example {
                void run() {
                    try {
                        System.out.println("Try");
                    } finally {
                        return;
                    }

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("Unreachable")),
            "Code after a try-finally that always returns should be reported"
    );
}

@Test
void shouldDetectUnreachableCodeWhenTryAndCatchBothReturn() {
    String source = """
            class Example {
                void run(boolean condition) {
                    try {
                        if (condition) {
                            return;
                        }
                        return;
                    } catch (RuntimeException exception) {
                        return;
                    }

                    System.out.println("Unreachable");
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertTrue(
            findings.stream()
                    .anyMatch(finding ->
                            finding.ruleId().equals("JAVA-005")
                                    && finding.evidence()
                                            .contains("Unreachable")),
            "Code after a try-catch whose paths all return should be reported"
    );
}

@Test
void shouldNotFlagComparisonBetweenStringAndIntegerAsJava010() {
    String source = """
            class Example {
                void check() {
                    String value = "hello";
                    Integer value2 = 10;

                    if (value == value2) {
                        System.out.println("Equal");
                    }
                }
            }
            """;

    List<AnalysisFinding> findings = analyzer.analyze(source);

    assertEquals(
            0,
            findings.stream()
                    .filter(finding -> finding.ruleId().equals("JAVA-010"))
                    .count()
    );
}


}
