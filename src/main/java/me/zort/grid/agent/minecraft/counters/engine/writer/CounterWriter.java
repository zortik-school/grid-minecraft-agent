package me.zort.grid.agent.minecraft.counters.engine.writer;

public interface CounterWriter {

    /**
     * Writes the specified counter value.
     *
     * @param key the key of the counter to write
     * @param value the value to write for the specified counter
     * @throws IllegalStateException if the writer is not in a valid state to perform the write operation
     */
    // non-blocking
    void writeCounterValue(String key, long value);
}
