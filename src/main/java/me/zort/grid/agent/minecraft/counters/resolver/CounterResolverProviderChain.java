package me.zort.grid.agent.minecraft.counters.resolver;

import me.zort.grid.agent.minecraft.counters.CounterSpec;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;

public final class CounterResolverProviderChain implements CounterResolverProvider {
    private final Set<CounterResolverProvider> providers;

    public CounterResolverProviderChain() {
        this.providers = new LinkedHashSet<>();
    }

    /**
     * Adds a CounterResolverProvider to the chain.
     *
     * @param provider the CounterResolverProvider to add
     */
    public synchronized void addProvider(CounterResolverProvider provider) {
        providers.add(provider);
    }

    /**
     * Removes a CounterResolverProvider from the chain.
     *
     * @param provider the CounterResolverProvider to remove
     */
    public synchronized void removeProvider(CounterResolverProvider provider) {
        providers.remove(provider);
    }

    /**
     * Adds a CounterResolverProvider to the chain before a specified provider class.
     * If the specified provider class is not found, the new provider will be added at the end of the chain.
     *
     * @param provider the CounterResolverProvider to add
     * @param beforeClass the class of the provider before which to add the new provider
     */
    public synchronized void addProviderBefore(
            CounterResolverProvider provider,
            Class<? extends CounterResolverProvider> beforeClass
    ) {
        providers.remove(provider);

        Set<CounterResolverProvider> newProviders = new LinkedHashSet<>();
        boolean added = false;
        for (CounterResolverProvider existing : providers) {
            if (beforeClass.isInstance(existing)) {
                newProviders.add(provider);
                added = true;
            }

            newProviders.add(existing);
        }
        if (added) {
            providers.clear();
            providers.addAll(newProviders);
        } else {
            providers.add(provider);
        }
    }

    @Override
    public synchronized @Nullable CounterResolver getResolver(CounterSpec counterSpec) {
        for (CounterResolverProvider provider : providers) {
            CounterResolver resolver = provider.getResolver(counterSpec);

            if (resolver != null) {
                return resolver;
            }
        }
        return null;
    }
}
