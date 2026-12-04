package budgetplanner.logic;

import budgetplanner.model.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;


    



public class DataStore {
    private final String filePath;

    public DataStore(String filePath) {
        this.filePath = filePath;
    }

    public static class LoadedData{
        public final Wallet wallet;
        public final Budget budget;

        public LoadedData(Wallet wallet, Budget budget) {
            this.wallet = wallet;
            this.budget = budget;
        }
    }

    public void saveData(Wallet wallet, Budget budget) throws IOException {
       Path path = Paths.get(filePath);
       if(path.getParent() != null) {
           Files.createDirectories(path.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            if (wallet != null) {
                writer.write(String.join(",",
                    "WALLET",
                    escape(wallet.getOwner()),
                    String.valueOf(wallet.getBalance())
                ));writer.newLine();

            
                for (Expense e : wallet.getExpenses()) {
                    if (e instanceof OneOffExpense oneOff) {
                        writer.write(String.join(",",
                            "EXPENSE",
                            "ONEOFF",
                            escape(oneOff.getId()),
                            escape(oneOff.getTitle()),
                            String.valueOf(oneOff.getAmount()),
                            escape(oneOff.getCategory().getName()),
                            oneOff.getDate().toString(),
                            ""
                        ));
                        writer.newLine();
                    } else if (e instanceof RecurringExpense rec) {
                        writer.write(String.join(",",
                            "EXPENSE",
                            "RECURRING",
                            escape(rec.getId()),
                            escape(rec.getTitle()),
                            String.valueOf(rec.getAmount()),
                            escape(rec.getCategory().getName()),
                            rec.getStartDate().toString(),
                            rec.getRepeats().name()
                        ));
                        writer.newLine();
                    }
                }
            }

            
            if (budget != null) {
                writer.write(String.join(",",
                    "BUDGET_META",
                    budget.getMonth().toString(),
                    String.valueOf(budget.getTotalLimit())
                ));
                writer.newLine();

                for (Map.Entry<Category, Double> entry : budget.getCategoryLimits().entrySet()) {
                    writer.write(String.join(",",
                        "BUDGET_LIMIT",
                        escape(entry.getKey().getName()),
                        String.valueOf(entry.getValue())
                    ));
                    writer.newLine();
                }
            }
        }
    }

    public LoadedData loadData() {
        Wallet wallet = new Wallet("Student", 0.0);
        Budget budget = new Budget(YearMonth.now(), 0.0);

        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return new LoadedData(wallet, budget); // Graceful fallback on first run
        }

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = splitCsvLine(line);

                try {
                    switch (parts[0]) {
                        case "WALLET" -> {
                            String owner = unescape(parts[1]);
                            double balance = Double.parseDouble(parts[2]);
                            wallet = new Wallet(owner, balance);
                        }
                        case "EXPENSE" -> {
                            String subtype = parts[1];
                            String id = unescape(parts[2]);
                            String title = unescape(parts[3]);
                            double amount = Double.parseDouble(parts[4]);
                            Category category = new Category(unescape(parts[5]));
                            LocalDate date = LocalDate.parse(parts[6]);

                            if ("ONEOFF".equals(subtype)) {
                                wallet.loadExpenseWithoutDeducting(
                                    new OneOffExpense(id, title, amount, category, date)
                                );
                            } else if ("RECURRING".equals(subtype)) {
                                RecurringExpense.Frequency freq =
                                    RecurringExpense.Frequency.valueOf(parts[7]);
                                wallet.loadExpenseWithoutDeducting(
                                    new RecurringExpense(id, title, amount, category, date, freq)
                                );
                            }
                        }
                        case "BUDGET_META" -> {
                            YearMonth ym = YearMonth.parse(parts[1]);
                            double totalLimit = Double.parseDouble(parts[2]);
                            budget = new Budget(ym, totalLimit);
                        }
                        case "BUDGET_LIMIT" -> {
                            Category cat = new Category(unescape(parts[1]));
                            double limit = Double.parseDouble(parts[2]);
                            budget.setLimit(cat, limit);
                        }
                    }
                } catch (Exception malformedRowEx) {
                    // Skip malformed row instead of crashing the whole app
                    System.err.println("Skipping malformed CSV row: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Could not read data file: " + e.getMessage());
        }

        return new LoadedData(wallet, budget);
    }

    private String escape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String unescape(String value) {
        if (value == null) return "";
        String v = value.trim();
        if (v.startsWith("\"") && v.endsWith("\"") && v.length() >= 2) {
            v = v.substring(1, v.length() - 1).replace("\"\"", "\"");
        }
        return v;
    }

    private String[] splitCsvLine(String line) {
        // Handles commas inside quoted fields (e.g., "Lunch, Waakye")
        return line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
    }
}