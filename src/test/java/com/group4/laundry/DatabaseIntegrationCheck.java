package com.group4.laundry;

import com.group4.laundry.config.DatabaseConnection;
import com.group4.laundry.dao.DashboardDAO;
import com.group4.laundry.dao.ShopPolicyDAO;
import com.group4.laundry.model.ShopPolicy;
import com.group4.laundry.service.ShopPolicyService;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;

/** Explicit integration check: creates and removes its own disposable schema. */
public class DatabaseIntegrationCheck {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            String schema = "laundry_feature_test_" + Long.toUnsignedString(System.nanoTime());
            try (var connection = DatabaseConnection.open(); var statement = connection.createStatement()) {
                String url = connection.getMetaData().getURL().replaceFirst("/[^/?]+(?=\\?|$)", "/" + schema);
                if (!url.contains("/" + schema)) throw new IllegalStateException("Cannot isolate test database");
                statement.executeUpdate("CREATE DATABASE `" + schema + "`");
                try {
                    var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                            "-cp", System.getProperty("java.class.path"), DatabaseIntegrationCheck.class.getName(), schema);
                    process.environment().put("LAUNDRY_DB_URL", url);
                    if (process.inheritIO().start().waitFor() != 0) throw new AssertionError("Integration checks failed");
                } finally {
                    statement.executeUpdate("DROP DATABASE `" + schema + "`");
                }
            }
            System.out.println("PASS: disposable test database removed; configured application database unchanged.");
            return;
        }
        try (var connection = DatabaseConnection.open(); var statement = connection.createStatement()) {
            if (!args[0].startsWith("laundry_feature_test_") || !args[0].equals(connection.getCatalog()))
                throw new IllegalStateException("Unexpected test database");
            String sql = Files.readString(Path.of("database/laundry_database.sql"));
            for (String command : sql.split(";")) if (!command.isBlank()) statement.execute(command);
            var dao = new ShopPolicyDAO();
            var service = new ShopPolicyService();
            check(dao.findAll().isEmpty(), "Empty policy list");
            service.add(new ShopPolicy(0, "  Fictional policy  ", 3, 2, new BigDecimal("12.50"), 7));
            var original = dao.findAll().get(0);
            check(original.name().equals("Fictional policy"), "Policy insert and reload");
            var changed = new ShopPolicy(original.id(), "Updated policy", 4, 3, new BigDecimal("15.00"), 8);
            service.update(changed, original);
            check(dao.findAll().get(0).equals(changed), "Policy update and reload");
            try { service.update(original, original); throw new AssertionError("Stale update accepted"); }
            catch (SQLException expected) { /* Optimistic concurrency check. */ }
            service.update(changed, changed);
            statement.executeUpdate("INSERT INTO shop_policies () VALUES ()");
            var legacy = dao.findAll().get(1);
            service.update(new ShopPolicy(legacy.id(), "Named legacy policy", 0, 0, BigDecimal.ZERO, 0), legacy);
            check(dao.findAll().size() == 2, "Nullable legacy policy can be named");
            check(new DashboardDAO().loadSummary(LocalDate.of(2026, 12, 1)).equals(
                    new DashboardDAO.Summary(0, 0, 0)), "Empty dashboard counts");
            statement.executeUpdate("INSERT INTO customers (customer_name) VALUES ('Fictional test customer')");
            statement.executeUpdate("INSERT INTO orders (customer_id,policy_id,order_date,status,free_days_of_ready,fee_per_day_if_ready) VALUES "
                    + "(1,1,'2026-12-01 00:00:00','WASHING',3,12.50),"
                    + "(1,1,'2026-12-01 23:59:59','READY',3,12.50),"
                    + "(1,1,'2026-12-02 00:00:00','DRYING',3,12.50),"
                    + "(1,1,'2026-11-30 23:59:59','CLAIMED',3,12.50),"
                    + "(1,1,'2026-12-01 12:00:00','FOLDING',3,12.50)");
            check(new DashboardDAO().loadSummary(LocalDate.of(2026, 12, 1)).equals(
                    new DashboardDAO.Summary(3, 3, 1)), "Day boundaries and all-date status counts");
            service.update(original, changed);
            try (var rows = statement.executeQuery("SELECT free_days_of_ready,fee_per_day_if_ready FROM orders")) {
                while (rows.next()) check(rows.getInt(1) == 3 && rows.getBigDecimal(2).compareTo(new BigDecimal("12.50")) == 0,
                        "Existing order policy snapshots preserved");
            }
            System.out.println("PASS: policy persistence, stale updates, legacy NULLs, dashboard boundaries and order snapshots.");
        }
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
