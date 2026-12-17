package me.zort.grid.agent.minecraft.counters;

import lombok.Data;

@Data
public class CounterSpec {
    private String key;
    private long defaultValue;
    private Evaluator evaluator;

    @Data
    public static class Evaluator {
        private String expr;
        private int periodSeconds;
    }
}
