package me.zort.grid.agent.minecraft.counters.engine.evaluator;

import net.objecthunter.exp4j.ExpressionBuilder;

public class Exp4jExpressionEvaluator implements ExpressionEvaluator {

    @Override
    public long evaluate(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            throw new IllegalArgumentException("Expression must not be null or blank.");
        }

        double result;
        try {
            result = new ExpressionBuilder(expression).build().evaluate();
        } catch (ArithmeticException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Failed to evaluate expression '" + expression + "': " + e.getMessage(), e);
        }

        if (!Double.isFinite(result)) {
            throw new IllegalArgumentException("Expression '" + expression + "' evaluated to a non-finite value: " + result);
        }

        return Math.round(result);
    }
}
