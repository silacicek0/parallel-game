package com.parallel.model;

import java.awt.*;

public class Platform {

    public double x, y, width, height;
    public WorldSide side;
    public PlatformType type = PlatformType.NORMAL;

    public boolean broken = false;
    public boolean solidState = true;  //katı mı saydam mı tutuyor, katı
    public double phaseAlpha = 1.0; //saydamlık

    // Kırılabilir platform gecikme değişkenleri
    public boolean breaking = false;
    public double breakDelay = 1.0;       // bastıktan 1 sn sonra kırılsın 
    public double breakTimer = breakDelay; //gerisayım
    public double respawnDelay = 4.0;     // kırıldıktan 4 sn sonra geri gelsin
    public double respawnTimer = respawnDelay; //gerisayım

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
            fallSpeed += 420.0 * dt; //ivme
            y += fallSpeed * dt;
            if (y > 700) { //ekran 600
                broken = true;
            }
            return;
        }

        if (type == PlatformType.BREAKABLE) {
            if (broken) {
                respawnTimer -= dt;
                if (respawnTimer <= 0.0) {
                    broken = false;
                    breaking = false;
                    breakTimer = breakDelay;
                    respawnTimer = respawnDelay;
                }
                return;
            }

            if (breaking) {
                breakTimer -= dt;
                if (breakTimer <= 0.0) {
                    broken = true;
                    breaking = false;
                    respawnTimer = respawnDelay;
                }
                return;
            }
        }

        if (type == PlatformType.PHASE) {
            solidState = (worldTime % 6.0) < 3.5;
            phaseAlpha = solidState ? 1.0 : 0.25;
        }
    }

    public void draw(Graphics2D g) {
        if (broken) {
            return;
        }

        int px = (int) x, py = (int) y, pw = (int) width, ph = (int) height;

        // 1. Kırılabilir blok
        if (type == PlatformType.BREAKABLE) {
            int shakeOffset = (breaking && !broken) ? (int) (Math.sin(breakTimer * 60) * 3) : 0; // kırılırkenki effect
            g.setColor(side == WorldSide.DAY ? new Color(180, 83, 9) : new Color(67, 56, 202));
            g.fillRect(px + shakeOffset, py, pw, ph);
            g.setColor(breaking ? Color.RED : new Color(254, 215, 170));
            g.drawRect(px + shakeOffset, py, pw, ph);
            g.setColor(Color.BLACK);
            g.drawLine(px + shakeOffset + pw / 3, py, px + shakeOffset + pw / 4, py + ph);
            g.drawLine(px + shakeOffset + (pw * 2) / 3, py, px + shakeOffset + (pw * 3) / 4, py + ph);
            return;
        }

        // 2. Faz (yanıp sönen / katı geçişli) platform
        if (type == PlatformType.PHASE) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) phaseAlpha));
            if (side == WorldSide.DAY) {
                g.setColor(new Color(234, 88, 12));
                g.fillRect(px, py, pw, ph);
                g.setColor(new Color(254, 240, 138));
                g.fillRect(px, py, pw, 4);
            } else {
                g.setColor(new Color(49, 46, 129));
                g.fillRect(px, py, pw, ph);
                g.setColor(new Color(167, 139, 250));
                g.fillRect(px, py, pw, 4);
            }
            g.setComposite(old);
            return;
        }

        // 3. Normal platform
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
