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

    private Player dayPlayer;
    private Player nightPlayer;
    private List<Platform> platforms;
    private WorldRenderer renderer;
    private HudRenderer hudRenderer;
    private InputHandler input;
    private GameEngine engine;
    private List<EnergyOrb> orbs;
    private GameState gameState;
    private Runnable onBackToMenu;

    private boolean muted = false;

    private final int btnW = 180;
    private final int btnH = 50;
    private final Rectangle restartBtnBounds = new Rectangle();
    private final Rectangle menuBtnBounds = new Rectangle();
    private boolean hoverRestart = false;
    private boolean hoverMenu = false;

    public GamePanel() {
        this(true, true, null);
    }

    public GamePanel(boolean dayIsGirl, boolean nightIsGirl) {
        this(dayIsGirl, nightIsGirl, null);
    }

    public GamePanel(boolean dayIsGirl, boolean nightIsGirl, Runnable onBackToMenu) {
        this.onBackToMenu = onBackToMenu;
        setPreferredSize(new Dimension(width, height));
        setFocusable(true);

        double startY = 458.0;

        dayPlayer = new Player(180, startY, WorldSide.DAY, dayIsGirl);
        nightPlayer = new Player(680, startY, WorldSide.NIGHT, nightIsGirl);

        platforms = new ArrayList<>();
        orbs = new ArrayList<>();
        gameState = new GameState(dayPlayer, nightPlayer, orbs);

        hudRenderer = new HudRenderer();
        renderer = new WorldRenderer();
        input = new InputHandler();
        addKeyListener(input);

        engine = new GameEngine(dayPlayer, nightPlayer, input, platforms, orbs, gameState, this::repaint);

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
                    } else if (menuBtnBounds.contains(p)) {
                        goBackToMenu();
                    }
                    return;
                }

                if (hudRenderer.isSoundClicked(p)) {
                    muted = !muted;
                    repaint();
                } else if (hudRenderer.isResetClicked(p)) {
                    engine.resetGame();
                    requestFocusInWindow();
                    repaint();
                } else if (hudRenderer.isMenuClicked(p)) {
                    goBackToMenu();
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean overR = isGameOver() && restartBtnBounds.contains(e.getPoint());
                boolean overM = isGameOver() && menuBtnBounds.contains(e.getPoint());
                if (overR != hoverRestart || overM != hoverMenu) {
                    hoverRestart = overR;
                    hoverMenu = overM;
                    setCursor((overR || overM) ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                    repaint();
                }
            }
        });

        engine.start();
    }

    private void goBackToMenu() {
        hoverRestart = false;
        hoverMenu = false;
        setCursor(Cursor.getDefaultCursor());
        if (engine != null) {
            engine.stop();
        }
        if (onBackToMenu != null) {
            onBackToMenu.run();
        }
    }

    private boolean isGameOver() {
        return gameState != null
                && gameState.winnerSideText != null
                && !gameState.winnerSideText.isEmpty();
    }

    private void syncOverlayButtons(int panelW, int panelH) {
        int cardH = 225;
        int cardY = (panelH - cardH) / 2;
        int gap = 16;
        int totalW = btnW * 2 + gap;
        int startX = (panelW - totalW) / 2;
        restartBtnBounds.setBounds(startX, cardY + 132, btnW, btnH);
        menuBtnBounds.setBounds(startX + btnW + gap, cardY + 132, btnW, btnH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (g instanceof Graphics2D) {
            Graphics2D g2 = (Graphics2D) g;
            syncOverlayButtons(getWidth(), getHeight());

            renderer.render(g2, getWidth(), getHeight(), dayPlayer, nightPlayer, platforms, orbs, engine, gameState);
            int dayLives = (engine != null) ? engine.getDayLives() : 5;
            int nightLives = (engine != null) ? engine.getNightLives() : 5;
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

        int cardW = 440;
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

        drawOverlayButton(g2, restartBtnBounds, "RESTART", hoverRestart, accent, accentHover, accentDark, new Color(15, 23, 42));
        drawOverlayButton(g2, menuBtnBounds, "MAIN MENU", hoverMenu,
                new Color(51, 65, 85), new Color(71, 85, 105), new Color(30, 41, 59), Color.WHITE);
    }

    private void drawOverlayButton(Graphics2D g2, Rectangle r, String text, boolean hover,
            Color c1, Color c1Hover, Color c2, Color fg) {
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRoundRect(r.x, r.y + 5, r.width, r.height, 14, 14);

        GradientPaint gp = new GradientPaint(
                r.x, r.y, hover ? c1Hover : c1,
                r.x, r.y + r.height, hover ? c1 : c2);
        g2.setPaint(gp);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 14, 14);

        g2.setColor(hover ? Color.WHITE : new Color(226, 232, 240));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 14, 14);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.setColor(fg);
        int bw = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, r.x + (r.width - bw) / 2, r.y + 31);
    }
}
