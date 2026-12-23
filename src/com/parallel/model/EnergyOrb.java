package com.parallel.model;

import java.awt.*;

public class EnergyOrb {

    public double x, y;
    public int size = 18;
    public boolean collected = false;
    public WorldSide side;
    public OrbType type;

    public EnergyOrb(double x, double y, WorldSide side, OrbType type) {
        this.x = x;
        this.y = y;
        this.side = side;
        this.type = type;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, size, size);
    }

    public void draw(Graphics2D g) {
        if (collected) {
            return;
        }

        if (type == OrbType.WP_ORB) {
            // yesil
            g.setColor(new Color(34, 197, 94)); //yesil rengi
            g.fillOval((int) x, (int) y, size, size);
            g.setColor(new Color(187, 247, 208)); //yesilin parlaması
            g.fillOval((int) x + 4, (int) y + 4, 6, 6);
        } else {
            // mor (SKILL_ORB + hileli SUN_CRYSTAL / MOON_ORB hepsi ayni mor)
            g.setColor(new Color(168, 85, 247)); //mor rengi
            g.fillOval((int) x, (int) y, size + 2, size + 2);
            g.setColor(new Color(243, 232, 255)); //morun parlaması
            g.fillOval((int) x + 5, (int) y + 5, 6, 6);
        }
    }
}
