package com.parallel.model;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;

public class Player {

    public double x, y;
    public double dx, dy;
    public double width = 44, height = 54;
    public boolean isGrounded = false;
    public WorldSide side;
    public int facing = 1; // bakis yonu: 1 sag, -1 sol
    public boolean isGirl = true;

    public double heightMeters;
    public int wpOrbs;
    public int skillOrbs;

    public int hp = 100;
    public final int maxHp = 100;

    public boolean hasDoubleJumped = false;
    public boolean specialActive = false;
    public double specialTimer = 0.0;
    public double specialDuration = 0.25;
    public double specialCooldown = 0.0;
    public double specialCooldownMax = 1.5;
    public double shootCooldown = 0.0;
    public double shootCooldownMax = 0.40;

    private BufferedImage imgFront;
    private BufferedImage imgRight;
    private BufferedImage imgLeft;

    public Player(double x, double y, WorldSide side) {
        this(x, y, side, true);
    }

    public Player(double x, double y, WorldSide side, boolean isGirl) {
        this.side = side;
        this.isGirl = isGirl;
        this.facing = (side == WorldSide.DAY) ? 1 : -1;
        reset(x, y);
        loadSprites();
    }

    public void setGender(boolean isGirl) {
        this.isGirl = isGirl;
        loadSprites();
    }

    private void loadSprites() {
        String sidePrefix = (side == WorldSide.DAY) ? "day" : "night";
        String genderPrefix = isGirl ? "girl" : "boy";
        String prefix = sidePrefix + "_" + genderPrefix + "_";

        imgFront = loadImage(prefix + "front.png");
        imgRight = loadImage(prefix + "right.png");
        imgLeft = loadImage(prefix + "left.png");
    }

    private BufferedImage loadImage(String fileName) {
        try {
            // 1. Önce classpath (src/images veya resources/images) içinden ara
            URL url = Player.class.getResource("/images/" + fileName);
            if (url != null) {
                return ImageIO.read(url);
            }
            // 2. Bulamazsa doğrudan proje klasöründeki alternatif yollardan ara
            String[] paths = {
                "src/images/" + fileName,
                "src/main/resources/images/" + fileName,
                "images/" + fileName
            };
            for (String p : paths) {
                File f = new File(p);
                if (f.exists()) {
                    return ImageIO.read(f);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // sessizce yedek cizime dus
        }
        return null;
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
        return 1 + (wpOrbs / 3);
    }

    public int getWp() {
        return wpOrbs;
    }

    public boolean isSpecialUnlocked() {
        return skillOrbs >= 3;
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
            if (!isGrounded && !hasDoubleJumped) {
                dy = jumpSpeed;
                hasDoubleJumped = true;
                specialActive = true;
                specialTimer = specialDuration;
                specialCooldown = 0.3;
            }
        } else {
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

        BufferedImage current = imgFront;
        if (dx > 0 && imgRight != null) {
            current = imgRight;
        } else if (dx < 0 && imgLeft != null) {
            current = imgLeft;
        }

        if (current != null) {
            g.drawImage(current, px, py, pw, ph, null);
            return;
        }

        // Yedek cizim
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
