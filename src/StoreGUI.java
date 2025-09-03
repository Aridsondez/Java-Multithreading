import javax.swing.*;
import java.awt.*;

public class StoreGUI {
    private final JFrame frame;

    public StoreGUI() {
        frame = new JFrame("Store Application");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLayout(new BorderLayout());

        JLabel label = new JLabel("Hello, Store GUI!", SwingConstants.CENTER);
        frame.add(label, BorderLayout.CENTER);
    }

    public void show() {
        frame.setVisible(true);
    }
}
