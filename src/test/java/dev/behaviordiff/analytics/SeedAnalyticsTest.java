package dev.behaviordiff.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class SeedAnalyticsTest {
  private static final String SEED = "online-retail";

  /** Ground truth: parse the committed seed file independently of SQLite. */
  private static String seedText() throws Exception {
    try (var in = SeedAnalyticsTest.class.getResourceAsStream("/seed/online-retail.sql")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  @Test
  void windowQueryMatchesTotalsParsedFromTheSeedFile() throws Exception {
    String text = seedText();
    Map<String, Integer> expectedByDestination = new HashMap<>();
    Matcher orders =
        Pattern.compile("INSERT INTO orders .*?VALUES \\('(\\d+)', 'placed', (\\d+), '([^']*)'")
            .matcher(text);
    int orderCount = 0;
    while (orders.find()) {
      expectedByDestination.merge(orders.group(3), Integer.parseInt(orders.group(2)), Integer::sum);
      orderCount++;
    }
    Map<String, Integer> items = new HashMap<>();
    Matcher res =
        Pattern.compile(
                "INSERT INTO reservations .*?VALUES \\('[^']*', '(\\d+)', '[^']*', (\\d+)\\)")
            .matcher(text);
    while (res.find()) {
      items.merge(res.group(1), Integer.parseInt(res.group(2)), Integer::sum);
    }

    List<Map<String, Object>> rows = SeedAnalytics.destinationRanking(SEED);
    assertEquals(orderCount, rows.size());
    Map<String, Integer> lastRunning = new HashMap<>();
    for (Map<String, Object> row : rows) {
      String destination = (String) row.get("destination");
      assertEquals(expectedByDestination.get(destination), row.get("destinationCents"));
      assertEquals(items.get((String) row.get("orderId")), row.get("itemCount"));
      lastRunning.put(destination, (Integer) row.get("runningCents"));
    }
    assertEquals(expectedByDestination, lastRunning);
    rows.stream()
        .filter(r -> r.get("rankInDestination").equals(1))
        .forEach(
            top ->
                rows.stream()
                    .filter(r -> r.get("destination").equals(top.get("destination")))
                    .forEach(
                        r ->
                            assertTrue(
                                (Integer) r.get("amountCents")
                                    <= (Integer) top.get("amountCents"))));
  }

  @Test
  void indexTurnsTheCorrelatedLookupIntoACoveringSearch() {
    List<String> without = SeedAnalytics.plan(SEED, "items_per_order_slow", false);
    List<String> with = SeedAnalytics.plan(SEED, "items_per_order_slow", true);
    assertTrue(without.contains("SCAN r"), without.toString());
    assertTrue(
        with.stream()
            .anyMatch(l -> l.startsWith("SEARCH r USING COVERING INDEX idx_reservations_order_id")),
        with.toString());
  }
}
