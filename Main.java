package sugilanon;

import sugilanon.core.GamePanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Entry point of SUGILANON. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("SUGILANON - Mythical Filipino Creatures");
            GamePanel panel = new GamePanel();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.start();
        });
    }
}
