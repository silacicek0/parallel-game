
package com.parallel.model;

import java.awt.*;

public class Platform {

    public double x, y, width, height;
    public WorldSide side;
    public PlatformType type = PlatformType.NORMAL;

    public boolean broken = false;
    public boolean solidState = true;
    public double phaseAlpha = 1.0;
    public double windOffset = 0.0;

    // Showdown arena düsme değişkenleri
    public int arenaTier = -1;     // 0: zemin, 1: alt, 2: orta, 3: üst
    public boolean falling = false;
    public double fallSpeed = 0.0;

    public Platform(double x, double y, double width, double height, WorldSide side) {
        this(x, y, width, height, side, PlatformType.NORMAL);
    }

    public Platform(double x, double y, double width, double height, WorldSide side, PlatformType type) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.side = side;
        this.type = type;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, (int) width, (int) height);
    }

    public void updateVisuals(double dt, double worldTime) {
        if (falling) {
            fallSpeed += 420.0 * dt;
            y += fallSpeed * dt;
            if (y > 700) {
                broken = true;
            }
            return;
        }

        if (type == PlatformType.PHASE_NIGHT) {
            solidState = (worldTime % 6.0) < 3.5;
            phaseAlpha = solidState ? 1.0 : 0.25;
        } else if (type == PlatformType.UPDRAFT_DAY) {
            windOffset = (windOffset + dt * 90.0) % 70.0;
        }
    }

    public void draw(Graphics2D g) {
        if (broken) {
            return;
        }

        int px = (int) x, py = (int) y, pw = (int) width, ph = (int) height;

        // 1. Kırılabilir blok
        if (type == PlatformType.BREAKABLE) {
            g.setColor(side == WorldSide.DAY ? new Color(180, 83, 9) : new Color(67, 56, 202));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(254, 215, 170));
            g.drawRect(px, py, pw, ph);
            g.setColor(Color.BLACK);
            g.drawLine(px + pw / 3, py, px + pw / 4, py + ph);
            g.drawLine(px + (pw * 2) / 3, py, px + (pw * 3) / 4, py + ph);
            return;
        }

        // 2. Night gizli / katı geçişli platform
        if (type == PlatformType.PHASE_NIGHT) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) phaseAlpha));
            g.setColor(new Color(49, 46, 129));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(167, 139, 250));
            g.fillRect(px, py, pw, 4);
            g.setComposite(old);
            return;
        }

        // 3. Day yukarı hava akımı
        if (type == PlatformType.UPDRAFT_DAY) {
            g.setColor(new Color(14, 165, 233));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(224, 242, 254));
            g.fillRect(px, py, pw, 4);

            g.setColor(new Color(255, 255, 255, 160));
            for (int i = 15; i < pw - 10; i += 25) {
                int lineY = (int) (py - ((windOffset + i) % 70));
                g.drawLine(px + i, lineY, px + i, lineY - 12);
            }
            return;
        }

        // 4. Normal platform
        if (side == WorldSide.DAY) {
            g.setColor(new Color(217, 119, 6));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(253, 224, 71));
            g.fillRect(px, py, pw, 5);
        } else {
            g.setColor(new Color(30, 27, 75));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(56, 189, 248));
            g.fillRect(px, py, pw, 5);
        }
    }
}
