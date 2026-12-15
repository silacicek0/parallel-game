package com.parallel.view;

import com.parallel.engine.*;
import com.parallel.model.*;
import java.awt.*;
import java.util.List;
import java.util.Random;

public class WorldRenderer {

    private final Random shakeRandom = new Random();

    public void render(Graphics2D g, int width, int height,
            Player dayPlayer, Player nightPlayer,
            List<Platform> platforms, List<EnergyOrb> orbs,
            GameEngine engine, GameState state) {

        int shakeX = 0;
        int shakeY = 0;
        if (state != null) {
            state.updateEffects(0.016);
            if (state.shakeTimer > 0.0) {
                shakeX = shakeRandom.nextInt(9) - 4;
                shakeY = shakeRandom.nextInt(9) - 4;
            }
        }

        g.translate(shakeX, shakeY);

        boolean isShowdown = (state != null && state.phase == GamePhase.SHOWDOWN);

        if (isShowdown) {
            renderShowdownArena(g, width, height, dayPlayer, nightPlayer, platforms, state);
            g.translate(-shakeX, -shakeY);
            return;
        }

        int halfWidth = width / 2;

        int dayCamY = (engine != null) ? (int) Math.round(engine.getDayCameraY()) : 0;
        int nightCamY = (engine != null) ? (int) Math.round(engine.getNightCameraY()) : 0;

        //gündüz
        g.setColor(new Color(186, 230, 253));
        g.fillRect(0, 0, halfWidth, height);

        g.setColor(new Color(250, 204, 21));
        g.fillOval(60, 50, 70, 70);

        //gece
        g.setColor(new Color(15, 23, 42));
        g.fillRect(halfWidth, 0, width - halfWidth, height);

        g.setColor(new Color(241, 245, 249));
        g.fillOval(width - 130, 50, 65, 65);

        g.setColor(Color.WHITE);
        g.drawLine(halfWidth, 0, halfWidth, height);

        g.setColor(new Color(217, 119, 6));
        g.fillRect(0, 600 - dayCamY, halfWidth, Math.max(0, height - (600 - dayCamY)));

        g.setColor(new Color(30, 27, 75));
        g.fillRect(halfWidth, 600 - nightCamY, width - halfWidth, Math.max(0, height - (600 - nightCamY)));

        Shape oldClip = g.getClip();
        double animTime = System.nanoTime() / 1_000_000_000.0;

        //  day  kamerasına göre kayar
        g.setClip(0, 0, halfWidth, height);
        g.translate(0, -dayCamY);
        drawWorldEntities(g, platforms, orbs, dayPlayer, nightPlayer, WorldSide.DAY, engine, animTime);
        g.translate(0, dayCamY);

        // night kamerasına göre kayar
        g.setClip(halfWidth, 0, width - halfWidth, height);
        g.translate(0, -nightCamY);
        drawWorldEntities(g, platforms, orbs, dayPlayer, nightPlayer, WorldSide.NIGHT, engine, animTime);
        g.translate(0, nightCamY);

        g.setClip(oldClip);

        //  ALARM 
        if (state != null && state.swapAlarmActive) {
            drawSwapAlarmOverlay(g, width, state);
        }

        g.translate(-shakeX, -shakeY);
    }

    private void drawWorldEntities(Graphics2D g,
            List<Platform> platforms, List<EnergyOrb> orbs,
            Player dayPlayer, Player nightPlayer,
            WorldSide side, GameEngine engine, double animTime) {

        if (platforms != null) {
            for (Platform platform : platforms) {
                if (platform.side == side) {
                    platform.updateVisuals(0.016, animTime);
                    platform.draw(g);
                }
            }
        }

        if (orbs != null) {
            for (EnergyOrb orb : orbs) {
                if (!orb.collected && orb.side == side) {
                    orb.draw(g);
                }
            }
        }

        if (side == WorldSide.DAY && dayPlayer != null) {
            dayPlayer.draw(g);
        } else if (side == WorldSide.NIGHT && nightPlayer != null) {
            nightPlayer.draw(g);
        }

        if (engine != null && engine.isWpPopupActive()) {
            double popupX = engine.getWpPopupX();
            boolean isDayPopup = popupX < 500.0;
            if ((side == WorldSide.DAY && isDayPopup) || (side == WorldSide.NIGHT && !isDayPopup)) {
                float alpha = (float) engine.getWpPopupAlpha();
                int px = (int) popupX;
                int py = (int) (engine.getWpPopupY() - (1.0f - alpha) * 26);

                Composite oldComp = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

                g.setColor(new Color(74, 222, 128, 120));
                g.fillOval(px - 10, py - 10, 38, 38);

                g.setFont(new Font("SansSerif", Font.BOLD, 14));
                g.setColor(engine.getLastWpGain() > 0 ? new Color(22, 163, 74) : new Color(192, 132, 252));
                String text = (engine.getLastWpGain() > 0) ? ("+" + engine.getLastWpGain() + " WP") : "+1 SKILL";
                g.drawString(text, px - 14, py - 12);

                g.setComposite(oldComp);
            }
        }
    }

