package com.parallel.view;

import com.parallel.model.GamePhase;
import com.parallel.model.GameState;
import com.parallel.model.Player;
import java.awt.*;

public class HudRenderer {

    private final Rectangle soundBounds = new Rectangle(380, 12, 74, 28);
    private final Rectangle resetBounds = new Rectangle(462, 12, 74, 28);
    private final Rectangle menuBounds = new Rectangle(544, 12, 74, 28);

    public boolean isSoundClicked(Point p) {
        return soundBounds.contains(p);
    }

    public boolean isResetClicked(Point p) {
        return resetBounds.contains(p);
    }

    public boolean isMenuClicked(Point p) {
        return menuBounds.contains(p);
    }

    public void render(Graphics2D g2, int width, GameState state,
            Player dayPlayer, Player nightPlayer, boolean muted, int dayLives, int nightLives) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawTopButton(g2, soundBounds, muted ? "MUTED" : "SOUND", new Color(30, 41, 59, 225));
        drawTopButton(g2, resetBounds, "RESET", new Color(30, 41, 59, 225));
        drawTopButton(g2, menuBounds, "MENU", new Color(30, 41, 59, 225));

        if (state == null) {
            return;
        }

        if (state.phase == GamePhase.CLIMB) {
            drawClimbHud(g2, width, state, dayPlayer, nightPlayer, dayLives, nightLives);
            return;
        }

        drawDuelSideHud(g2, 20, 12,
                dayPlayer.wpOrbs,
                state.dayBonusHp, state.dayBonusMaxHp,
                new Color(250, 204, 21), new Color(251, 191, 36));

        drawDuelSideHud(g2, width - 270, 12,
                nightPlayer.wpOrbs,
                state.nightBonusHp, state.nightBonusMaxHp,
                new Color(168, 85, 247), new Color(129, 140, 248));
    }

    private void drawClimbHud(Graphics2D g2, int width, GameState state,
            Player dayPlayer, Player nightPlayer, int dayLives, int nightLives) {
        String timeText = String.format("%.0fs", Math.max(0.0, state.remainingTime));
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        int tw = g2.getFontMetrics().stringWidth(timeText);
        int bx = (width - 74) / 2;
        int by = 48;
        g2.setColor(new Color(15, 23, 42, 210));
        g2.fillRoundRect(bx, by, 74, 26, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(timeText, bx + (74 - tw) / 2, by + 18);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));

        String daySkill = (dayPlayer.skillOrbs >= 3)
                ? "SKILL READY"
                : "SK " + dayPlayer.skillOrbs + "/3";
        g2.setColor(new Color(15, 23, 42, 210));
        g2.fillRoundRect(16, 12, 344, 28, 8, 8);
        g2.setColor(new Color(250, 204, 21));
        g2.drawString(String.format("DAY  ♥ %d  |  %.0fm  |  AMMO %d  |",
                dayLives, dayPlayer.heightMeters, dayPlayer.wpOrbs), 26, 30);
        g2.setColor(dayPlayer.skillOrbs >= 3 ? new Color(74, 222, 128) : new Color(192, 132, 252));
        g2.drawString(daySkill, 262, 30);

        String nightSkill = (nightPlayer.skillOrbs >= 3)
                ? "SKILL READY"
                : "SK " + nightPlayer.skillOrbs + "/3";
        g2.setColor(new Color(15, 23, 42, 210));
        g2.fillRoundRect(width - 360, 12, 344, 28, 8, 8);
        g2.setColor(new Color(125, 211, 252));
        g2.drawString(String.format("NIGHT  ♥ %d  |  %.0fm  |  AMMO %d  |",
                nightLives, nightPlayer.heightMeters, nightPlayer.wpOrbs), width - 350, 30);
        g2.setColor(nightPlayer.skillOrbs >= 3 ? new Color(74, 222, 128) : new Color(192, 132, 252));
        g2.drawString(nightSkill, width - 102, 30);
    }

    private void drawTopButton(Graphics2D g2, Rectangle r, String label, Color bg) {
        g2.setColor(bg);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 8, 8);
        g2.setColor(new Color(148, 163, 184));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 8, 8);

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(Color.WHITE);
        int lw = g2.getFontMetrics().stringWidth(label);
        g2.drawString(label, r.x + (r.width - lw) / 2, r.y + 18);
    }

    private void drawDuelSideHud(Graphics2D g2, int x, int y,
            int ammoCount, double bonusHp, double bonusMaxHp,
            Color bonusColor, Color ammoColor) {
        int barW = 250;

        int bonusH = 14;
        g2.setColor(new Color(15, 23, 42, 220));
        g2.fillRoundRect(x, y, barW, bonusH, 6, 6);

        double bonusRatio = (bonusMaxHp > 0.0) ? Math.max(0.0, Math.min(1.0, bonusHp / bonusMaxHp)) : 0.0;
        g2.setColor(bonusColor);
        g2.fillRoundRect(x, y, (int) Math.round(barW * bonusRatio), bonusH, 6, 6);

        g2.setColor(new Color(226, 232, 240));
        g2.drawRoundRect(x, y, barW, bonusH, 6, 6);

        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(Color.WHITE);
        g2.drawString("EXTRA HP: " + (int) Math.ceil(bonusHp), x + 8, y + 11);

        int badgeY = y + bonusH + 5;
        int badgeW = 64;
        int badgeH = 20;
        g2.setColor(new Color(15, 23, 42, 220));
        g2.fillRoundRect(x, badgeY, badgeW, badgeH, 7, 7);
        g2.setColor(new Color(148, 163, 184));
        g2.drawRoundRect(x, badgeY, badgeW, badgeH, 7, 7);

        drawAmmoIcon(g2, x + 9, badgeY + 4, ammoColor);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(Color.WHITE);
        g2.drawString(String.valueOf(Math.max(0, ammoCount)), x + 32, badgeY + 14);
    }

    private void drawAmmoIcon(Graphics2D g2, int x, int y, Color color) {
        g2.setColor(color);
        g2.fillRoundRect(x, y + 3, 11, 6, 3, 3);
        g2.fillOval(x + 7, y + 3, 8, 6);
        g2.setColor(new Color(248, 250, 252));
        g2.fillRect(x - 2, y + 2, 3, 8);
    }
}
