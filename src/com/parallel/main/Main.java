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

            StartPanel startPanel = new StartPanel((dayIsGirl, nightIsGirl) -> {
                GamePanel gamePanel = new GamePanel(dayIsGirl, nightIsGirl);
                frame.setContentPane(gamePanel); //yeni pencere açılmıyor, aynı pencerenin içi değişiyor
                frame.revalidate(); //içerik değişti, yerleşimi yeniden hesapla der
                frame.repaint();
                gamePanel.requestFocusInWindow();
            });

            frame.setContentPane(startPanel);
            frame.pack();
            frame.setLocationRelativeTo(null); //ekranın ortasından baslatır
            frame.setVisible(true);
            startPanel.requestFocusInWindow();
        });
    }
}
