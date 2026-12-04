package dev.behaviordiff.analytics;

import dev.behaviordiff.shop.SqliteShop;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Analytical SQL over the seeded shop (CTE and window functions) plus EXPLAIN QUERY PLAN. */
public final class SeedAnalytics {
  private SeedAnalytics() {}

  public static String sql(String name) {
    try (var in = SeedAnalytics.class.getResourceAsStream("/sql/" + name + ".sql")) {
      if (in == null) {
        throw new IllegalStateException("missing /sql/" + name + ".sql");
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  /** Rows of destination_ranking.sql as maps with Integer or String values. */
  public static List<Map<String, Object>> destinationRanking(String seed) {
    try (Connection c = SqliteShop.openSeeded(seed, true);
        Statement st = c.createStatement();
        ResultSet rs = st.executeQuery(sql("destination_ranking"))) {
      List<Map<String, Object>> rows = new ArrayList<>();
      while (rs.next()) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("orderId", rs.getString("order_id"));
        row.put("destination", rs.getString("destination"));
        row.put("amountCents", rs.getInt("amount_cents"));
        row.put("lineCount", rs.getInt("line_count"));
        row.put("itemCount", rs.getInt("item_count"));
        row.put("rankInDestination", rs.getInt("rank_in_destination"));
        row.put("runningCents", rs.getInt("running_cents"));
        row.put("destinationCents", rs.getInt("destination_cents"));
        rows.add(row);
      }
      return rows;
    } catch (SQLException ex) {
      throw new IllegalStateException(ex);
    }
  }

  /** EXPLAIN QUERY PLAN detail lines for a named query, with or without the V2 indexes. */
  public static List<String> plan(String seed, String queryName, boolean withIndexes) {
    try (Connection c = SqliteShop.openSeeded(seed, withIndexes);
        Statement st = c.createStatement();
        ResultSet rs = st.executeQuery("EXPLAIN QUERY PLAN " + sql(queryName))) {
      List<String> lines = new ArrayList<>();
      while (rs.next()) {
        lines.add(rs.getString("detail"));
      }
      return lines;
    } catch (SQLException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
