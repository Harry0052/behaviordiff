package dev.behaviordiff.obs;

import java.io.PrintStream;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Structured JSON-lines log with one trace-style run id per invocation. Thread-safe. */
public final class RunLog {
  private final String runId;
  private final PrintStream out;

  public RunLog(PrintStream out) {
    this(out, UUID.randomUUID().toString().replace("-", "").substring(0, 16));
  }

  public RunLog(PrintStream out, String runId) {
    this.out = out;
    this.runId = runId;
  }

  public String runId() {
    return runId;
  }

  /** Writes one line: ts, runId, event, then the given fields in order. */
  public void event(String event, Map<String, ?> fields) {
    Map<String, Object> line = new LinkedHashMap<>();
    line.put("ts", Instant.now().toString());
    line.put("runId", runId);
    line.put("event", event);
    line.putAll(fields);
    StringBuilder sb = new StringBuilder("{");
    boolean first = true;
    for (Map.Entry<String, Object> e : line.entrySet()) {
      if (!first) {
        sb.append(',');
      }
      first = false;
      sb.append(quote(e.getKey())).append(':');
      Object v = e.getValue();
      sb.append(
          v instanceof Number || v instanceof Boolean ? v.toString() : quote(String.valueOf(v)));
    }
    sb.append('}');
    synchronized (out) {
      out.println(sb);
    }
  }

  private static String quote(String text) {
    return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
  }
}
