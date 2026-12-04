package dev.behaviordiff.cli;

import dev.behaviordiff.contract.ContractException;
import dev.behaviordiff.obs.Metrics;
import dev.behaviordiff.obs.RunLog;
import dev.behaviordiff.report.CanonicalJson;
import dev.behaviordiff.suite.Suite;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.Callable;
import picocli.CommandLine;

@CommandLine.Command(
    name = "suite",
    description =
        "Run every documented mutation and the identical control over every real-data order"
            + " and export one canonical JSON document for the demo site.")
public final class SuiteCommand implements Callable<Integer> {
  @CommandLine.Spec CommandLine.Model.CommandSpec spec;

  @CommandLine.Option(names = "--output", required = true, description = "Output JSON path.")
  Path output;

  @CommandLine.Option(names = "--threads", defaultValue = "4", description = "Worker threads.")
  int threads;

  @CommandLine.Option(names = "--metrics", description = "Print the metrics summary to stdout.")
  boolean metricsSummary;

  @Override
  public Integer call() {
    Path target;
    try {
      target = OutputGuard.checked(output);
    } catch (ContractException ex) {
      spec.commandLine().getErr().println(ex.format());
      return 3;
    }
    RunLog log = new RunLog(System.err);
    Metrics metrics = new Metrics();
    log.event("suite.start", Map.of("seed", Suite.SEED, "threads", threads));
    Map<String, Object> doc = Suite.run(threads, log, metrics);
    try {
      if (target.getParent() != null) {
        Files.createDirectories(target.getParent());
      }
      Files.write(target, CanonicalJson.write(doc));
    } catch (IOException ex) {
      spec.commandLine().getErr().println("cannot write " + target + ": " + ex.getMessage());
      return 2;
    }
    @SuppressWarnings("unchecked")
    Map<String, Object> summary = (Map<String, Object>) doc.get("summary");
    log.event("suite.done", Map.of("output", target.toString()));
    var out = spec.commandLine().getOut();
    out.println(
        "orders="
            + summary.get("orders")
            + " mutationsDetected="
            + summary.get("mutationsDetected")
            + "/"
            + summary.get("mutationRuns")
            + " controlChanges="
            + summary.get("controlChanges")
            + "/"
            + summary.get("controlRuns"));
    out.println("export: " + target);
    if (metricsSummary) {
      out.print(metrics.render());
    }
    out.flush();
    boolean ok =
        summary.get("mutationsDetected").equals(summary.get("mutationRuns"))
            && Integer.valueOf(0).equals(summary.get("controlChanges"));
    return ok ? 0 : 1;
  }
}
