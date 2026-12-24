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
        if (state != null && state.shakeTimer > 0.0) {
            shakeX = shakeRandom.nextInt(9) - 4;
            shakeY = shakeRandom.nextInt(9) - 4;
        }

        g.translate(shakeX, shakeY);

        boolean isShowdown = (state != null && state.phase == GamePhase.SHOWDOWN);

        if (isShowdown) {
            renderShowdownArena(g, width, height, dayPlayer, nightPlayer, platforms, state, engine);
            g.translate(-shakeX, -shakeY);
            return;
        }

        int halfWidth = width / 2;

        int dayCamY = (engine != null) ? (int) Math.round(engine.getDayCameraY()) : 0;
        int nightCamY = (engine != null) ? (int) Math.round(engine.getNightCameraY()) : 0;

        boolean swapped = (state != null && state.worldsSwapped);
        double t = (state != null) ? state.getSwapProgress() : 0.0;
        double smoothT = (t > 0.83) ? (t - 0.83) / 0.17 : 0.0;

        Color daySky = new Color(125, 211, 252);
        Color nightSky = new Color(10, 15, 35);

        //iki renk arasında doğrusal geçiş yapar.
        Color leftBg = swapped ? lerpColor(nightSky, daySky, smoothT) : lerpColor(daySky, nightSky, smoothT);
        Color rightBg = swapped ? lerpColor(daySky, nightSky, smoothT) : lerpColor(nightSky, daySky, smoothT);

        g.setColor(leftBg);
        g.fillRect(0, 0, halfWidth, height);

        g.setColor(rightBg);
        g.fillRect(halfWidth, 0, width - halfWidth, height);

        int dayX = swapped ? halfWidth : 0;
        int nightX = swapped ? 0 : halfWidth;

        // GÜNDÜZ: Parlak güneş + bulutlar
        g.setColor(new Color(253, 224, 71, 90));
        g.fillOval(dayX + 45, 35, 100, 100);
        g.setColor(new Color(250, 204, 21));
        g.fillOval(dayX + 60, 50, 70, 70);

        g.setColor(new Color(255, 255, 255, 220));
        g.fillOval(dayX + 200, 85, 65, 30);
        g.fillOval(dayX + 225, 70, 50, 32);
        g.fillOval(dayX + 350, 150, 75, 32);
        g.fillOval(dayX + 375, 136, 55, 32);

        // GECE: Yıldızlar + hilal ay
        g.setColor(new Color(255, 255, 255, 200));
        int[][] stars = {{55, 120}, {140, 75}, {230, 140}, {310, 90}, {420, 180},
        {90, 240}, {195, 280}, {360, 260}, {450, 110}, {280, 210}};
        for (int[] s : stars) {
            g.fillOval(nightX + s[0], s[1], 3, 3);
        }
        g.setColor(new Color(241, 245, 249));
        g.fillOval(nightX + halfWidth - 130, 50, 65, 65);
        g.setColor(swapped ? leftBg : rightBg);
        g.fillOval(nightX + halfWidth - 112, 42, 58, 58);

        g.setColor(Color.WHITE);
        g.drawLine(halfWidth, 0, halfWidth, height);

        g.setColor(new Color(217, 119, 6));
        g.fillRect(0, 600 - dayCamY, halfWidth, Math.max(0, height - (600 - dayCamY)));

        g.setColor(new Color(30, 27, 75));
        g.fillRect(halfWidth, 600 - nightCamY, width - halfWidth, Math.max(0, height - (600 - nightCamY)));

        //mevcut çizim sınırı alanını yedekler.
        Shape oldClip = g.getClip();

        // Sol panel
        //Sol yarıya çizilen bir şeyn sağ yarıya taşmasını engeller.
        g.setClip(0, 0, halfWidth, height);
        g.translate(0, -dayCamY);
        drawWorldEntities(g, platforms, orbs, dayPlayer, nightPlayer, WorldSide.DAY, swapped, engine);
        g.translate(0, dayCamY);

        // Sag panel
        g.setClip(halfWidth, 0, width - halfWidth, height);
        g.translate(0, -nightCamY);
        drawWorldEntities(g, platforms, orbs, dayPlayer, nightPlayer, WorldSide.NIGHT, swapped, engine);
        g.translate(0, nightCamY);

        // Swap durumuna göre maskeyi oyuncunun O AN bulunduğu panele çiz
        if (state != null && state.dayBlindTimer > 0.0 && dayPlayer != null) {
            int maskClipX = swapped ? halfWidth : 0;
            int maskCamY = swapped ? nightCamY : dayCamY;
            g.setClip(maskClipX, 0, halfWidth, height);
            drawVisionMask(g, maskClipX, halfWidth, height,
                    (float) (dayPlayer.x + 18), (float) (dayPlayer.y - maskCamY + 24), Color.BLACK);
        }

        if (state != null && state.nightFlashTimer > 0.0 && nightPlayer != null) {
            int maskClipX = swapped ? 0 : halfWidth;
            int maskCamY = swapped ? dayCamY : nightCamY;
            g.setClip(maskClipX, 0, halfWidth, height);
            drawVisionMask(g, maskClipX, halfWidth, height,
                    (float) (nightPlayer.x + 18), (float) (nightPlayer.y - maskCamY + 24), Color.WHITE);
        }

        g.setClip(oldClip);

        if (state != null && state.swapAlarmActive) {
            drawSwapAlarmOverlay(g, width, state);
        }

        if (state != null && !state.swapAlarmActive && state.swapFeedbackTimer > 0.0 && !state.swapMessage.isEmpty()) {
            drawSwapFeedbackBanner(g, width, state.swapMessage);
        }

        g.translate(-shakeX, -shakeY);
    }

    private Color lerpColor(Color a, Color b, double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        int r = (int) (a.getRed() + (b.getRed() - a.getRed()) * t);
        int g = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, g, bl);
    }

    private void drawVisionMask(Graphics2D g, int clipX, int width, int height,
            float centerX, float centerY, Color maskColor) {
        float radius = 115f; //karakter etrafında görüşün açık kalacağı dairenin yarıçapı
        float[] dist = {0.0f, 0.55f, 1.0f};
        Color[] colors = {
            new Color(maskColor.getRed(), maskColor.getGreen(), maskColor.getBlue(), 0),
            new Color(maskColor.getRed(), maskColor.getGreen(), maskColor.getBlue(), 210),
            new Color(maskColor.getRed(), maskColor.getGreen(), maskColor.getBlue(), 248)
        };
        RadialGradientPaint paint = new RadialGradientPaint(centerX, centerY, radius, dist, colors);
        Paint oldPaint = g.getPaint();
        g.setPaint(paint);
        g.fillRect(clipX, 0, width, height);
        g.setPaint(oldPaint);
    }

    private void drawWorldEntities(Graphics2D g,
            List<Platform> platforms, List<EnergyOrb> orbs,
            Player dayPlayer, Player nightPlayer,
            WorldSide panelSide, boolean swapped, GameEngine engine) {

        if (platforms != null) {
            for (Platform platform : platforms) {
                if (platform.side == panelSide) {
                    platform.draw(g);
                }
            }
        }

        if (orbs != null) {
            for (EnergyOrb orb : orbs) {
                if (!orb.collected && orb.side == panelSide) {
                    orb.draw(g);
                }
            }
        }

        if (engine != null && engine.getSkyHazards() != null) {
            boolean panelIsNight = (panelSide == WorldSide.DAY) ? swapped : !swapped;
            for (SkyHazard hazard : engine.getSkyHazards()) {
                if (hazard.active && hazard.side == panelSide) {
                    hazard.draw(g, panelIsNight);
                }
            }
        }

        if (dayPlayer != null) {
            boolean inLeft = dayPlayer.x < 500.0;
            if ((panelSide == WorldSide.DAY && inLeft) || (panelSide == WorldSide.NIGHT && !inLeft)) {
                dayPlayer.draw(g);
            }
        }
        if (nightPlayer != null) {
            boolean inLeft = nightPlayer.x < 500.0;
            if ((panelSide == WorldSide.DAY && inLeft) || (panelSide == WorldSide.NIGHT && !inLeft)) {
                nightPlayer.draw(g);
            }
        }

        if (engine != null && engine.isWpPopupActive()) {
            double popupX = engine.getWpPopupX();
            boolean isDayPopup = popupX < 500.0;
            if ((panelSide == WorldSide.DAY && isDayPopup) || (panelSide == WorldSide.NIGHT && !isDayPopup)) {
                float alpha = (float) engine.getWpPopupAlpha();
                int px = (int) popupX;
                int py = (int) (engine.getWpPopupY() - (1.0f - alpha) * 26);

                Composite oldComp = g.getComposite();
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

                g.setColor(new Color(74, 222, 128, 120));
                g.fillOval(px - 10, py - 10, 38, 38);

                g.setFont(new Font("SansSerif", Font.BOLD, 14));
                g.setColor(engine.getLastWpGain() > 0 ? new Color(22, 163, 74) : new Color(192, 132, 252));
                String text = (engine.getLastWpGain() > 0) ? "+1 WP" : "+1 SKILL";
                g.drawString(text, px - 14, py - 12);

                g.setComposite(oldComp);
            }
        }
    }

    private void renderShowdownArena(Graphics2D g, int width, int height,
            Player dayPlayer, Player nightPlayer,
            List<Platform> platforms, GameState state, GameEngine engine) {

        g.setColor(new Color(28, 28, 36));
        g.fillRect(0, 0, width, height);

        int cx = width / 2;
        int cy = 195;
        g.setColor(new Color(250, 204, 21));
        g.fillOval(cx - 65, cy - 65, 130, 130);
        g.setColor(Color.BLACK);
        g.fillOval(cx - 42, cy - 55, 118, 118);

        for (Platform plat : platforms) {
            plat.draw(g);
        }

        dayPlayer.draw(g);
        nightPlayer.draw(g);

        for (Projectile proj : state.projectiles) {
            proj.draw(g);
        }
        for (Projectile.HitEffect hit : state.hitEffects) {
            hit.draw(g);
        }

        drawShowdownHud(g, width, dayPlayer, nightPlayer, state, engine);
    }

    private void drawShowdownHud(Graphics2D g, int width, Player dayPlayer, Player nightPlayer,
            GameState state, GameEngine engine) {
        int topY = 66;

        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(new Color(250, 204, 21));
        String header = "FINAL SHOWDOWN";
        int hw = g.getFontMetrics().stringWidth(header);
        g.drawString(header, (width - hw) / 2, topY + 16);

        if (state.collapsedTiers <= 3) {
            int nextCollapseIn = Math.max(1, (int) state.COLLAPSE_INTERVAL - (int) (state.showdownElapsed % state.COLLAPSE_INTERVAL));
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

        if (engine != null) {
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(254, 240, 138));
            g.drawString("WEAPON [S]: " + engine.getDayWeaponName() + " | WP: " + dayPlayer.wpOrbs, 28, topY + 38);

            g.setColor(new Color(186, 230, 253));
            String nightWText = "WEAPON [↓]: " + engine.getNightWeaponName() + " | WP: " + nightPlayer.wpOrbs;
            int nw = g.getFontMetrics().stringWidth(nightWText);
            g.drawString(nightWText, width - 28 - nw, topY + 38);
        }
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
        int boxW = 480;
        int boxH = 112;
        int boxX = (width - boxW) / 2;
        int boxY = 66;

        // Yanıp sönme (pulse) efekti için zaman bazlı değer
        boolean pulse = ((System.currentTimeMillis() / 220) % 2) == 0;

        // Arka plan kutusu
        g.setColor(new Color(127, 29, 29, 235));
        g.fillRoundRect(boxX, boxY, boxW, boxH, 16, 16);
        g.setColor(pulse ? new Color(250, 204, 21) : new Color(248, 113, 113));
        g.setStroke(new BasicStroke(3f));
        g.drawRoundRect(boxX, boxY, boxW, boxH, 16, 16);
        g.setStroke(new BasicStroke(1f));

        // Başlık
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(Color.WHITE);
        String title = "PRESS TO SWAP WORLDS!";
        int titleW = g.getFontMetrics().stringWidth(title);
        g.drawString(title, boxX + (boxW - titleW) / 2, boxY + 24);

        // Süre barı
        int barX = boxX + 24;
        int barY = boxY + 34;
        int barW = boxW - 48;
        int barH = 10;
        double ratio = Math.max(0.0, Math.min(1.0, state.swapCountdown / state.SWAP_DURATION));

        g.setColor(new Color(69, 10, 10));
        g.fillRoundRect(barX, barY, barW, barH, 5, 5);
        g.setColor(new Color(250, 204, 21));
        g.fillRoundRect(barX, barY, (int) (barW * ratio), barH, 5, 5);

        // DAY [E] büyük tuş kutusu
        drawKeyPrompt(g, barX, boxY + 54, 195, 44, "E", "DAY", state.daySwapReady,
                new Color(251, 191, 36), pulse);

        // NIGHT [ENTER] büyük tuş kutusu
        drawKeyPrompt(g, barX + barW - 195, boxY + 54, 195, 44, "ENTER", "NIGHT", state.nightSwapReady,
                new Color(125, 211, 252), pulse);
    }

    private void drawKeyPrompt(Graphics2D g, int x, int y, int w, int h,
            String keyText, String label, boolean ready, Color accentColor, boolean pulse) {

        Color bg = ready ? new Color(22, 163, 74) : (pulse ? accentColor : new Color(31, 41, 55));
        Color fg = ready ? Color.WHITE : (pulse ? Color.BLACK : Color.WHITE);

        // Tuş gölgesi (klavye tuşu hissi için)
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRoundRect(x, y + 4, w, h, 10, 10);

        // Tuş gövdesi
        g.setColor(bg);
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 10, 10);
        g.setStroke(new BasicStroke(1f));

        // Tuş üzerindeki yazı
        g.setColor(fg);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        String mainText = ready ? ("[" + keyText + "] READY ✓") : ("PRESS [" + keyText + "]");
        int tw = g.getFontMetrics().stringWidth(mainText);
        g.drawString(mainText, x + (w - tw) / 2, y + 22);

        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        int lw = g.getFontMetrics().stringWidth(label);
        g.drawString(label, x + (w - lw) / 2, y + 37);
    }

    private void drawSwapFeedbackBanner(Graphics2D g, int width, String message) {
        int boxW = 360;
        int boxH = 52;
        int boxX = (width - boxW) / 2;
        int boxY = 76;

        boolean isOk = message.startsWith("SWAP OK");
        g.setColor(isOk ? new Color(22, 163, 74, 230) : new Color(185, 28, 28, 235));
        g.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g.setStroke(new BasicStroke(1f));

        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        int tw = g.getFontMetrics().stringWidth(message);
        g.drawString(message, boxX + (boxW - tw) / 2, boxY + 32);
    }
}
