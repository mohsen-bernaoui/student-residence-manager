import { linkedSignal, Signal } from '@angular/core';

/**
 * The last value a resource loaded, kept while it reloads and after a reload fails, so a network blip
 * never wipes the screen. A different `key` starts afresh.
 */
export function lastValue<T>(
  resource: { hasValue(): boolean; value(): T | undefined },
  key: () => unknown,
): Signal<T | undefined> {
  return linkedSignal<{ key: unknown; value: T | undefined }, T | undefined>({
    source: () => ({ key: key(), value: resource.hasValue() ? resource.value() : undefined }),
    computation: (next, previous) =>
      next.value ?? (previous && previous.source.key === next.key ? previous.value : undefined),
  });
}
