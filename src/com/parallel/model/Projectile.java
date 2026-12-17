package com.parallel.model;

import java.awt.*;

public class Projectile {

    // [YENİ] Silah / mermi tipleri
    public enum ProjectileType {
        NORMAL, // 0 WP - standart hizli top
        TRIPLE, // 1 WP - uclu yelpaze atisi
        HEAVY   // 2 WP - buyuk, 2x hasarli agir kure
    }

    public double x, y;
    public double vx, vy;
    public int radius = 7;
    public WorldSide owner;
    public boolean active = true;
    public ProjectileType type = ProjectileType.NORMAL; // [YENİ]
    public int damage = 12;                             // [YENİ] merminin kendi hasari

    // Eski 5 parametreli constructor bozulmasin diye varsayilan NORMAL'e yonlendirildi
    public Projectile(double x, double y, double vx, double vy, WorldSide owner) {
        this(x, y, vx, vy, owner, ProjectileType.NORMAL, 12); // [YENİ]
    }

    // [YENİ] Tip ve hasar alan yeni constructor
    public Projectile(double x, double y, double vx, double vy, WorldSide owner, ProjectileType type, int damage) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.owner = owner;
        this.type = type;
        this.damage = damage;

        // [YENİ] Tipe gore mermi yaricapi
        if (type == ProjectileType.HEAVY) {
            this.radius = 13;
        } else if (type == ProjectileType.TRIPLE) {
            this.radius = 5;
        } else {
            this.radius = 7;
        }
    }

    public Rectangle getBounds() {
        return new Rectangle((int) (x - radius), (int) (y - radius), radius * 2, radius * 2);
    }

    public void draw(Graphics2D g) {
        if (!active) {
            return;
        }

        int cx = (int) x;
        int cy = (int) y;

        // [YENİ] HEAVY mermilerde ekstra dis halka (parlama)
        int halo = (type == ProjectileType.HEAVY) ? 8 : 5;

        if (owner == WorldSide.DAY) {
            //gün
            g.setColor(new Color(254, 240, 138, 120));
            g.fillOval(cx - radius - halo, cy - radius - halo, (radius + halo) * 2, (radius + halo) * 2);
            g.setColor(type == ProjectileType.HEAVY ? new Color(217, 119, 6) : new Color(245, 158, 11)); // [YENİ]
            g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setColor(Color.WHITE);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        } else {
            //gece
            g.setColor(new Color(192, 132, 252, 120));
            g.fillOval(cx - radius - halo, cy - radius - halo, (radius + halo) * 2, (radius + halo) * 2);
            g.setColor(type == ProjectileType.HEAVY ? new Color(99, 102, 241) : new Color(129, 140, 248)); // [YENİ]
            g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setColor(new Color(224, 242, 254));
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }

        // [YENİ] HEAVY icin beyaz dis cerceve
        if (type == ProjectileType.HEAVY) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setStroke(new BasicStroke(1f));
        }
    }

    // Mermi isabet ettiğinde çıkan vuruş/patlama efekti
    public static class HitEffect {

        public double x, y;
        public WorldSide source;
        public double timer = 0.35;
        public final double duration = 0.35;

        public HitEffect(double x, double y, WorldSide source) {
            this.x = x;
            this.y = y;
            this.source = source;
        }

        //0ın altına düsmeme 
        public void update(double dt) {
            timer = Math.max(0.0, timer - dt);  
        }

        public boolean isFinished() {
            return timer <= 0.0;
        }

        public void draw(Graphics2D g) {
            if (isFinished()) {
                return;
            }

            //alpha opaklık oranı
            float alpha = (float) (timer / duration); //1.0dan 0.0a iniyo. merminin yok olma efekti
            int expand = (int) ((1.0 - alpha) * 34); //0.0dan 1.0a artıyo. şok dalgası efekti
            int r = 10 + expand;

            Composite old = g.getComposite(); //opaklık ayarını kopyalıyo 
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            //kopyalanan ayarı alıyo uyguluyo

            g.setColor(source == WorldSide.DAY ? new Color(250, 204, 21) : new Color(168, 85, 247));
            g.setStroke(new BasicStroke(3f)); //cizim kalınlıgı 3 oldu
            g.drawOval((int) x - r, (int) y - r, r * 2, r * 2);

            g.setColor(Color.WHITE);
            g.fillOval((int) x - 6, (int) y - 6, 12, 12);

            g.setStroke(new BasicStroke(1f));
            g.setComposite(old);
            //eski opaklık ayarı ve cizim kalınlıgını(1) uyguluyo
        }
    }
}
