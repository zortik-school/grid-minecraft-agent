package me.zort.grid.agent.minecraft.counters.engine.evaluator;

import me.zort.grid.agent.minecraft.counters.CounterSpec;
import me.zort.grid.agent.minecraft.counters.variable.CounterExpressionVariable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A service for evaluating counter specifications.
 *
 * @author ZorTik
 */
public final class CounterEvaluatorService {
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.-]+)\\s*}}");
    private static final long VARIABLE_RESOLVE_TIMEOUT_SECONDS = 5;

    private final ExpressionEvaluator expressionEvaluator;
    private final Map<String, CounterExpressionVariable> variables;

    public CounterEvaluatorService(
            ExpressionEvaluator expressionEvaluator
    ) {
        this.expressionEvaluator = Objects.requireNonNull(expressionEvaluator, "expressionEvaluator");
        this.variables = new ConcurrentHashMap<>();
    }

    /**
     * Registers a variable for evaluation.
     * The format of a variable passed in the expression is {{variable_name}}.
     * The variable name must match the name provided in this method.
     *
     * @param name the name of the variable
     * @param variable the variable resolver that provides the value of the variable
     * @throws NullPointerException if name or variable is null
     * @throws IllegalArgumentException if a variable with the same name is already registered
     */
    public void registerVariable(String name, CounterExpressionVariable variable) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(variable, "variable");

        if (variables.putIfAbsent(name, variable) != null) {
            throw new IllegalArgumentException("Variable '" + name + "' is already registered.");
        }
    }

    /**
     * Unregisters a variable.
     *
     * @param name the name of the variable to unregister
     * @throws NullPointerException if name is null
     */
    public void unregisterVariable(String name) {
        Objects.requireNonNull(name, "name");
        variables.remove(name);
    }

    /**
     * Evaluates the given counter specification and returns the evaluated value.
     *
     * @param counterSpec The counter specification to evaluate.
     * @return The evaluated value of the counter.
     * @throws IllegalArgumentException if the counter specification is invalid or cannot be evaluated.
     */
    public long evaluateCounter(CounterSpec counterSpec) {
        if (counterSpec == null || counterSpec.getEvaluator() == null) {
            throw new IllegalArgumentException("Counter and its evaluator must not be null.");
        }

        String expr = counterSpec.getEvaluator().getExpr();
        if (expr == null || expr.trim().isEmpty()) {
            throw new IllegalArgumentException("Counter expression must not be null or blank.");
        }

        String resolved = replaceVariables(expr);

        return expressionEvaluator.evaluate(resolved);
    }

    private String replaceVariables(String expr) {
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(expr);
        StringBuffer resolved = new StringBuffer();

        while (matcher.find()) {
            String name = matcher.group(1);
            CounterExpressionVariable variable = variables.get(name);
            if (variable == null) {
                throw new IllegalArgumentException("No variable registered for '" + name + "'.");
            }

            long value = resolveVariableValue(name, variable);
            matcher.appendReplacement(resolved, Long.toString(value));
        }
        matcher.appendTail(resolved);

        return resolved.toString();
    }

    private long resolveVariableValue(String name, CounterExpressionVariable variable) {
        CompletableFuture<Long> future = variable.resolveFuture(name);
        if (future == null) {
            throw new IllegalArgumentException("Variable '" + name + "' returned null future.");
        }

        Long value;
        try {
            value = future.get(VARIABLE_RESOLVE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException("Interrupted while resolving variable '" + name + "'.", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalArgumentException("Failed to resolve variable '" + name + "'.", e);
        }

        if (value == null) {
            throw new IllegalArgumentException("Variable '" + name + "' resolved to null.");
        }

        return value;
    }
}
