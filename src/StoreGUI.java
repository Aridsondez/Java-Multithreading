import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public class StoreGUI {

    // Core state
    private final JFrame frame;
    private final JTextField itemIdField = new JTextField();
    private final JTextField qtyField = new JTextField();
    private final JTextArea itemInfoArea = new JTextArea(5, 20);
    private final JTextArea cartArea = new JTextArea(10, 40);
    private final JLabel subtotalLabel = new JLabel("Running Subtotal: $0.00");

    private final JButton searchBtn = new JButton("Search For Item #1");
    private final JButton addBtn = new JButton("Add Item #1 To Cart");
    private final JButton deleteLastBtn = new JButton("Delete Last Item From Cart");
    private final JButton checkoutBtn = new JButton("Check Out");
    private final JButton newOrderBtn = new JButton("Start New Order");
    private final JButton exitBtn = new JButton("Exit");

    private int currentItemNumber = 1;

    private InventoryManager inventory;
    private final CartManager cart = new CartManager();
    private TransactionLogger logger;

    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.getDefault());

    public StoreGUI() {
        // Create window
        frame = new JFrame("Store Application");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1000, 640));
        frame.setLocationByPlatform(true);

        // Load managers
        try {
            inventory = new InventoryManager(Path.of("data", "inventory.csv"));
        } catch (IOException e) {
            showError("Could not read data/inventory.csv\n\n" + e.getMessage(), "Inventory Load Error");
            inventory = null; // guard further usage
        }
        logger = new TransactionLogger(Path.of("data", "transactions.csv"));

        // Build UI
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        frame.setContentPane(root);

        root.add(buildInputPanel(), BorderLayout.WEST);
        root.add(buildCartPanel(), BorderLayout.CENTER);
        root.add(buildFooterPanel(), BorderLayout.SOUTH);

        // Initial states
        itemInfoArea.setEditable(false);
        cartArea.setEditable(false);
        cartArea.setText("Cart is empty.\nYou can add up to 5 items.");

        addBtn.setEnabled(false);
        deleteLastBtn.setEnabled(false);
        checkoutBtn.setEnabled(false);

        // Wire actions
        wireActions();
    }

    private JComponent buildInputPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(380, 520));
        panel.setBorder(BorderFactory.createTitledBorder("Item Entry"));

        JPanel idRow = new JPanel(new BorderLayout(6, 6));
        idRow.add(new JLabel("Item ID"), BorderLayout.WEST);
        idRow.add(itemIdField, BorderLayout.CENTER);

        JPanel qtyRow = new JPanel(new BorderLayout(6, 6));
        qtyRow.add(new JLabel("Quantity"), BorderLayout.WEST);
        qtyRow.add(qtyField, BorderLayout.CENTER);

        itemInfoArea.setLineWrap(true);
        itemInfoArea.setWrapStyleWord(true);
        itemInfoArea.setText("Item info will appear here after a successful search.");

        panel.add(idRow);
        panel.add(Box.createVerticalStrut(8));
        panel.add(qtyRow);
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JScrollPane(itemInfoArea));
        panel.add(Box.createVerticalStrut(12));
        panel.add(searchBtn);
        panel.add(Box.createVerticalStrut(6));
        panel.add(addBtn);

        return panel;
    }

    private JComponent buildCartPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Shopping Cart"));
        panel.add(new JScrollPane(cartArea), BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildFooterPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));

        subtotalLabel.setFont(subtotalLabel.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(subtotalLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(deleteLastBtn);
        buttons.add(checkoutBtn);
        buttons.add(newOrderBtn);
        buttons.add(exitBtn);
        panel.add(buttons, BorderLayout.EAST);

        return panel;
    }

    private void wireActions() {
        // Search
        searchBtn.addActionListener(e -> {
            if (inventory == null) {
                showError("Inventory is not loaded. Check data/inventory.csv.", "Search Error");
                return;
            }
            String id = itemIdField.getText().trim();
            String qtyStr = qtyField.getText().trim();

            Integer qtyVal = parsePositiveInt(qtyStr);
            if (id.isEmpty()) {
                showError("Please enter an Item ID.", "Invalid Input");
                return;
            }
            if (qtyVal == null) {
                showError("Quantity must be a positive integer.", "Invalid Quantity");
                qtyField.setText("");
                return;
            }

            Optional<Item> maybeItem = inventory.find(id);
            if (maybeItem.isEmpty()) {
                // Not found
                showError("Item ID " + id + " not found in the inventory.", "Item Not Found");
                clearInputsBoth();
                return; // do not increment item number
            }

            Item item = maybeItem.get();
            if (!isInStock(item)) {
                // In inventory but not in stock
                showError("Item " + id + " is currently not in stock.", "Not In Stock");
                clearInputsBoth();
                return; // do not increment item number
            }

            if (qtyVal > item.quantityOnHand) {
                // Insufficient quantity
                showError("The requested quantity exceeds stock on hand (" + item.quantityOnHand + ").", "Insufficient Quantity");
                qtyField.setText(""); // leave ID intact per spec
                qtyField.requestFocusInWindow();
                return; // do not increment item number
            }

            // Valid selection. Compute discount preview and show item line preview.
            double discount = discountForQuantity(qtyVal);
            double lineTotal = (item.unitPrice * qtyVal) * (1.0 - discount);
            String preview = String.format(
                    "Item #%d Preview:%n" +
                    "ID: %s%n" +
                    "Description: %s%n" +
                    "Unit Price: %s%n" +
                    "Qty: %d    Discount: %.0f%%%n" +
                    "Line Total: %s",
                    currentItemNumber,
                    item.id,
                    item.description,
                    currency.format(item.unitPrice),
                    qtyVal,
                    discount * 100.0,
                    currency.format(lineTotal)
            );
            itemInfoArea.setText(preview);

            // Update states
            addBtn.setEnabled(true);
            searchBtn.setEnabled(false);
        });

        // Add to cart
        addBtn.addActionListener(e -> {
            String id = itemIdField.getText().trim();
            Integer qtyVal = parsePositiveInt(qtyField.getText().trim());
            if (qtyVal == null || id.isEmpty()) {
                // This should not happen because we gate on search
                showError("Please search for a valid item and quantity first.", "Add Error");
                return;
            }

            Optional<Item> maybeItem = inventory != null ? inventory.find(id) : Optional.empty();
            if (maybeItem.isEmpty()) {
                showError("Item not found. Please search again.", "Add Error");
                resetAfterInvalid();
                return;
            }
            Item item = maybeItem.get();

            // Double check constraints at add time
            if (!isInStock(item)) {
                showError("Item became out of stock. Choose a different item.", "Not In Stock");
                resetAfterInvalid();
                return;
            }
            if (qtyVal > item.quantityOnHand) {
                showError("Insufficient quantity on hand. Please lower the quantity.", "Insufficient Quantity");
                qtyField.setText("");
                qtyField.requestFocusInWindow();
                return;
            }
            if (!cart.canAdd()) {
                showInfo("Cart is full. You can delete the last item, check out, or start a new order.", "Cart Full");
                // keep UI as is
                return;
            }

            double discount = discountForQuantity(qtyVal);
            CartItem ci = new CartItem(item, qtyVal, discount);
            try {
                cart.add(ci);
            } catch (IllegalStateException ex) {
                showInfo("Cart is full. You can delete the last item, check out, or start a new order.", "Cart Full");
                return;
            }

            // Update cart view
            cartArea.setText(cart.renderForTextarea());
            subtotalLabel.setText("Running Subtotal: " + currency.format(cart.subtotal()));

            // Advance item number and button labels
            currentItemNumber++;
            searchBtn.setText("Search For Item #" + currentItemNumber);
            addBtn.setText("Add Item #" + currentItemNumber + " To Cart");

            // Clear inputs for next item
            clearInputsBoth();
            itemInfoArea.setText("Search for the next item.");

            // Update buttons
            addBtn.setEnabled(false);
            deleteLastBtn.setEnabled(cart.size() > 0);
            checkoutBtn.setEnabled(cart.size() > 0);

            if (cart.canAdd()) {
                searchBtn.setEnabled(true);
                itemIdField.setEditable(true);
                qtyField.setEditable(true);
            } else {
                // Reached 5 items
                searchBtn.setEnabled(false);
                itemIdField.setEditable(false);
                qtyField.setEditable(false);
                showInfo("Cart now has 5 items. You must delete last, check out, or start new order.", "Cart Full");
            }
        });

        // Delete last
        deleteLastBtn.addActionListener(e -> {
            boolean removed = cart.deleteLast();
            if (!removed) return;

            // Roll back numbering if we had advanced
            currentItemNumber = Math.max(1, currentItemNumber - 1);
            searchBtn.setText("Search For Item #" + currentItemNumber);
            addBtn.setText("Add Item #" + currentItemNumber + " To Cart");

            cartArea.setText(cart.renderForTextarea());
            subtotalLabel.setText("Running Subtotal: " + currency.format(cart.subtotal()));

            deleteLastBtn.setEnabled(cart.size() > 0);
            checkoutBtn.setEnabled(cart.size() > 0);

            // If we were full, allow searching again
            if (cart.canAdd()) {
                searchBtn.setEnabled(true);
                itemIdField.setEditable(true);
                qtyField.setEditable(true);
            }
        });

        // Checkout
        checkoutBtn.addActionListener(e -> {
            if (cart.size() == 0) return;

            LocalDateTime now = LocalDateTime.now();
            String timestampForInvoice = formatInvoiceTimestamp(now);

            double subtotal = cart.subtotal();
            double tax = subtotal * 0.06;
            double total = subtotal + tax;

            StringBuilder invoice = new StringBuilder();
            invoice.append("INVOICE\n");
            invoice.append("Date: ").append(timestampForInvoice).append("\n\n");
            int n = 1;
            for (CartItem ci : cart.items()) {
                invoice.append(String.format(
                        "%d) %s (ID %s)\n   Qty %d, Unit %s, Disc %.0f%%  Line %s\n",
                        n++,
                        ci.item.description,
                        ci.item.id,
                        ci.quantity,
                        currency.format(ci.item.unitPrice),
                        ci.discount * 100.0,
                        currency.format(ci.lineTotal())
                ));
            }
            invoice.append("\n");
            invoice.append(String.format("Subtotal: %s%n", currency.format(subtotal)));
            invoice.append(String.format("Tax (6%%): %s%n", currency.format(tax)));
            invoice.append(String.format("Total: %s%n", currency.format(total)));

            // Log transaction
            String txId = "";
            try {
                txId = logger.logTransaction(cart);
                invoice.append("\nTransaction ID: ").append(txId);
            } catch (IOException ex) {
                showError("Failed to append to transactions.csv\n\n" + ex.getMessage(), "Logging Error");
            }

            JOptionPane.showMessageDialog(frame, invoice.toString(), "Invoice", JOptionPane.INFORMATION_MESSAGE);

            // After invoice OK, move to completed state as per PDF
            setCompletedState();
        });

        // Start New Order
        newOrderBtn.addActionListener(e -> startNewOrder());

        // Exit
        exitBtn.addActionListener(e -> frame.dispose());
    }

    private void setCompletedState() {
        // Inputs disabled, find disabled. Allow new order or exit.
        itemIdField.setEditable(false);
        qtyField.setEditable(false);
        searchBtn.setEnabled(false);
        addBtn.setEnabled(false);
        deleteLastBtn.setEnabled(false);
        checkoutBtn.setEnabled(false);
        // Keep Start New Order and Exit enabled
        itemInfoArea.setText("Order completed. You may start a new order or exit.");
    }

    private void startNewOrder() {
        // Reset all state and UI
        currentItemNumber = 1;
        searchBtn.setText("Search For Item #1");
        addBtn.setText("Add Item #1 To Cart");

        // A fresh cart
        while (cart.deleteLast()) {
            // clear all items
        }

        itemIdField.setText("");
        qtyField.setText("");
        itemInfoArea.setText("Item info will appear here after a successful search.");
        cartArea.setText("Cart is empty.\nYou can add up to 5 items.");
        subtotalLabel.setText("Running Subtotal: $0.00");

        itemIdField.setEditable(true);
        qtyField.setEditable(true);

        searchBtn.setEnabled(true);
        addBtn.setEnabled(false);
        deleteLastBtn.setEnabled(false);
        checkoutBtn.setEnabled(false);
    }

    private void resetAfterInvalid() {
        clearInputsBoth();
        addBtn.setEnabled(false);
        searchBtn.setEnabled(true);
        itemIdField.requestFocusInWindow();
    }

    private void clearInputsBoth() {
        itemIdField.setText("");
        qtyField.setText("");
    }

    private static boolean isInStock(Item item) {
        // Accept common variants like "in stock", "in_stock", "instock"
        String s = item.stockStatus == null ? "" : item.stockStatus.trim().toLowerCase(Locale.ROOT);
        return s.contains("in") && s.contains("stock");
    }

    private static Integer parsePositiveInt(String s) {
        try {
            int v = Integer.parseInt(s.trim());
            return v > 0 ? v : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static double discountForQuantity(int q) {
        if (q >= 15) return 0.20;
        if (q >= 10) return 0.15;
        if (q >= 5)  return 0.10;
        return 0.0;
    }

    private static String formatInvoiceTimestamp(LocalDateTime dt) {
        // Matches PDF: “DD/MM/YYYY  HH:MM:SS  TMZ”
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");
        String base = dt.format(f);
        String tz = java.time.ZoneId.systemDefault().getId();
        return base + "  " + tz;
    }

    private void showError(String msg, String title) {
        JOptionPane.showMessageDialog(frame, msg, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showInfo(String msg, String title) {
        JOptionPane.showMessageDialog(frame, msg, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public void show() {
        frame.pack();
        frame.setVisible(true);
    }
}
