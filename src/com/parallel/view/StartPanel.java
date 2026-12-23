package com.parallel.view;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import javax.imageio.ImageIO;
import javax.swing.*;

public class StartPanel extends JPanel {

    public interface StartListener {

        void onStartGame(boolean dayIsGirl, boolean nightIsGirl);
    }

    private final int width = 1000;
    private final int height = 600;
    private final StartListener listener;

    private boolean dayIsGirl = true;
    private boolean nightIsGirl = true;

    private BufferedImage dayGirlImg;
    private BufferedImage dayBoyImg;
    private BufferedImage nightGirlImg;
    private BufferedImage nightBoyImg;

    // Tiklanabilir buton alanlari
    private final Rectangle playBtnBounds = new Rectangle(395, 258, 210, 74);
    private final Rectangle dayLeftArrow = new Rectangle(112, 370, 44, 52);
    private final Rectangle dayRightArrow = new Rectangle(354, 370, 44, 52);
    private final Rectangle nightLeftArrow = new Rectangle(602, 370, 44, 52);
    private final Rectangle nightRightArrow = new Rectangle(844, 370, 44, 52);

    private boolean hoverPlay = false; //fare imleci PLAY butonunun üzerindeyse true, değilse false olur.

    public StartPanel(StartListener listener) {
        this.listener = listener;
        setPreferredSize(new Dimension(width, height));
        setFocusable(true);

        dayGirlImg = loadImage("day_girl_front.png");
        dayBoyImg = loadImage("day_boy_front.png");
        nightGirlImg = loadImage("night_girl_front.png");
        nightBoyImg = loadImage("night_boy_front.png");

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Point p = e.getPoint(); //farenin tıklandığı piksel koordinatını (x, y) alır.
                if (playBtnBounds.contains(p)) {
                    if (listener != null) {
                        listener.onStartGame(dayIsGirl, nightIsGirl);
                    }
                } else if (dayLeftArrow.contains(p) || dayRightArrow.contains(p)) {
                    dayIsGirl = !dayIsGirl;
                    repaint();
                } else if (nightLeftArrow.contains(p) || nightRightArrow.contains(p)) {
                    nightIsGirl = !nightIsGirl;
                    repaint();
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                boolean inside = playBtnBounds.contains(e.getPoint());
                if (inside != hoverPlay) {
                    hoverPlay = inside;
                    setCursor(inside ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                    repaint();
                }
            }
        });
    }

    private BufferedImage loadImage(String fileName) {
        BufferedImage img = null;
        try {
            URL url = StartPanel.class.getResource("/images/" + fileName);
            if (url != null) {
                img = ImageIO.read(url);
            } else {
                String[] paths = {
                    "src/images/" + fileName,
                    "src/main/resources/images/" + fileName,
                    "images/" + fileName
                };
                for (String path : paths) {
                    File f = new File(path);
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

    private BufferedImage makeWhiteTransparent(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int argb = src.getRGB(px, py);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                if (r > 235 && g > 235 && b > 235) {
                    dst.setRGB(px, py, 0x00000000);
                } else {
                    dst.setRGB(px, py, argb);
                }
            }
        }
        return dst;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); //cizimi pürüzsüzlestirir

        int halfW = width / 2;

        // 1. Gradyan Gokyuzu (Sol Day, Sag Night)
        GradientPaint dayGrad = new GradientPaint(  //yumuşak renk geçişi
                0, 0, new Color(56, 189, 248),
                0, height, new Color(254, 240, 138));
        g2.setPaint(dayGrad);
        g2.fillRect(0, 0, halfW, height);

        GradientPaint nightGrad = new GradientPaint(
                0, 0, new Color(15, 23, 42),
                0, height, new Color(49, 46, 129));
        g2.setPaint(nightGrad);
        g2.fillRect(halfW, 0, halfW, height);

        // DAY: Gunes + bulutlar
        g2.setColor(new Color(253, 224, 71, 75));
        g2.fillOval(18, 12, 130, 130);
        g2.setColor(new Color(250, 204, 21, 220));
        g2.fillOval(38, 32, 90, 90);

        g2.setColor(new Color(255, 255, 255, 195));
        g2.fillOval(95, 228, 76, 30);
        g2.fillOval(120, 212, 56, 34);
        g2.fillOval(260, 238, 68, 26);
        g2.fillOval(282, 224, 48, 28);

        // NIGHT: Yildizlar + Hilal Ay
        g2.setColor(new Color(255, 255, 255, 210));
        int[][] stars = {
            {545, 215}, {625, 240}, {710, 205}, {805, 225}, {920, 200},
            {580, 305}, {650, 290}, {890, 285}, {945, 315}, {525, 365},
            {755, 260}, {865, 175}, {600, 190}, {935, 140}
        };
        for (int[] s : stars) {
            g2.fillOval(s[0], s[1], 3, 3);
        }
        g2.setColor(new Color(241, 245, 249, 235));
        g2.fillOval(855, 24, 70, 70);
        g2.setColor(new Color(17, 25, 48));
        g2.fillOval(875, 16, 60, 60);

        // Zemin seritleri
        g2.setColor(new Color(217, 119, 6));
        g2.fillRect(0, height - 66, halfW, 22);
        g2.setColor(new Color(253, 224, 71));
        g2.fillRect(0, height - 66, halfW, 4);

        g2.setColor(new Color(30, 27, 75));
        g2.fillRect(halfW, height - 66, halfW, 22);
        g2.setColor(new Color(125, 211, 252));
        g2.fillRect(halfW, height - 66, halfW, 4);

        // Orta bolme cizgisi
        g2.setColor(new Color(255, 255, 255, 210));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawLine(halfW, 0, halfW, height - 44);
        g2.setStroke(new BasicStroke(1f));

        // Baslik: PARALLEL (sade, guzel ve kolay kod: koyu golge + sari->mavi gradyan)
        String title = "PARALLEL";
        g2.setFont(new Font("SansSerif", Font.BOLD, 50));
        int tw = g2.getFontMetrics().stringWidth(title);
        int tx = (width - tw) / 2;
        int ty = 55;

        // Koyu golge
        g2.setColor(new Color(15, 23, 42, 200));
        g2.drawString(title, tx + 3, ty + 3);
        g2.drawString(title, tx - 1, ty - 1);

        // Sari -> Mavi gradyan yazi
        GradientPaint titleGrad = new GradientPaint(
                tx, ty, new Color(253, 224, 71),
                tx + tw, ty, new Color(125, 211, 252));
        g2.setPaint(titleGrad);
        g2.drawString(title, tx, ty);

        // Baslik alt cizgisi
        g2.setColor(new Color(250, 204, 21));
        g2.fillRoundRect(halfW - 130, 62, 130, 4, 2, 2);
        g2.setColor(new Color(125, 211, 252));
        g2.fillRoundRect(halfW, 62, 130, 4, 2, 2);

        // 2. Dusunce Balonlu HOW TO PLAY kutulari
        drawHowToPlayCard(g2, 55, 82, 390, 128, "DAY — HOW TO PLAY",
                new Color(255, 255, 255, 235), new Color(180, 83, 9), new Color(30, 41, 59),
                "A / D / W : Move & Jump",
                "Q : Dash Special (3 Purple Orbs)",
                "E : World Swap   |   S : Switch Weapon",
                "F : Shoot (Showdown Duel)");

        drawHowToPlayCard(g2, 555, 82, 390, 128, "NIGHT — HOW TO PLAY",
                new Color(15, 23, 42, 228), new Color(125, 211, 252), Color.WHITE,
                "← / → / ↑ : Move & Jump",
                "0 : Double Jump (3 Purple Orbs)",
                "ENTER : World Swap   |   ↓ : Switch Weapon",
                "SHIFT : Shoot (Showdown Duel)");

        // 3. Karakter Gorselleri + Pedestal + Oklar
        BufferedImage daySprite = dayIsGirl ? dayGirlImg : dayBoyImg;
        BufferedImage nightSprite = nightIsGirl ? nightGirlImg : nightBoyImg;

        drawCharacterShowcase(g2, 255, 403, daySprite, dayIsGirl ? "DAY GIRL" : "DAY BOY",
                dayLeftArrow, dayRightArrow, new Color(245, 158, 11), new Color(254, 240, 138), new Color(30, 41, 59));

        drawCharacterShowcase(g2, 745, 403, nightSprite, nightIsGirl ? "NIGHT GIRL" : "NIGHT BOY",
                nightLeftArrow, nightRightArrow, new Color(99, 102, 241), new Color(125, 211, 252), Color.WHITE);

        // 4. Dikdortgen PLAY Butonu
        g2.setColor(new Color(0, 0, 0, 130));
        g2.fillRoundRect(playBtnBounds.x - 4, playBtnBounds.y + 6, playBtnBounds.width + 8, playBtnBounds.height, 16, 16);

        GradientPaint btnGrad = new GradientPaint(
                playBtnBounds.x, playBtnBounds.y,
                hoverPlay ? new Color(254, 240, 138) : new Color(250, 204, 21),
                playBtnBounds.x, playBtnBounds.y + playBtnBounds.height,
                hoverPlay ? new Color(245, 158, 11) : new Color(217, 119, 6));
        g2.setPaint(btnGrad);
        g2.fillRoundRect(playBtnBounds.x, playBtnBounds.y, playBtnBounds.width, playBtnBounds.height, 16, 16);

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(playBtnBounds.x, playBtnBounds.y, playBtnBounds.width, playBtnBounds.height, 16, 16);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        g2.setColor(new Color(17, 24, 39));
        String playText = "PLAY";
        int pw = g2.getFontMetrics().stringWidth(playText);
        g2.drawString(playText, playBtnBounds.x + (playBtnBounds.width - pw) / 2, playBtnBounds.y + 42);

        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(new Color(69, 26, 3));
        String sub = "CLICK TO START";
        int sw = g2.getFontMetrics().stringWidth(sub);
        g2.drawString(sub, playBtnBounds.x + (playBtnBounds.width - sw) / 2, playBtnBounds.y + 60);

        // 5. Alt Kure Bilgi Cubugu
        g2.setColor(new Color(17, 24, 39, 242));
        g2.fillRect(0, height - 44, width, 44);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));

        g2.setColor(new Color(34, 197, 94));
        g2.fillOval(225, height - 30, 16, 16);
        g2.setColor(Color.WHITE);
        g2.drawString("Green: +1 Ammo (Level & Damage)", 248, height - 17);

        g2.setColor(new Color(168, 85, 247));
        g2.fillOval(515, height - 30, 16, 16);
        g2.setColor(Color.WHITE);
        g2.drawString("Purple: Skill Orb (3 = Q/0) or Trap!", 538, height - 17);
    }

    private void drawHowToPlayCard(Graphics2D g2, int x, int y, int w, int h,
            String title, Color bg, Color border, Color textColor,
            String line1, String line2, String line3, String line4) {

        int arc = 40;

        // Golge
        g2.setColor(new Color(0, 0, 0, 65));
        g2.fillRoundRect(x + 3, y + 4, w, h, arc, arc);

        // Ana dusunce balonu
        g2.setColor(bg);
        g2.fillRoundRect(x, y, w, h, arc, arc);
        g2.setColor(border);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawRoundRect(x, y, w, h, arc, arc);

        // Karakterden balona dogru 3 kucuk dusunce baloncugu
        int cx = x + w / 2;
        int[][] bubbles = {
            {cx - 10, y + h + 8, 22, 16},
            {cx - 2, y + h + 30, 15, 11},
            {cx + 6, y + h + 47, 9, 7}
        };
        for (int[] b : bubbles) {
            g2.setColor(new Color(0, 0, 0, 50));
            g2.fillOval(b[0] + 2, b[1] + 2, b[2], b[3]);
            g2.setColor(bg);
            g2.fillOval(b[0], b[1], b[2], b[3]);
            g2.setColor(border);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(b[0], b[1], b[2], b[3]);
        }
        g2.setStroke(new BasicStroke(1f));

        // Baslik
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(border);
        int tw = g2.getFontMetrics().stringWidth(title);
        g2.drawString(title, x + (w - tw) / 2, y + 26);

        // Yazilar
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(textColor);
        g2.drawString(line1, x + 28, y + 51);
        g2.drawString(line2, x + 28, y + 72);
        g2.drawString(line3, x + 28, y + 93);
        g2.drawString(line4, x + 28, y + 114);
    }

    private void drawCharacterShowcase(Graphics2D g2, int centerX, int centerY,
            BufferedImage img, String label,
            Rectangle leftBtn, Rectangle rightBtn,
            Color accent, Color glow, Color labelColor) {

        // Isikli pedestal halkasi
        g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 95));
        g2.fillOval(centerX - 80, centerY + 62, 160, 34);
        g2.setColor(accent);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(centerX - 80, centerY + 62, 160, 34);
        g2.setStroke(new BasicStroke(1f));

        // Karakter resmi (pixel-art netligi icin NEAREST_NEIGHBOR)
        int imgW = 168;
        int imgH = 204;
        if (img != null) {
            Object oldHint = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(img, centerX - imgW / 2, centerY - imgH / 2, imgW, imgH, null);
            if (oldHint != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
            }
        }

        // Sol / Sag ok butonlari
        drawArrowButton(g2, leftBtn, "<", accent);
        drawArrowButton(g2, rightBtn, ">", accent);

        // Karakter etiketi
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.setColor(labelColor);
        int lw = g2.getFontMetrics().stringWidth(label);
        g2.drawString(label, centerX - lw / 2, centerY + 122);
    }

    private void drawArrowButton(Graphics2D g2, Rectangle r, String text, Color accent) {
        g2.setColor(new Color(0, 0, 0, 100));
        g2.fillRoundRect(r.x, r.y + 4, r.width, r.height, 10, 10);

        g2.setColor(new Color(17, 24, 39, 225));
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g2.setColor(accent);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g2.setStroke(new BasicStroke(1f));

        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        g2.setColor(Color.WHITE);
        int tw = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, r.x + (r.width - tw) / 2, r.y + 34);
    }
}