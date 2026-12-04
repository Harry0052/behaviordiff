package dev.behaviordiff.suite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.behaviordiff.obs.Metrics;
import dev.behaviordiff.obs.RunLog;
import dev.behaviordiff.report.CanonicalJson;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SuiteTest {
  private static String run(int threads, Metrics metrics, ByteArrayOutputStream logBytes)
      throws Exception {
    RunLog log = new RunLog(new PrintStream(logBytes, true, StandardCharsets.UTF_8), "test-run");
    Map<String, Object> doc = Suite.run(threads, log, metrics);
    return HexFormat.of()
        .formatHex(MessageDigest.getInstance("SHA-256").digest(CanonicalJson.write(doc)));
  }

  @Test
  void detectsEveryMutationOnEveryRealOrderAndControlIsClean() throws Exception {
    Metrics metrics = new Metrics();
    Map<String, Object> doc =
        Suite.run(4, new RunLog(new PrintStream(new ByteArrayOutputStream())), metrics);
    @SuppressWarnings("unchecked")
    Map<String, Object> summary = (Map<String, Object>) doc.get("summary");
    assertEquals(40, summary.get("orders"));
    assertEquals(6, summary.get("mutationCases"));
    assertEquals(240, summary.get("mutationRuns"));
    assertEquals(240, summary.get("mutationsDetected"));
    assertEquals(0, summary.get("controlChanges"));
    assertEquals(280, metrics.count("comparisons"));
  }

  @Test
  void parallelRunsAreByteIdenticalToSequentialAndToEachOther() throws Exception {
    String sequential = run(1, new Metrics(), new ByteArrayOutputStream());
    for (int i = 0; i < 3; i++) {
      assertEquals(sequential, run(8, new Metrics(), new ByteArrayOutputStream()));
    }
  }

  @Test
  void logLinesCarryOneRunIdAndMetricsAreRendered() throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    Metrics metrics = new Metrics();
    run(4, metrics, bytes);
    String[] lines = bytes.toString(StandardCharsets.UTF_8).strip().split("\n");
    assertEquals(280, lines.length);
    for (String line : lines) {
      assertTrue(line.contains("\"runId\":\"test-run\""), line);
      assertTrue(line.contains("\"event\":\"comparison\""), line);
    }
    assertTrue(metrics.render().contains("behaviordiff_comparisons_total 280"));
    assertTrue(metrics.render().contains("behaviordiff_status_changes_total 240"));
  }
}
