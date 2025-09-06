import java.io.*;
import java.nio.file.*;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class TransactionLogger {
    private final Path csv;
    public TransactionLogger(Path csv) { this.csv = csv; }

    public String logTransaction(CartManager cart) throws IOException {
        LocalDateTime now = LocalDateTime.now();
        String id = now.format(DateTimeFormatter.ofPattern("ddMMyyyyHHmmss"));

        NumberFormat cur = NumberFormat.getCurrencyInstance();
        double subtotal = cart.subtotal();
        double tax = subtotal * 0.06;
        double total = subtotal + tax;

        // You can choose a line format that matches the example in the PDF
        try (BufferedWriter bw = Files.newBufferedWriter(csv, 
                java.nio.charset.StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            bw.write(id + "," + cur.format(subtotal) + "," + cur.format(tax) + "," + cur.format(total));
            bw.newLine();
        }
        return id;
    }

    public static String formatInvoiceTimestamp(LocalDateTime dt) {
        ZoneId zone = ZoneId.systemDefault();
        String tz = zone.getId();
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");
        return dt.format(f) + "  " + tz;
    }
}
