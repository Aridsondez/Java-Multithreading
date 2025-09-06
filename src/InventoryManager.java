import java.io.*;
import java.nio.file.*;
import java.util.*;

public class InventoryManager {
    private final Map<String, Item> byId = new HashMap<>();

    public InventoryManager(Path csvPath) throws IOException {
        try (BufferedReader br = Files.newBufferedReader(csvPath)) {
            String line;
            while ((line = br.readLine()) != null) {
                // Expected: id,"description",stockStatus,quantity,unitPrice
                // Split by commas but keep quoted description intact
                List<String> parts = parseCsvLine(line);
                if (parts.size() != 5) continue;
                String id = parts.get(0).trim();
                String desc = stripQuotes(parts.get(1).trim());
                String status = parts.get(2).trim().toLowerCase(); // normalize
                int qty = Integer.parseInt(parts.get(3).trim());
                double price = Double.parseDouble(parts.get(4).trim());
                byId.put(id, new Item(id, desc, status, qty, price));
            }
        }
    }

    public Optional<Item> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    private static String stripQuotes(String s) {
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                inQuotes = !inQuotes;
                cur.append(c);
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
