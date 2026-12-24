package com.parallel.model;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;

public class SkyHazard {

    public double x;
    public double y;
    public double vx;
    public int width = 58;
    public int height = 42;
    public WorldSide side; // DAY = kuş, NIGHT = baykuş/yarasa
    public boolean active = true;
    public double wingPhase = 0.0;

    private static BufferedImage birdRight;
    private static BufferedImage birdLeft;
    private static BufferedImage owlRight;
    private static BufferedImage owlLeft;
    private static boolean imagesLoaded = false;

    public SkyHazard(double x, double y, double vx, WorldSide side) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.side = side;
        loadSpritesOnce();
    }

    // Object Pooling: Havuzdan tekrar kullanilirken yeni new yapmadan sifirlar
    public void reset(double x, double y, double vx, WorldSide side) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.side = side;
        this.active = true;
        this.wingPhase = 0.0;
    }

    private static void loadSpritesOnce() {
        if (imagesLoaded) {
            return;
        }
        birdRight = loadImage("bird_right.png");
        birdLeft = loadImage("bird_left.png");
        owlRight = loadImage("bat_right.png");
        owlLeft = loadImage("bat_left.png");
        imagesLoaded = true;
    }

    private static BufferedImage loadImage(String fileName) {
        BufferedImage img = null;
        try {
            URL url = SkyHazard.class.getResource("/images/" + fileName);
            if (url != null) {
                img = ImageIO.read(url);
            } else {
                String[] paths = {
                    "src/images/" + fileName,
                    "src/main/resources/images/" + fileName,
                    "images/" + fileName
                };
                for (String p : paths) {
                    File f = new File(p);
                    if (f.exists()) {
                        img = ImageIO.read(f);
                        break;
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
        return (img != null) ? makeWhiteTransparent(img) : null;
    }

    private static BufferedImage makeWhiteTransparent(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);

        // Sol üst köşedeki (0,0) pikseli arka plan rengi olarak al
        int bgArgb = src.getRGB(0, 0);
        int bgR = (bgArgb >> 16) & 0xFF;
        int bgG = (bgArgb >> 8) & 0xFF;
        int bgB = bgArgb & 0xFF;

        int tolerance = 45; // Köşe rengine ne kadar benzeyenler silinsin

        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int argb = src.getRGB(px, py);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;

                int diff = Math.abs(r - bgR) + Math.abs(g - bgG) + Math.abs(b - bgB);
                if (diff < tolerance) {
                    dst.setRGB(px, py, 0x00000000); // şeffaf yap
                } else {
                    dst.setRGB(px, py, argb);
                }
            }
        }
        return dst;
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

        BufferedImage current;
        if (!drawAsOwl) {
            current = (vx >= 0) ? birdRight : birdLeft;
        } else {
            current = (vx >= 0) ? owlRight : owlLeft;
        }

        if (current != null) {
            g.drawImage(current, cx, cy, width, height, null);
            return;
        }

        // Yedek çizim
        int flap = (int) Math.round(Math.sin(wingPhase) * 6);
        if (!drawAsOwl) {
            g.setColor(new Color(248, 250, 252));
            g.fillOval(cx + 6, cy + 5, 22, 12);
            g.setColor(new Color(245, 158, 11));
            g.fillPolygon(new int[]{cx + 26, cx + 34, cx + 26}, new int[]{cy + 8, cy + 11, cy + 14}, 3);
            g.setColor(new Color(30, 41, 59));
            g.drawLine(cx + 10, cy + 8, cx + 2, cy + 2 + flap);
            g.drawLine(cx + 18, cy + 8, cx + 26, cy + 2 - flap);
        } else {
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