    // FINAL SHOWDOWN ARENASI
    private void renderShowdownArena(Graphics2D g, int width, int height,
            Player dayPlayer, Player nightPlayer,
            List<Platform> platforms, GameState state) {

        state.prepareShowdownArena(platforms);
        state.updateShowdownCollapse(0.016, platforms);

        g.setColor(new Color(28, 28, 36));
        g.fillRect(0, 0, width, height);

        //tutulma
        int cx = width / 2;
        int cy = 195;
        g.setColor(new Color(250, 204, 21));
        g.fillOval(cx - 65, cy - 65, 130, 130);
        g.setColor(Color.BLACK);
        g.fillOval(cx - 42, cy - 55, 118, 118);

        // arena platformları 
        double animTime = System.nanoTime() / 1_000_000_000.0;
        for (Platform plat : platforms) {
            plat.updateVisuals(0.016, animTime);
            plat.draw(g);
        }

        dayPlayer.draw(g);
        nightPlayer.draw(g);

        // mermiler ve vuruş efektleri
        for (Projectile proj : state.projectiles) {
            proj.draw(g);
        }
        for (Projectile.HitEffect hit : state.hitEffects) {
            hit.draw(g);
        }

        // 6. Üst Arena Başlığı, Çökme Sayacı ve 100 HP Barları
        drawShowdownHud(g, width, dayPlayer, nightPlayer, state);
    }

    private void drawShowdownHud(Graphics2D g, int width, Player dayPlayer, Player nightPlayer, GameState state) {
        int topY = 66;

        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(new Color(250, 204, 21));
        String header = "FINAL SHOWDOWN";
        int hw = g.getFontMetrics().stringWidth(header);
        g.drawString(header, (width - hw) / 2, topY + 16);

        if (state.collapsedTiers <= 3) {
            int nextCollapseIn = Math.max(1, 10 - (int) (state.showdownElapsed % 10.0));
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(248, 113, 113));
            String sub = "ARENA COLLAPSE IN: " + nextCollapseIn + "s";
            int sw = g.getFontMetrics().stringWidth(sub);
            g.drawString(sub, (width - sw) / 2, topY + 34);
        }

        drawPlayerHpBar(g, 28, topY, 280, 22, "DAY", dayPlayer.hp, dayPlayer.maxHp,
                new Color(245, 158, 11), false);

        drawPlayerHpBar(g, width - 308, topY, 280, 22, "NIGHT", nightPlayer.hp, nightPlayer.maxHp,
                new Color(99, 102, 241), true);
    }

    private void drawPlayerHpBar(Graphics2D g, int x, int y, int w, int h,
            String label, int hp, int maxHp, Color barColor, boolean alignRight) {

        int safeHp = Math.max(0, Math.min(maxHp, hp));
        double ratio = (double) safeHp / maxHp;
        int fillW = (int) (w * ratio);

        g.setColor(new Color(17, 24, 39, 220));
        g.fillRoundRect(x, y, w, h, 8, 8);

        g.setColor(safeHp > 30 ? barColor : new Color(220, 38, 38));
        if (alignRight) {
            g.fillRoundRect(x + (w - fillW), y, fillW, h, 8, 8);
        } else {
            g.fillRoundRect(x, y, fillW, h, 8, 8);
        }

        g.setColor(Color.WHITE);
        g.drawRoundRect(x, y, w, h, 8, 8);

        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        String hpText = label + " HP: " + safeHp + " / " + maxHp;
        int tw = g.getFontMetrics().stringWidth(hpText);
        g.drawString(hpText, x + (w - tw) / 2, y + 15);
    }

    private void drawSwapAlarmOverlay(Graphics2D g, int width, GameState state) {
        int boxW = 460;
        int boxH = 92;
        int boxX = (width - boxW) / 2;
        int boxY = 66;

        g.setColor(new Color(127, 29, 29, 225));
        g.fillRoundRect(boxX, boxY, boxW, boxH, 14, 14);
        g.setColor(new Color(248, 113, 113));
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(boxX, boxY, boxW, boxH, 14, 14);
        g.setStroke(new BasicStroke(1f));

        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(Color.WHITE);
        String title = "ALARM! WORLDS ARE SWAPPING";
        int titleW = g.getFontMetrics().stringWidth(title);
        g.drawString(title, boxX + (boxW - titleW) / 2, boxY + 25);

        int barX = boxX + 24;
        int barY = boxY + 35;
        int barW = boxW - 48;
        int barH = 12;
        double ratio = Math.max(0.0, Math.min(1.0, state.swapCountdown / state.SWAP_DURATION));

        g.setColor(new Color(69, 10, 10));
        g.fillRoundRect(barX, barY, barW, barH, 6, 6);
        g.setColor(new Color(250, 204, 21));
        g.fillRoundRect(barX, barY, (int) (barW * ratio), barH, 6, 6);

        g.setFont(new Font("SansSerif", Font.BOLD, 12));

        g.setColor(state.daySwapReady ? new Color(34, 197, 94) : new Color(251, 191, 36));
        String dayStatus = state.daySwapReady ? "DAY [E]: READY ✓" : "DAY [E]: WAITING...";
        g.drawString(dayStatus, barX, boxY + 72);

        g.setColor(state.nightSwapReady ? new Color(34, 197, 94) : new Color(125, 211, 252));
        String nightStatus = state.nightSwapReady ? "NIGHT [ENTER]: READY ✓" : "NIGHT [ENTER]: WAITING...";
        int nightW = g.getFontMetrics().stringWidth(nightStatus);
        g.drawString(nightStatus, barX + barW - nightW, boxY + 72);
    }
}
