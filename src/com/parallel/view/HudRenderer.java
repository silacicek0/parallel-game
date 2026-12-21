package com.parallel.view;

import com.parallel.model.*;
import java.awt.*;

public class HudRenderer {

    // sound ve reset buton konumlarini final seklinde cizer
    private final Rectangle soundButtonBounds = new Rectangle(820, 10, 78, 32);
    private final Rectangle resetButtonBounds = new Rectangle(906, 10, 78, 32);

    // hud alanini cizer
    public void render(Graphics2D g2, int width, GameState state,
            Player dayPlayer, Player nightPlayer, boolean muted,
            int dayLives, int nightLives) {

        int hudHeight = 52;
        int splitX = width / 2;

        // arka plan (gri)
        g2.setColor(new Color(17, 24, 39));
        g2.fillRect(0, 0, width, hudHeight);

        g2.setColor(new Color(75, 85, 99));
        g2.fillRect(0, hudHeight - 2, width, 2);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));

        // Swap durumuna göre sol ve sağ paneldeki oyuncuları eşleştir
        boolean swapped = (state != null && state.worldsSwapped);
        Player leftPlayer = swapped ? nightPlayer : dayPlayer;
        Player rightPlayer = swapped ? dayPlayer : nightPlayer;
        String leftLabel = swapped ? "NIGHT" : "DAY";
        String rightLabel = swapped ? "DAY" : "NIGHT";

        int leftLives = swapped ? nightLives : dayLives;
        int rightLives = swapped ? dayLives : nightLives;

        // wp ve level bilgileri (dogrudan wpOrbs okunuyor)
        g2.setColor(swapped ? new Color(125, 211, 252) : new Color(251, 191, 36));
        g2.drawString(leftLabel + " | WP:" + leftPlayer.wpOrbs + " LV." + leftPlayer.getLevel(), 12, 24);
        g2.setColor(swapped ? new Color(251, 191, 36) : new Color(125, 211, 252));
        g2.drawString(rightLabel + " | WP:" + rightPlayer.wpOrbs + " LV." + rightPlayer.getLevel(), splitX + 12, 24);

        g2.setColor(new Color(248, 113, 113));
        g2.drawString("♥".repeat(Math.max(0, leftLives)), 12, 43);
        g2.drawString("♥".repeat(Math.max(0, rightLives)), splitX + 12, 43);

        // Ozel guc (mor kure) durumu
        String leftSk = leftPlayer.isSpecialUnlocked()
                ? ("SK:" + (leftPlayer.side == WorldSide.DAY ? "Q" : "0"))
                : ("SK:" + leftPlayer.skillOrbs + "/3");
        String rightSk = rightPlayer.isSpecialUnlocked()
                ? ("SK:" + (rightPlayer.side == WorldSide.DAY ? "Q" : "0"))
                : ("SK:" + rightPlayer.skillOrbs + "/3");

        g2.setColor(leftPlayer.isSpecialUnlocked() ? new Color(192, 132, 252) : new Color(156, 163, 175));
        g2.drawString(leftSk, 68, 43);
        g2.setColor(rightPlayer.isSpecialUnlocked() ? new Color(192, 132, 252) : new Color(156, 163, 175));
        g2.drawString(rightSk, splitX + 68, 43);

        double maxMeters = Math.max(dayPlayer.heightMeters, nightPlayer.heightMeters);
        int totalWp = dayPlayer.wpOrbs + nightPlayer.wpOrbs;
        int maxLevel = Math.max(dayPlayer.getLevel(), nightPlayer.getLevel());
        int climbSec = (state != null) ? (int) Math.ceil(state.remainingTime) : 75;

        // bilgiler
        g2.setColor(Color.WHITE);
        g2.drawString(String.format("%.1f m", maxMeters), 148, 31);
        g2.drawString("WP: " + totalWp, 192, 31);
        g2.drawString("LV." + maxLevel, 242, 31);
        g2.drawString("2 P", 278, 31);

        g2.setColor(new Color(74, 222, 128));
        g2.drawString("CLIMB: " + climbSec + "s", 310, 31);

        // Dinamik Alarm Göstergesi
        if (state != null && state.swapAlarmActive) {
            g2.setColor(new Color(248, 113, 113));
            g2.drawString(String.format("ALARM: %.1fs!", state.swapCountdown), 710, 31);
        } else if (state != null && state.swapFeedbackTimer > 0.0 && !state.swapMessage.isEmpty()) {
            boolean isOk = state.swapMessage.startsWith("SWAP OK");
            g2.setColor(isOk ? new Color(74, 222, 128) : new Color(248, 113, 113));
            g2.drawString(state.swapMessage, 625, 31);
        } else if (state != null && state.phase == GamePhase.CLIMB) {
            g2.setColor(new Color(251, 191, 36));
            g2.drawString("ALARM: " + (int) Math.ceil(state.nextSwapTimer) + "s", 710, 31);
        } else {
            g2.setColor(new Color(156, 163, 175));
            g2.drawString("ALARM: --", 710, 31);
        }

        // sound ve mute buttonlarinin basılma durumu
        g2.setColor(muted ? new Color(185, 28, 28) : new Color(55, 65, 81));
        g2.fillRoundRect(soundButtonBounds.x, soundButtonBounds.y,
                soundButtonBounds.width, soundButtonBounds.height, 6, 6);
        g2.setColor(Color.WHITE);
        g2.drawString(muted ? "MUTE" : "SOUND", soundButtonBounds.x + 15, soundButtonBounds.y + 21);

        g2.setColor(new Color(37, 99, 235));
        g2.fillRoundRect(resetButtonBounds.x, resetButtonBounds.y,
                resetButtonBounds.width, resetButtonBounds.height, 6, 6);
        g2.setColor(Color.WHITE);
        g2.drawString("RESET", resetButtonBounds.x + 18, resetButtonBounds.y + 21);
    }

    public boolean isSoundClicked(Point p) {
        return soundButtonBounds.contains(p);
    }

    public boolean isResetClicked(Point p) {
        return resetButtonBounds.contains(p);
    }
}
