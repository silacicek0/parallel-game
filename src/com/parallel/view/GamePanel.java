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

    // Kapanma ekranindaki ortalanmis RESTART butonu
    private final int restartBtnW = 216;
    private final int restartBtnH = 54;
    private final Rectangle restartBtnBounds = new Rectangle(
            (width - restartBtnW) / 2,
            (height - 225) / 2 + 130,
            restartBtnW,
            restartBtnH
    );
    private boolean hoverRestart = false;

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
                Point p = e.getPoint();

                if (isGameOver()) {
                    if (restartBtnBounds.contains(p)) {
                        hoverRestart = false;
                        setCursor(Cursor.getDefaultCursor());
                        engine.resetGame();
                        requestFocusInWindow();
                        repaint();
                    }
                    return;
                }

                if (hudRenderer.isSoundClicked(p)) {
                    muted = !muted;
                    repaint(); // hud'u tekrar çizer
                } else if (hudRenderer.isResetClicked(p)) {
                    engine.resetGame();
                    requestFocusInWindow(); // focusu klavyeden panele verir
                    repaint();
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean inside = isGameOver() && restartBtnBounds.contains(e.getPoint());
                if (inside != hoverRestart) {
                    hoverRestart = inside;
                    setCursor(inside ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                    repaint(restartBtnBounds.x - 6, restartBtnBounds.y - 4,
                            restartBtnBounds.width + 12, restartBtnBounds.height + 16);
                }
            }
        });

        engine.start(); // donguyu baslatir
    }

    private boolean isGameOver() {
        return gameState != null
                && gameState.winnerSideText != null
                && !gameState.winnerSideText.isEmpty();
    }

    private void syncRestartBounds(int panelW, int panelH) {
        int cardH = 225;
        int cardY = (panelH - cardH) / 2;
        restartBtnBounds.setBounds(
                (panelW - restartBtnW) / 2,
                cardY + 130,
                restartBtnW,
                restartBtnH
        );
    }

    // cizim metodu
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (g instanceof Graphics2D) {
            Graphics2D g2 = (Graphics2D) g;
            syncRestartBounds(getWidth(), getHeight());

            // guncel dunyayı cizer
            renderer.render(g2, getWidth(), getHeight(), dayPlayer, nightPlayer, platforms, orbs, engine, gameState);
            // guncel hud kismini cizer
            int dayLives = (engine != null) ? engine.getDayLives() : 3;
            int nightLives = (engine != null) ? engine.getNightLives() : 3;
            hudRenderer.render(g2, getWidth(), gameState, dayPlayer, nightPlayer, muted, dayLives, nightLives);

            if (isGameOver()) {
                drawWinnerOverlay(g2, getWidth(), getHeight(), gameState.winnerSideText);
            }
        }
    }

    private void drawWinnerOverlay(Graphics2D g2, int width, int height, String winner) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(9, 13, 22, 190));
        g2.fillRect(0, 0, width, height);

        boolean isDay = "DAY".equalsIgnoreCase(winner);
        Color accent = isDay ? new Color(250, 204, 21) : new Color(125, 211, 252);
        Color accentHover = isDay ? new Color(254, 240, 138) : new Color(186, 230, 253);
        Color accentDark = isDay ? new Color(217, 119, 6) : new Color(79, 70, 229);

        int cardW = 420;
        int cardH = 225;
        int cardX = (width - cardW) / 2;
        int cardY = (height - cardH) / 2;

        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRoundRect(cardX + 4, cardY + 8, cardW, cardH, 24, 24);

        g2.setColor(new Color(17, 24, 39, 242));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 24, 24);

        g2.setColor(accent);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(cardX, cardY, cardW, cardH, 24, 24);
        g2.setStroke(new BasicStroke(1f));

        String tag = "MATCH FINISHED";
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(new Color(148, 163, 184));
        int tagW = g2.getFontMetrics().stringWidth(tag);
        g2.drawString(tag, (width - tagW) / 2, cardY + 38);

        String title = winner.toUpperCase() + " WINS!";
        g2.setFont(new Font("SansSerif", Font.BOLD, 38));
        g2.setColor(new Color(0, 0, 0, 170));
        int tw = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, (width - tw) / 2 + 2, cardY + 88);

        g2.setColor(accent);
        g2.drawString(title, (width - tw) / 2, cardY + 86);

        int btnX = restartBtnBounds.x;
        int btnY = restartBtnBounds.y;
        int btnW = restartBtnBounds.width;
        int btnH = restartBtnBounds.height;

        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRoundRect(btnX, btnY + 5, btnW, btnH, 14, 14);

        GradientPaint btnGrad = new GradientPaint(
                btnX, btnY,
                hoverRestart ? accentHover : accent,
                btnX, btnY + btnH,
                hoverRestart ? accent : accentDark);
        g2.setPaint(btnGrad);
        g2.fillRoundRect(btnX, btnY, btnW, btnH, 14, 14);

        g2.setColor(hoverRestart ? new Color(255, 255, 255) : new Color(241, 245, 249));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(btnX, btnY, btnW, btnH, 14, 14);
        g2.setStroke(new BasicStroke(1f));

        String btnText = "RESTART";
        g2.setFont(new Font("SansSerif", Font.BOLD, 20));
        g2.setColor(new Color(15, 23, 42));
        int bw = g2.getFontMetrics().stringWidth(btnText);
        g2.drawString(btnText, btnX + (btnW - bw) / 2, btnY + 34);
    }
}
