package com.parallel.model;

import java.awt.*;

public class SkyHazard {

    public double x;
    public double y;
    public double vx;
    public int width = 34;
    public int height = 22;
    public WorldSide side; // DAY = kuş, NIGHT = baykuş
    public boolean active = true;
    public double wingPhase = 0.0;

    public SkyHazard(double x, double y, double vx, WorldSide side) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.side = side;
    }

    public void update(double dt) {
        x += vx * dt;
        wingPhase += dt * 11.0;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }

    public void draw(Graphics2D g) {
        draw(g, side == WorldSide.NIGHT);
    }

    public void draw(Graphics2D g, boolean drawAsOwl) {
        if (!active) {
            return;
        }
        int cx = (int) x;
        int cy = (int) y;
        int flap = (int) Math.round(Math.sin(wingPhase) * 6);

        if (!drawAsOwl) {
            // Gündüz: Kuş
            g.setColor(new Color(248, 250, 252));
            g.fillOval(cx + 6, cy + 5, 22, 12);
            g.setColor(new Color(245, 158, 11));
            g.fillPolygon(new int[]{cx + 26, cx + 34, cx + 26}, new int[]{cy + 8, cy + 11, cy + 14}, 3);
            g.setColor(new Color(30, 41, 59));
            g.drawLine(cx + 10, cy + 8, cx + 2, cy + 2 + flap);
            g.drawLine(cx + 18, cy + 8, cx + 26, cy + 2 - flap);
        } else {
            // Gece: Baykuş
            g.setColor(new Color(120, 53, 15));
            g.fillOval(cx + 7, cy + 3, 20, 16);
            g.setColor(new Color(254, 240, 138));
            g.fillOval(cx + 11, cy + 7, 5, 5);
            g.fillOval(cx + 18, cy + 7, 5, 5);
            g.setColor(new Color(69, 26, 3));
            g.drawLine(cx + 8, cy + 10, cx, cy + 5 + flap);
            g.drawLine(cx + 26, cy + 10, cx + 34, cy + 5 - flap);
        }
    }
}