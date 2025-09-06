public class CartItem{
    public final Item item;
    public int quantity;
    public final double discount;

    CartItem(Item item, int quantity, double discount){
        this.item = item;
        this.quantity = quantity;
        this.discount = discount;
    }

    public double lineTotal() {
        double price = item.unitPrice * quantity;
        return price * (1.0 - discount);
    }
}