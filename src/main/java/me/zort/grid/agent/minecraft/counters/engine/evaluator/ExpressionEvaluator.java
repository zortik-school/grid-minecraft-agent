package me.zort.grid.agent.minecraft.counters.engine.evaluator;

public interface ExpressionEvaluator {

    /**
     * Evaluates the given expression and returns the result.
     *
     * @param expression the expression to evaluate
     * @return the result of the evaluation
     * @throws IllegalArgumentException if the expression is invalid or cannot be evaluated
     */
    long evaluate(String expression);
}
