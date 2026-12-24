package me.zort.grid.agent.minecraft.counters;

import lombok.Data;

@Data
public class CounterSpec {
    private String key;
    private long defaultValue;
    private int periodSeconds;
}
