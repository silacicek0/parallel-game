package com.parallel.main;

import com.parallel.view.GamePanel;
import com.parallel.view.StartPanel;
import javax.swing.*;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("PARALLEL");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            final StartPanel[] startPanelHolder = new StartPanel[1];
            startPanelHolder[0] = new StartPanel((dayIsGirl, nightIsGirl) -> {
                GamePanel gamePanel = new GamePanel(dayIsGirl, nightIsGirl, () -> {
                    frame.setContentPane(startPanelHolder[0]);
                    frame.revalidate();
                    frame.repaint();
                    startPanelHolder[0].requestFocusInWindow();
                });
                frame.setContentPane(gamePanel);
                frame.revalidate();
                frame.repaint();
                gamePanel.requestFocusInWindow();
            });

            frame.setContentPane(startPanelHolder[0]);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            startPanelHolder[0].requestFocusInWindow();
        });
    }
}
