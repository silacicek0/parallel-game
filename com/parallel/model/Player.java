package com.parallel.model;

import java.awt.*;

public class Player {

    public double x, y;
    public double dx, dy;
    public double width = 36, height = 48;
    public boolean isGrounded = false;
    public WorldSide side;
    public int facing = 1;
    
    public int hp = 100;
    public int maxHp = 100;
     
    public double heightMeters;  
    public int wpOrbs;          //yesil küre sayısı 
    public int skillOrbs;       //  mor güç küresi sayısı
    
    // 3. Hafta: Sun Dash (DAY) / Shadow Phase (NIGHT) ve atis bekleme
    public boolean specialActive = false;
    public double specialTimer = 0.0;
    public double specialDuration = 0.35;
    public double specialCooldown = 0.0;
    public double specialCooldownMax = 2.0;
    public double shootCooldown = 0.0;
    public double shootCooldownMax = 0.40;

    public Player(double x, double y, WorldSide side) {
        this.side = side;
        this.facing = (side == WorldSide.DAY) ? 1 : -1;
        reset(x, y);
    }

    public void reset(double startX, double startY) {
        this.x = startX;
        this.y = startY;
        this.dx = 0;
        this.dy = 0;
        this.isGrounded = false;
        this.facing = (side == WorldSide.DAY) ? 1 : -1;

        this.hp = maxHp;
        this.heightMeters = 0;
        this.wpOrbs = 0;
        this.skillOrbs = 0;
        
        this.specialActive = false;
        this.specialTimer = 0.0;
        this.specialCooldown = 0.0;
        this.shootCooldown = 0.0;
    }

     
    public int getLevel() {
        return 1 + (wpOrbs / 3); // her 3 yeşil kürede 1 seviye
    }

    public int getWp() {
        return 10 + (wpOrbs * 5) + ((getLevel() - 1) * 5); // küre + seviye bonusu
    }

    public boolean isSpecialUnlocked() {
        return skillOrbs >= 3; // 3 mor kürede özel güç açılır
    }
    
    public int getShotDamage() {
        int base = (side == WorldSide.DAY) ? 12 : 10;
        return base + (getLevel() - 1) * 3;
    }

    public void activateSpecial() {
        if (specialCooldown > 0.0) {
            return;
        }
        specialActive = true;
        specialTimer = specialDuration;
        specialCooldown = specialCooldownMax;

        if (side == WorldSide.DAY) {
            // Sun Dash: yatay hizli atilma
            dx = facing * 560.0;
            dy = 0.0;
        } else {
            // Shadow Phase: platformlardan gecis
            dy = Math.min(dy, -140.0);
        }
    }
    
    public void updateWeek3Timers(double dt) {
        if (specialActive) {
            specialTimer -= dt;
            if (specialTimer <= 0.0) {
                specialTimer = 0.0;
                specialActive = false;
            }
        }
        if (specialCooldown > 0.0) {
            specialCooldown = Math.max(0.0, specialCooldown - dt);
        }
        if (shootCooldown > 0.0) {
            shootCooldown = Math.max(0.0, shootCooldown - dt);
        }
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, (int) width, (int) height);
    }

    public void draw(Graphics2D g) {
        int px = (int) x, py = (int) y, pw = (int) width, ph = (int) height;

        if (side == WorldSide.DAY) {
            g.setColor(new Color(245, 158, 11));
            g.fillRoundRect(px, py, pw, ph, 10, 10);
            g.setColor(new Color(254, 240, 138));
            g.fillRoundRect(px, py, pw, 8, 8, 8);
            g.setColor(new Color(69, 26, 3));
            g.fillOval(px + 8, py + 14, 6, 8);
            g.fillOval(px + 22, py + 14, 6, 8);
        } else {
            g.setColor(new Color(99, 102, 241));
            g.fillRoundRect(px, py, pw, ph, 10, 10);
            g.setColor(new Color(186, 230, 253));
            g.fillRoundRect(px, py, pw, 8, 8, 8);
            g.setColor(new Color(224, 242, 254));
            g.fillOval(px + 8, py + 14, 6, 8);
            g.fillOval(px + 22, py + 14, 6, 8);
        }
    }
}
