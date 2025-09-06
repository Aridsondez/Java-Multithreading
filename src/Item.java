// Creating item class 

public class Item{
    
    public final String id;
    public final String description;
    public final String stockStatus;
    public final int quantityOnHand;
    public final double unitPrice;


    Item(String id, String description, String stockStatus, int quantity, double unitPrice){
        this.id = id;
        this.description = description;
        this.stockStatus = stockStatus;
        this.quantityOnHand = quantity;
        this.unitPrice = unitPrice;
    }
}