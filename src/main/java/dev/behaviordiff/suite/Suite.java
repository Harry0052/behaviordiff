package dev.behaviordiff.suite;

import dev.behaviordiff.analytics.SeedAnalytics;
import dev.behaviordiff.compare.Comparison;
import dev.behaviordiff.compare.Report;
import dev.behaviordiff.contract.Journey;
import dev.behaviordiff.contract.JourneyValidator;
import dev.behaviordiff.obs.Metrics;
import dev.behaviordiff.obs.RunLog;
import dev.behaviordiff.shop.SqliteShop;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Runs every documented mutation, plus the identical-build control, against every order of the
 * real-data seed. Each comparison owns private in-memory databases, so tasks share nothing but the
 * result array, which is written by index. The output is therefore independent of thread count.
 */
public final class Suite {
  public static final String SEED = JourneyValidator.REAL_SEED;

  /** One case: left and right build ids and whether the builds are expected to differ. */
  public record Case(String name, String left, String right, boolean expectChanges, String note) {}

  public static final List<Case> CASES =
      List.of(
          new Case(
              "duplicate-cancel",
              "good",
              "duplicate-cancel",
              true,
              "Shipping cancel is emitted twice with one idempotency key and the reservations are kept."),
          new Case(
              "unexpected-delete",
              "retain-reservation",
              "drop-reservation",
              true,
              "Reservation rows are deleted while the response and the effect count agree."),
          new Case(
              "volatile-destination",
              "good",
              "reroute",
              true,
              "Destination changes; the volatile requestId must not be reported."),
          new Case("amount-change", "good", "reprice", true, "Order amount differs by one unit."),
          new Case(
              "missing-email",
              "email-cancel",
              "silent-cancel",
              true,
              "The cancellation email is not sent."),
          new Case(
              "null-vs-absent",
              "null-template",
              "absent-template",
              true,
              "Email template is null in one build and absent in the other."),
          new Case(
              "identical-control",
              "good",
              "good",
              false,
              "Same build on both sides: zero changes expected."));

  private Suite() {}

  public static Map<String, Object> run(int threads, RunLog log, Metrics metrics) {
    List<String> orders = SqliteShop.seedOrderIds(SEED);
    List<int[]> jobs = new ArrayList<>();
    for (int o = 0; o < orders.size(); o++) {
      for (int c = 0; c < CASES.size(); c++) {
        jobs.add(new int[] {o, c});
      }
    }
    List<Map<String, Object>> results =
        new ArrayList<>(java.util.Collections.nCopies(jobs.size(), null));
    ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));
    try {
      List<Future<?>> futures = new ArrayList<>();
      for (int i = 0; i < jobs.size(); i++) {
        final int index = i;
        final String orderId = orders.get(jobs.get(i)[0]);
        final Case c = CASES.get(jobs.get(i)[1]);
        futures.add(
            pool.submit(
                () -> {
                  long start = System.nanoTime();
                  Report report = execute(orderId, c);
                  long took = System.nanoTime() - start;
                  metrics.increment("comparisons");
                  metrics.increment("status_" + report.status());
                  metrics.observeNanos("comparison", took);
                  log.event(
                      "comparison",
                      Map.of(
                          "order",
                          orderId,
                          "case",
                          c.name(),
                          "status",
                          report.status(),
                          "durationMs",
                          took / 1_000_000));
                  Map<String, Object> run = new LinkedHashMap<>();
                  run.put("order", orderId);
                  run.put("case", c.name());
                  run.put("status", report.status());
                  run.put("report", report.toMap());
                  synchronized (results) {
                    results.set(index, run);
                  }
                }));
      }
      for (Future<?> f : futures) {
        f.get();
      }
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(ex);
    } catch (ExecutionException ex) {
      throw new IllegalStateException(ex.getCause());
    } finally {
      pool.shutdownNow();
    }
    return document(orders, List.copyOf(results));
  }

  static Report execute(String orderId, Case c) {
    String json =
        "{\"schemaVersion\":\"1\",\"name\":\"cancel-"
            + orderId
            + "\",\"seed\":\""
            + SEED
            + "\",\"clock\":\"2026-01-15T12:00:00Z\",\"actions\":[{\"id\":\"cancel-order\","
            + "\"name\":\"cancel_order\",\"input\":{\"orderId\":\""
            + orderId
            + "\"}}]}";
    Journey journey = new JourneyValidator().parse(json.getBytes(StandardCharsets.UTF_8));
    return Comparison.run(journey, c.left(), c.right(), List.of());
  }

  private static Map<String, Object> document(List<String> orders, List<Map<String, Object>> runs) {
    List<Object> cases = new ArrayList<>();
    Map<String, Object> perCase = new LinkedHashMap<>();
    int detected = 0;
    int mutationRuns = 0;
    int controlChanges = 0;
    for (Case c : CASES) {
      int changed = 0;
      int total = 0;
      for (Map<String, Object> run : runs) {
        if (run.get("case").equals(c.name())) {
          total++;
          if ("changes".equals(run.get("status"))) {
            changed++;
          }
        }
      }
      if (c.expectChanges()) {
        detected += changed;
        mutationRuns += total;
      } else {
        controlChanges += changed;
      }
      Map<String, Object> entry = new LinkedHashMap<>();
      entry.put("name", c.name());
      entry.put("left", c.left());
      entry.put("right", c.right());
      entry.put("expectChanges", c.expectChanges());
      entry.put("note", c.note());
      entry.put("runs", total);
      entry.put("withChanges", changed);
      cases.add(entry);
      perCase.put(c.name(), changed);
    }
    Map<String, Object> summary = new LinkedHashMap<>();
    summary.put("orders", orders.size());
    summary.put("mutationCases", (int) CASES.stream().filter(Case::expectChanges).count());
    summary.put("mutationRuns", mutationRuns);
    summary.put("mutationsDetected", detected);
    summary.put("controlRuns", orders.size());
    summary.put("controlChanges", controlChanges);

    Map<String, Object> plans = new LinkedHashMap<>();
    plans.put("itemsPerOrderWithoutIndex", SeedAnalytics.plan(SEED, "items_per_order_slow", false));
    plans.put("itemsPerOrderWithIndex", SeedAnalytics.plan(SEED, "items_per_order_slow", true));
    plans.put("destinationRanking", SeedAnalytics.plan(SEED, "destination_ranking", true));
    Map<String, Object> sql = new LinkedHashMap<>();
    sql.put("destinationRanking", SeedAnalytics.sql("destination_ranking").strip());
    sql.put("itemsPerOrder", SeedAnalytics.sql("items_per_order_slow").strip());

    Map<String, Object> doc = new LinkedHashMap<>();
    doc.put("schemaVersion", "1");
    doc.put("seed", SEED);
    doc.put("orders", List.copyOf(orders));
    doc.put("cases", cases);
    doc.put("summary", summary);
    doc.put("runs", List.copyOf(runs));
    doc.put("ranking", SeedAnalytics.destinationRanking(SEED));
    doc.put("plans", plans);
    doc.put("sql", sql);
    return doc;
  }
}
