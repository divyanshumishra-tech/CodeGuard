
package com.codeguard.backend.analyzer;

import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import java.util.Optional;


import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.BreakStmt;
import com.github.javaparser.ast.stmt.ContinueStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.EmptyStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.stmt.LabeledStmt;


import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public class JavaCodeAnalyzer {

        private final JavaParser parser;

        public JavaCodeAnalyzer() {
                ParserConfiguration configuration = new ParserConfiguration()
                                .setLanguageLevel(
                                                ParserConfiguration.LanguageLevel.JAVA_21);

                this.parser = new JavaParser(configuration);
        }

        public List<AnalysisFinding> analyze(String sourceCode) {

                if (sourceCode == null || sourceCode.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Source code must not be empty.");
                }

                ParseResult<CompilationUnit> parseResult = parser.parse(sourceCode);

                if (parseResult.getResult().isEmpty()
                                || !parseResult.getProblems().isEmpty()) {

                        Problem problem = parseResult.getProblems().stream()
                                        .findFirst()
                                        .orElse(null);

                        int line = 1;
                        String message = "The submitted code contains invalid Java syntax.";

                        if (problem != null) {
                                line = problem.getLocation()
                                                .map(location -> location.getBegin().getRange()
                                                                .map(range -> range.begin.line)
                                                                .orElse(1))
                                                .orElse(1);

                                String parserMessage = problem.getMessage().toLowerCase(Locale.ROOT);

                                if (parserMessage.contains("expected")
                                                && (parserMessage.contains("\";\"")
                                                                || parserMessage.contains("';'"))) {

                                        message = "A semicolon (;) may be missing or misplaced.";
                                } else {
                                        message = "Please check the Java syntax near this line.";
                                }
                        }

                        throw new IllegalArgumentException(
                                        "Java syntax error on line "
                                                        + line + ": " + message);
                }

                CompilationUnit compilationUnit = parseResult.getResult().orElseThrow();

                List<AnalysisFinding> findings = new ArrayList<>();

                // JAVA-001: Detect empty statements.
                compilationUnit.findAll(EmptyStmt.class)
                                .forEach(statement -> {

                                        int line = statement.getBegin()
                                                        .map(position -> position.line)
                                                        .orElse(1);

                                        findings.add(new AnalysisFinding(
                                                        "JAVA-001",
                                                        AnalysisFinding.Severity.LOW,
                                                        line,
                                                        "Empty statement detected",
                                                        statement.toString(),
                                                        "An empty statement performs no operation and may indicate an accidental semicolon.",
                                                        "Check whether the empty statement is intentional and remove it if unnecessary."));
                                });

                // JAVA-002: Detect direct System.out and System.err calls.
                compilationUnit.findAll(MethodCallExpr.class)
                                .forEach(call -> {

                                        String scope = call.getScope()
                                                        .map(Object::toString)
                                                        .orElse("");

                                        if (scope.equals("System.out")
                                                        || scope.equals("System.err")) {

                                                int line = call.getBegin()
                                                                .map(position -> position.line)
                                                                .orElse(1);

                                                findings.add(new AnalysisFinding(
                                                                "JAVA-002",
                                                                AnalysisFinding.Severity.INFO,
                                                                line,
                                                                "Direct console output detected",
                                                                call.toString(),
                                                                "Direct console output may be unsuitable for production applications where structured logging is expected.",
                                                                "Consider using an appropriate logging framework when this code runs in a production application."));
                                        }
                                });

                // JAVA-003: Heuristic for potentially unused local variables.
                compilationUnit.findAll(VariableDeclarator.class)
                                .forEach(variable -> {

                                        boolean isLocalVariable = variable
                                                        .getParentNode()
                                                        .map(parent -> parent instanceof VariableDeclarationExpr)
                                                        .orElse(false);

                                        if (!isLocalVariable) {
                                                return;
                                        }

                                        String variableName = variable.getNameAsString();

                                        Optional<Node> scope = findVariableScope(variable);

                                        if (scope.isEmpty()) {
                                                return;
                                        }

                                        
                                        long references = scope.get()
                                                .findAll(NameExpr.class)
                                                .stream()
                                                .filter(nameExpr -> nameExpr.getNameAsString()
                                                        .equals(variableName))
                                                .filter(nameExpr -> !nameExpr.isDescendantOf(variable))
                                                .filter(nameExpr -> !isShadowedByField(nameExpr, variable))
                                                .filter(nameExpr -> nameExpr.getBegin().isPresent()
                                                        && variable.getBegin().isPresent()
                                                        && nameExpr.getBegin().get().line
                                                                >= variable.getBegin().get().line)
                                                .count();


                                        if (references == 0) {

                                                int line = variable.getBegin()
                                                                .map(position -> position.line)
                                                                .orElse(1);

                                                findings.add(new AnalysisFinding(
                                                                "JAVA-003",
                                                                AnalysisFinding.Severity.LOW,
                                                                line,
                                                                "Potentially unused local variable",
                                                                variable.toString(),
                                                                "No matching name reference was found within the selected executable scope. This heuristic may not resolve shadowed variables correctly.",
                                                                "Remove the variable if it is unnecessary, or use it if the declaration is intentional."));
                                        }
                                });

                // JAVA-004: Detect possible hardcoded credentials.
                Set<String> credentialKeywords = Set.of(
                                "password",
                                "passwd",
                                "secret",
                                "apikey",
                                "accesskey",
                                "accesstoken",
                                "clientsecret");

                compilationUnit.findAll(VariableDeclarator.class)
                                .forEach(variable -> {

                                        String variableName = variable.getNameAsString()
                                                        .toLowerCase(Locale.ROOT)
                                                        .replace("_", "")
                                                        .replace("-", "");

                                        boolean looksLikeCredential = credentialKeywords.stream()
                                                        .anyMatch(variableName::contains);

                                        if (!looksLikeCredential) {
                                                return;
                                        }

                                        Expression initializer = variable.getInitializer()
                                                        .orElse(null);

                                        if (!(initializer instanceof StringLiteralExpr)) {
                                                return;
                                        }

                                        String value = ((StringLiteralExpr) initializer).asString();

                                        if (value.isBlank()
                                                        || value.equalsIgnoreCase("change_me")
                                                        || value.equalsIgnoreCase("your_api_key")
                                                        || value.equalsIgnoreCase("placeholder")) {
                                                return;
                                        }

                                        int line = variable.getBegin()
                                                        .map(position -> position.line)
                                                        .orElse(1);

                                        findings.add(new AnalysisFinding(
                                                        "JAVA-004",
                                                        AnalysisFinding.Severity.HIGH,
                                                        line,
                                                        "Possible hardcoded credential",
                                                        variable.getNameAsString() + " = \"[REDACTED]\"",
                                                        "A string literal is assigned to a variable whose name suggests a credential. This may expose a secret in source code.",
                                                        "Load credentials from environment variables or a dedicated secrets manager instead of hardcoding them."));
                                });

                // JAVA-005: Detect unreachable statements inside blocks.
                compilationUnit.findAll(BlockStmt.class)
                                .forEach(block -> detectUnreachableStatements(
                                                block.getStatements(), findings));

                // JAVA-005: Detect unreachable statements in traditional switch cases.
                compilationUnit.findAll(SwitchStmt.class)
                                .forEach(switchStmt -> {
                                        for (SwitchEntry entry : switchStmt.getEntries()) {
                                                if (entry.isSwitchStatementEntry()) {
                                                        detectUnreachableStatements(
                                                                        entry.getStatements(), findings);
                                                }
                                        }
                                });

               
                // JAVA-006: Detect method calls on variables initialized to null.
                compilationUnit.findAll(MethodCallExpr.class)
                        .forEach(call -> {
                            if (call.getScope().isEmpty()
                                    || !(call.getScope().get() instanceof NameExpr nameExpr)) {
                                return;
                            }

                            String variableName = nameExpr.getNameAsString();

                            Optional<MethodDeclaration> enclosingMethod =
                                    call.findAncestor(MethodDeclaration.class);

                            if (enclosingMethod.isEmpty()) {
                                return;
                            }

                            int callLine = call.getBegin()
                                    .map(position -> position.line)
                                    .orElse(1);

                            boolean initializedToNullWithoutReassignment =
                                    enclosingMethod.get()
                                            .findAll(VariableDeclarator.class)
                                            .stream()
                                            .filter(variable ->
                                                    variable.getNameAsString()
                                                            .equals(variableName))
                                            .filter(variable ->
                                                    variable.getInitializer()
                                                            .filter(NullLiteralExpr.class::isInstance)
                                                            .isPresent())
                                            .filter(variable ->
                                                    variable.getBegin()
                                                            .map(position ->
                                                                    position.line < callLine)
                                                            .orElse(false))
                                            .anyMatch(variable -> {
                                                int declarationLine = variable.getBegin()
                                                        .map(position -> position.line)
                                                        .orElse(1);

                                                
boolean reassigned = enclosingMethod.get()
        .findAll(AssignExpr.class)
        .stream()
        .anyMatch(assignment ->
                assignment.getTarget() instanceof NameExpr target
                        && target.getNameAsString().equals(variableName)
                        && assignment.getBegin()
                                .map(position ->
                                        position.line > declarationLine
                                                && position.line < callLine)
                                .orElse(false)
                        && !(assignment.getValue() instanceof NullLiteralExpr)
                        && assignment.findAncestor(IfStmt.class)
                                .map(ifStmt ->
                                        isAssignmentAndCallInSameIfBranch(
                                                assignment, call))
                                .orElse(true)
                        && assignment.findAncestor(WhileStmt.class).isEmpty()
                        && assignment.findAncestor(ForStmt.class).isEmpty()
                        && assignment.findAncestor(DoStmt.class).isEmpty()
                        && assignment.findAncestor(SwitchStmt.class).isEmpty());


                                                return !reassigned;
                                            });

                            if (!initializedToNullWithoutReassignment) {
                                return;
                            }

                            findings.add(new AnalysisFinding(
                                    "JAVA-006",
                                    AnalysisFinding.Severity.MEDIUM,
                                    callLine,
                                    "Possible null dereference",
                                    call.toString(),
                                    "The receiver variable is initialized to null and no unconditional intervening reassignment was detected before this method call. Calling a method on it may cause a NullPointerException.",
                                    "Check that the variable is not null before calling its method, or initialize it with a valid object."));
                        });


                // JAVA-007: Detect suspicious string comparisons using == or !=.
                compilationUnit.findAll(BinaryExpr.class)
                                .forEach(expression -> {
                                        BinaryExpr.Operator operator = expression.getOperator();

                                        boolean isEqualityComparison = operator == BinaryExpr.Operator.EQUALS
                                                        || operator == BinaryExpr.Operator.NOT_EQUALS;

                                        if (!isEqualityComparison) {
                                                return;
                                        }

                                        boolean comparesStringLiteral = expression
                                                        .getLeft() instanceof StringLiteralExpr
                                                        || expression.getRight() instanceof StringLiteralExpr;

                                        if (!comparesStringLiteral) {
                                                return;
                                        }

                                        int line = expression.getBegin()
                                                        .map(position -> position.line)
                                                        .orElse(1);

                                        findings.add(new AnalysisFinding(
                                                        "JAVA-007",
                                                        AnalysisFinding.Severity.MEDIUM,
                                                        line,
                                                        "Suspicious string comparison",
                                                        expression.toString(),
                                                        "The == or != operator compares object references rather than string contents. This may produce an unexpected result.",
                                                        "Use String.equals() to compare string contents, or Objects.equals() when null-safe comparison is required."));
                                });

                // JAVA-008: Detect FileInputStream resources that may not be closed.
                compilationUnit.findAll(ObjectCreationExpr.class)
                                .forEach(creation -> {
                                        if (!creation.getType().getNameAsString()
                                                        .equals("FileInputStream")) {
                                                return;
                                        }

                                        Optional<VariableDeclarator> variable = creation.findAncestor(VariableDeclarator.class);

                                        if (variable.isEmpty()) {
                                                return;
                                        }

                                        String variableName = variable.get().getNameAsString();

                                        // Ignore resources declared in a try-with-resources header.
                                        boolean insideTryWithResources = variable.get().findAncestor(TryStmt.class)
                                                        .map(tryStmt -> !tryStmt.getResources().isEmpty()
                                                                        && tryStmt.getResources()
                                                                                        .stream()
                                                                                        .anyMatch(resource -> resource
                                                                                                        .toString()
                                                                                                        .contains(variableName)))
                                                        .orElse(false);

                                        if (insideTryWithResources) {
                                                return;
                                        }

                                        // Look for an explicit close() call on the same variable.
                                        boolean hasCloseCall = creation.findAncestor(MethodDeclaration.class)
                                                        .map(method -> method.findAll(MethodCallExpr.class)
                                                                        .stream()
                                                                        .anyMatch(call -> call.getNameAsString()
                                                                                        .equals("close")
                                                                                        && call.getScope()
                                                                                                        .map(Object::toString)
                                                                                                        .filter(variableName::equals)
                                                                                                        .isPresent()))
                                                        .orElse(false);

                                        if (hasCloseCall) {
                                                return;
                                        }

                                        int line = creation.getBegin()
                                                        .map(position -> position.line)
                                                        .orElse(1);

                                        findings.add(new AnalysisFinding(
                                                        "JAVA-008",
                                                        AnalysisFinding.Severity.MEDIUM,
                                                        line,
                                                        "Resource may not be closed",
                                                        variable.get().toString(),
                                                        "A FileInputStream is created, but no matching close() call was found in the enclosing method. The stream may remain open.",
                                                        "Use try-with-resources to ensure the stream is closed automatically."));
                                });

                
        // JAVA-009: Detect possible null dereferences after method-call assignments.
        compilationUnit.findAll(VariableDeclarator.class)
                .forEach(variable -> {
                    if (variable.getInitializer().isEmpty()
                            || !(variable.getInitializer().get()
                                    instanceof MethodCallExpr initializerCall)) {
                        return;
                    }

                    Optional<MethodDeclaration> enclosingMethod =
                            variable.findAncestor(MethodDeclaration.class);

                    if (enclosingMethod.isEmpty()) {
                        return;
                    }

                    String variableName = variable.getNameAsString();
                    String calledMethodName =
                            initializerCall.getNameAsString();

                    // Check whether a same-named method explicitly returns null.
                    boolean methodMayReturnNull =
        compilationUnit.findAll(MethodDeclaration.class).stream()
                .filter(method ->
                        method.getNameAsString().equals(calledMethodName))
                .anyMatch(method ->
                        method.findAll(ReturnStmt.class).stream()
                                .anyMatch(returnStmt ->
                                        returnStmt.getExpression()
                                                .map(expression ->
                                                        expression instanceof NullLiteralExpr)
                                                .orElse(false)));

                    if (!methodMayReturnNull) {
                        return;
                    }

                    // Find later method calls on this variable.
                    enclosingMethod.get()
                            .findAll(MethodCallExpr.class)
                            .stream()
                            .filter(call ->
                                    call.getScope()
                                            .filter(NameExpr.class::isInstance)
                                            .map(NameExpr.class::cast)
                                            .map(NameExpr::getNameAsString)
                                            .filter(variableName::equals)
                                            .isPresent())
                            .filter(call ->
                                    call.getBegin().isPresent()
                                            && variable.getBegin().isPresent()
                                            && call.getBegin().get().line
                                                    > variable.getBegin().get().line)
                            .forEach(call -> {
                                int line = call.getBegin()
                                        .map(position -> position.line)
                                        .orElse(1);

                                findings.add(new AnalysisFinding(
                                        "JAVA-009",
                                        AnalysisFinding.Severity.MEDIUM,
                                        line,
                                        "Possible null dereference",
                                        call.toString(),
                                        "The variable is initialized from a method that explicitly returns null in at least one return statement. Calling a method on it may cause a NullPointerException.",
                                        "Check the returned value for null before calling methods on it."
                                ));
                            });
                });

                // JAVA-010: Detect == and != comparisons between String variables.
compilationUnit.findAll(BinaryExpr.class)
        .forEach(expression -> {
            BinaryExpr.Operator operator = expression.getOperator();

            boolean isEqualityComparison =
                    operator == BinaryExpr.Operator.EQUALS
                            || operator == BinaryExpr.Operator.NOT_EQUALS;

            if (!isEqualityComparison) {
                return;
            }

            if (!(expression.getLeft() instanceof NameExpr left)
                    || !(expression.getRight() instanceof NameExpr right)) {
                return;
            }

            Optional<MethodDeclaration> enclosingMethod =
                    expression.findAncestor(MethodDeclaration.class);

            if (enclosingMethod.isEmpty()) {
                return;
            }

            boolean leftIsStringParameter =
                    enclosingMethod.get().getParameters().stream()
                            .anyMatch(parameter ->
                                    parameter.getNameAsString()
                                            .equals(left.getNameAsString())
                                            && parameter.getType().asString()
                                            .equals("String"));

            boolean rightIsStringParameter =
                    enclosingMethod.get().getParameters().stream()
                            .anyMatch(parameter ->
                                    parameter.getNameAsString()
                                            .equals(right.getNameAsString())
                                            && parameter.getType().asString()
                                            .equals("String"));

           

        boolean leftIsStringLocalVariable =
                enclosingMethod.get().findAll(VariableDeclarator.class).stream()
                        .anyMatch(variable ->
                                variable.getNameAsString()
                                        .equals(left.getNameAsString())
                                        && variable.getType().asString()
                                        .equals("String"));

boolean rightIsStringLocalVariable =
        enclosingMethod.get().findAll(VariableDeclarator.class).stream()
                .anyMatch(variable ->
                        variable.getNameAsString()
                                .equals(right.getNameAsString())
                                && variable.getType().asString()
                                .equals("String"));

boolean leftIsString =
        leftIsStringParameter || leftIsStringLocalVariable;

boolean rightIsString =
        rightIsStringParameter || rightIsStringLocalVariable;

if (!leftIsString || !rightIsString) {
    return;
}

            int line = expression.getBegin()
                    .map(position -> position.line)
                    .orElse(1);

            findings.add(new AnalysisFinding(
                    "JAVA-010",
                    AnalysisFinding.Severity.MEDIUM,
                    line,
                    "Suspicious string comparison",
                    expression.toString(),
                    "The == or != operator compares String object references rather than string contents.",
                    "Use String.equals() to compare string contents, or Objects.equals() for a null-safe comparison."
            ));
        });








                return findings;
        }

        /**
         * Finds statements that follow a statement classified as unable
         * to complete normally within the same statement list.
         */
        private void detectUnreachableStatements(
                        List<Statement> statements,
                        List<AnalysisFinding> findings) {

                boolean unreachable = false;

                for (Statement statement : statements) {

                        if (unreachable) {
                                int line = statement.getBegin()
                                                .map(position -> position.line)
                                                .orElse(1);

                                findings.add(new AnalysisFinding(
                                                "JAVA-005",
                                                AnalysisFinding.Severity.MEDIUM,
                                                line,
                                                "Unreachable code detected",
                                                statement.toString(),
                                                "This statement appears after a statement that cannot complete normally in the same block or switch case.",
                                                "Move the statement before the control-flow exit, or remove it if unnecessary."));
                        }

                        if (cannotCompleteNormally(statement)) {
                                unreachable = true;
                        }
                }
        }

        /**
         * Performs basic control-flow checks for return, throw, break,
         * continue, blocks, and if/else statements.
         *
         * This is a heuristic, not a complete Java control-flow analysis.
         */
        private boolean cannotCompleteNormally(Statement statement) {

                
if (statement instanceof TryStmt tryStmt) {
    if (tryStmt.getFinallyBlock()
            .filter(this::cannotCompleteNormally)
            .isPresent()) {
        return true;
    }

    boolean tryCannotComplete =
            cannotCompleteNormally(tryStmt.getTryBlock());

    boolean allCatchesCannotComplete =
            !tryStmt.getCatchClauses().isEmpty()
                    && tryStmt.getCatchClauses().stream()
                            .allMatch(catchClause ->
                                    cannotCompleteNormally(
                                            catchClause.getBody()));

    return tryCannotComplete && allCatchesCannotComplete;
}

                if (statement instanceof WhileStmt whileStmt
                                && whileStmt.getCondition().isBooleanLiteralExpr()
                                && whileStmt.getCondition().asBooleanLiteralExpr().getValue()
                                && !hasBreakTargetingLoop(whileStmt)) {
                        return true;
                        }

                        if (statement instanceof DoStmt doStmt
                                && doStmt.getCondition().isBooleanLiteralExpr()
                                && doStmt.getCondition().asBooleanLiteralExpr().getValue()
                                && !hasBreakTargetingLoop(doStmt)) {
                        return true;
                        }

                        if (statement instanceof ForStmt forStmt
                                && forStmt.getCompare().isEmpty()
                                && !hasBreakTargetingLoop(forStmt)) {
                        return true;
                        }

                if (statement instanceof ReturnStmt
                                || statement instanceof ThrowStmt
                                || statement instanceof BreakStmt
                                || statement instanceof ContinueStmt) {
                        return true;
                }

                if (statement instanceof BlockStmt block) {
                        List<Statement> statements = block.getStatements();

                        for (Statement nested : statements) {
                                if (cannotCompleteNormally(nested)) {
                                        return true;
                                }
                        }

                        return false;
                }

                if (statement instanceof IfStmt ifStmt) {

                        if (ifStmt.getElseStmt().isEmpty()) {
                                return false;
                        }

                        return cannotCompleteNormally(ifStmt.getThenStmt())
                                        && cannotCompleteNormally(
                                                        ifStmt.getElseStmt().get());
                }

                return false;
        }
        
/**
 * Checks whether a break statement can exit the given while loop.
 * Breaks belonging to nested loops or switches do not exit this loop.
 */

/**
 * Checks whether an unlabeled break can exit the specified loop.
 * Breaks belonging to nested loops or switches do not exit this loop.
 */

/**
 * Checks whether a break statement can exit the specified loop.
 * Unlabeled breaks targeting nested loops or switches do not exit
 * the specified loop. Labeled breaks count only when their target
 * labeled statement encloses the specified loop.
 */
private boolean hasBreakTargetingLoop(Statement loop) {
    return loop.findAll(BreakStmt.class)
            .stream()
            .anyMatch(breakStmt -> {
                // Resolve labeled breaks against their target label.
                if (breakStmt.getLabel().isPresent()) {
                    String targetLabel =
                            breakStmt.getLabel().get().asString();

                    Node current = breakStmt.getParentNode()
                            .orElse(null);

                    while (current != null) {
                        if (current instanceof LabeledStmt labeledStmt
                                && labeledStmt.getLabel().asString()
                                        .equals(targetLabel)) {
                            return loop.isDescendantOf(labeledStmt);
                        }

                        current = current.getParentNode()
                                .orElse(null);
                    }

                    return false;
                }

                // Resolve an unlabeled break against the nearest
                // enclosing loop or switch.
                Node current = breakStmt;

                while (current != null && current != loop) {
                    current = current.getParentNode().orElse(null);

                    if (current == null || current == loop) {
                        break;
                    }

                    if (current instanceof ForStmt
                            || current instanceof com.github.javaparser.ast.stmt.ForEachStmt
                            || current instanceof WhileStmt
                            || current instanceof DoStmt
                            || current instanceof SwitchStmt) {
                        return false;
                    }
                }

                return current == loop;
            });
}


        private Optional<Node> findVariableScope(
                        VariableDeclarator variable) {

                Node current = variable;

                while (current.getParentNode().isPresent()) {
                        current = current.getParentNode().get();

                        if (current instanceof BlockStmt
                                        || current instanceof MethodDeclaration
                                        || current instanceof ConstructorDeclaration
                                        || current instanceof InitializerDeclaration) {
                                return Optional.of(current);
                        }
                }

                return Optional.empty();
        }


        private boolean isShadowedByField(
                NameExpr nameExpr,
                VariableDeclarator variable) {

        Optional<MethodDeclaration> variableMethod =
                variable.findAncestor(MethodDeclaration.class);

        if (variableMethod.isEmpty()) {
                return false;
        }

        String variableName = variable.getNameAsString();

        Optional<ClassOrInterfaceDeclaration> enclosingType =
                nameExpr.findAncestor(ClassOrInterfaceDeclaration.class);

        while (enclosingType.isPresent()) {
                ClassOrInterfaceDeclaration type = enclosingType.get();

                // Only inspect classes declared inside the variable's method.
                if (!type.isDescendantOf(variableMethod.get())) {
                return false;
                }

                boolean declaresSameNamedField = type.getFields().stream()
                        .flatMap(field -> field.getVariables().stream())
                        .anyMatch(fieldVariable ->
                                fieldVariable.getNameAsString().equals(variableName));

                if (declaresSameNamedField) {
                return true;
                }

                Node parent = type.getParentNode().orElse(null);

                if (parent == null) {
                return false;
                }

                enclosingType = parent.findAncestor(
                        ClassOrInterfaceDeclaration.class);
        }

        return false;
        }
        
private boolean isAssignmentAndCallInSameIfBranch(
        AssignExpr assignment,
        MethodCallExpr call) {

    Optional<IfStmt> enclosingIf =
            assignment.findAncestor(IfStmt.class);

    if (enclosingIf.isEmpty()) {
        return true;
    }

    IfStmt ifStmt = enclosingIf.get();
    Statement thenBranch = ifStmt.getThenStmt();

    boolean assignmentInThen =
            assignment.isDescendantOf(thenBranch);

    boolean callInThen =
            call.isDescendantOf(thenBranch);

    if (assignmentInThen && callInThen) {
        return true;
    }

    if (ifStmt.getElseStmt().isPresent()) {
        Statement elseBranch = ifStmt.getElseStmt().get();

        boolean assignmentInElse =
                assignment.isDescendantOf(elseBranch);

        boolean callInElse =
                call.isDescendantOf(elseBranch);

        return assignmentInElse && callInElse;
    }

    return false;
}


}
