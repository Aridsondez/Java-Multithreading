public class Utils {
    public static double discountForQuantity(int q) {
        if (q >= 15) return 0.20;
        if (q >= 10) return 0.15;
        if (q >= 5)  return 0.10;
        return 0.0;
    }
}
