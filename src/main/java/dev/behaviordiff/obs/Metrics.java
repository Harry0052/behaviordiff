package dev.behaviordiff.obs;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/** Minimal thread-safe counters and duration totals, printed as a summary at the end of a run. */
public final class Metrics {
  private final Map<String, LongAdder> counters = new ConcurrentHashMap<>();
  private final Map<String, LongAdder> nanos = new ConcurrentHashMap<>();

  public void increment(String name) {
    counters.computeIfAbsent(name, k -> new LongAdder()).increment();
  }

  public void observeNanos(String name, long elapsedNanos) {
    nanos.computeIfAbsent(name, k -> new LongAdder()).add(elapsedNanos);
  }

  public long count(String name) {
    LongAdder adder = counters.get(name);
    return adder == null ? 0 : adder.sum();
  }

  /** Prometheus-style text exposition, sorted by name. */
  public String render() {
    StringBuilder out = new StringBuilder();
    new TreeMap<>(counters)
        .forEach(
            (k, v) ->
                out.append("behaviordiff_")
                    .append(k)
                    .append("_total ")
                    .append(v.sum())
                    .append('\n'));
    new TreeMap<>(nanos)
        .forEach(
            (k, v) ->
                out.append("behaviordiff_")
                    .append(k)
                    .append("_seconds_sum ")
                    .append(String.format(java.util.Locale.ROOT, "%.4f", v.sum() / 1e9))
                    .append('\n'));
    return out.toString();
  }
}
