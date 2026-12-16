package com.parallel.model;

import java.awt.*;

public class Player {

    public double x, y;
    public double dx, dy;
    public double width = 36, height = 48;
    public boolean isGrounded = false;
    public WorldSide side;
    public int facing = 1; // bakis yonu: 1 sag, -1 sol

    public double heightMeters;  
    public int wpOrbs;          // yesil kure sayisi
    public int skillOrbs;       // mor guc kuresi sayisi
    
    // Showdown 100 HP barlari icin
    public int hp = 100;
    public final int maxHp = 100;
    
    // Ozel yetenekler (3 mor kurede acilir: DAY -> Double Jump, NIGHT -> Dash)
    public boolean hasDoubleJumped = false;
    public boolean specialActive = false;
    public double specialTimer = 0.0;
    public double specialDuration = 0.25;
    public double specialCooldown = 0.0;
    public double specialCooldownMax = 1.5;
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
        
        this.hasDoubleJumped = false;
        this.specialActive = false;
        this.specialTimer = 0.0;
        this.specialCooldown = 0.0;
        this.shootCooldown = 0.0;
    }

    public int getLevel() {
        return 1 + (wpOrbs / 3); // her 3 yesil kurede 1 seviye
    }

    public int getWp() {
        return 10 + (wpOrbs * 5) + ((getLevel() - 1) * 5); // kure + seviye bonusu
    }

    public boolean isSpecialUnlocked() {
        return skillOrbs >= 3; // 3 mor kurede ozel yetenek acilir
    }
    
    public int getShotDamage() {
        int base = (side == WorldSide.DAY) ? 12 : 10;
        return base + (getLevel() - 1) * 3;
    }

    public void activateSpecial(double jumpSpeed) {
        if (!isSpecialUnlocked() || specialCooldown > 0.0) {
            return;
        }

        if (side == WorldSide.DAY) {
            // DAY: Havadayken ikinci kez ziplama (Double Jump)
            if (!isGrounded && !hasDoubleJumped) {
                dy = jumpSpeed;
                hasDoubleJumped = true;
                specialActive = true;
                specialTimer = specialDuration;
                specialCooldown = 0.3;
            }
        } else {
            // NIGHT: Yana hizli kayis (Dash)
            specialActive = true;
            specialTimer = specialDuration;
            specialCooldown = specialCooldownMax;
            dx = facing * 620.0;
            dy = 0.0;
        }
    }
    
    public void updateWeek3Timers(double dt) {
        if (isGrounded) {
            hasDoubleJumped = false;
        }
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
