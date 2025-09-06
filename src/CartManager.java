import java.text.NumberFormat;
import java.util.*;

public class CartManager {
    private final List<CartItem> items = new ArrayList<>();
    private static final int MAX_ITEMS = 5;

    public boolean canAdd() { return items.size() < MAX_ITEMS; }

    public void add(CartItem ci) {
        if (!canAdd()) throw new IllegalStateException("Cart is full");
        items.add(ci);
    }

    public boolean deleteLast() {
        if (items.isEmpty()) return false;
        items.remove(items.size() - 1);
        return true;
    }

    public double subtotal() {
        return items.stream().mapToDouble(CartItem::lineTotal).sum();
    }

    public String renderForTextarea() {
        NumberFormat cur = NumberFormat.getCurrencyInstance();
        if (items.isEmpty()) return "Cart is empty.\nYou can add up to 5 items.";
        StringBuilder sb = new StringBuilder();
        int n = 1;
        for (CartItem ci : items) {
            sb.append(String.format(
                "%d. %s (ID %s), qty %d, unit %s, disc %.0f%%, line %s%n",
                n++,
                ci.item.description,
                ci.item.id,
                ci.quantity,
                cur.format(ci.item.unitPrice),
                ci.discount * 100.0,
                cur.format(ci.lineTotal())
            ));
        }
        return sb.toString();
    }

    public int size() { return items.size(); }
    public List<CartItem> items() { return Collections.unmodifiableList(items); }
}
