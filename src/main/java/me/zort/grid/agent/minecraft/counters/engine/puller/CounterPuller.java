package me.zort.grid.agent.minecraft.counters.engine.puller;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import lombok.Getter;
import me.zort.grid.agent.minecraft.counters.CounterSpec;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public final class CounterPuller {
    private static final Path COUNTERS_FILE_PATH = Paths.get("/etc/grid/counters.json");
    private static final Gson GSON = new Gson();

    private final List<CounterSpec> counters;

    @Getter
    private int secondCounter = 0;

    /**
     * Creates a new instance of the CounterPuller.
     *
     * @throws IllegalStateException if the registry cannot be initialized.
     */
    public CounterPuller() {
        this.counters = loadCounterSpecs();
    }

    /**
     * Pulls the eligible counters based on the current second counter.
     *
     * @return A list of eligible {@link CounterSpec}.
     */
    public List<CounterSpec> pullCountersForEvaluation() {
        final int currentSeconds = secondCounter++;

        return counters.stream()
                .filter(counter -> counter.getEvaluator() != null)
                .filter(counter -> counter.getEvaluator().getPeriodSeconds() > 0)
                .filter(counter -> currentSeconds % counter.getEvaluator().getPeriodSeconds() == 0)
                .collect(Collectors.toList());
    }

    /**
     * Loads the counter specs from the passed grid configuration.
     *
     * @return A list of {@link CounterSpec}.
     * @throws IllegalStateException if the counter specs cannot be loaded.
     */
    private static List<CounterSpec> loadCounterSpecs() {
        if (!Files.exists(COUNTERS_FILE_PATH)) {
            return Collections.emptyList();
        }

        try (Reader reader = Files.newBufferedReader(COUNTERS_FILE_PATH, StandardCharsets.UTF_8)) {
            CounterSpec[] specs = GSON.fromJson(reader, CounterSpec[].class);
            if (specs == null) {
                return Collections.emptyList();
            }

            return Collections.unmodifiableList(Arrays.asList(specs));
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("Failed to load counter specs from " + COUNTERS_FILE_PATH, e);
        }
    }
}
