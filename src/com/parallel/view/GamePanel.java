package com.parallel.view;

import com.parallel.engine.*;
import com.parallel.input.*;
import com.parallel.model.*;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.awt.event.*;

public class GamePanel extends JPanel {

    private int width = 1000;
    private int height = 600;

    // oyuncuların ve oyunun verilerini tutan nesneler
    private Player dayPlayer;
    private Player nightPlayer;
    private List<Platform> platforms;
    private WorldRenderer renderer;
    private HudRenderer hudRenderer;
    private InputHandler input;
    private GameEngine engine;
    private List<EnergyOrb> orbs;
    private GameState gameState;

    private boolean muted = false;

    public GamePanel() {
        this(true, true);
    }

    public GamePanel(boolean dayIsGirl, boolean nightIsGirl) {
        setPreferredSize(new Dimension(width, height));
        setFocusable(true); // key listener icin sart!!

        // Karakter boyu 68px oldugu icin platformun ustune tam oturmasi adina 14px yukari cekildi
        double startY = 458.0;

        // baslangic konumlari (StartPanel'den secilen cinsiyetlerle)
        dayPlayer = new Player(180, startY, WorldSide.DAY, dayIsGirl);
        nightPlayer = new Player(680, startY, WorldSide.NIGHT, nightIsGirl);

        // platform ve kureleri olustur
        platforms = new ArrayList<>();
        orbs = new ArrayList<>();
        gameState = new GameState(dayPlayer, nightPlayer, orbs);

        // hud ve dunya cizici nesneler
        hudRenderer = new HudRenderer();
        renderer = new WorldRenderer();
        input = new InputHandler();
        addKeyListener(input);

        // oyun motoru tum model/girdi/durum nesneleriyle kuruldu.
        // her update'den sonra repaint ekranı tekrar yeniler
        engine = new GameEngine(dayPlayer, nightPlayer, input, platforms, orbs, gameState, this::repaint);

        // sound ve reset butonları için mouse adapter
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (hudRenderer.isSoundClicked(e.getPoint())) {
                    muted = !muted;
                    repaint(); // hud'u tekrar çizer
                } else if (hudRenderer.isResetClicked(e.getPoint())) {
                    engine.resetGame();
                    requestFocusInWindow(); // focusu klavyeden panele verir
                    repaint();
                }
            }
        });

        engine.start(); // donguyu baslatir
    }

    // cizim metodu
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (g instanceof Graphics2D) {
            Graphics2D g2 = (Graphics2D) g;
            // guncel dunyayı cizer
            renderer.render(g2, getWidth(), getHeight(), dayPlayer, nightPlayer, platforms, orbs, engine, gameState);
            // guncel hud kismini cizer
            int dayLives = (engine != null) ? engine.getDayLives() : 3;
            int nightLives = (engine != null) ? engine.getNightLives() : 3;
            hudRenderer.render(g2, getWidth(), gameState, dayPlayer, nightPlayer, muted, dayLives, nightLives);

            if (gameState != null && gameState.winnerSideText != null && !gameState.winnerSideText.isEmpty()) {
                drawWinnerOverlay(g2, getWidth(), getHeight(), gameState.winnerSideText);
            }
        }
    }

    private void drawWinnerOverlay(Graphics2D g2, int width, int height, String winner) {
        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRect(0, 0, width, height);

        String title = winner + " WINS!";
        g2.setFont(new Font("SansSerif", Font.BOLD, 36));
        g2.setColor(new Color(250, 204, 21));
        int tw = g2.getFontMetrics().stringWidth(title);  //Yazının piksel olarak gerçek genişliğini (tw) ölçer.
        g2.drawString(title, (width - tw) / 2, height / 2 - 10); //ve onu ortalar

        String sub = "Click RESET to play again";
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.setColor(Color.WHITE);
        int sw = g2.getFontMetrics().stringWidth(sub);
        g2.drawString(sub, (width - sw) / 2, height / 2 + 28);
    }
}
