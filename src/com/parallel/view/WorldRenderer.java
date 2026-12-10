 
package com.parallel.view;
 
import com.parallel.engine.*;
import com.parallel.model.*;
import java.awt.*;
import java.util.List;

public class WorldRenderer {
     public void render(Graphics2D g, int width, int height,
            Player dayPlayer, Player nightPlayer,
            List<Platform> platforms, List<EnergyOrb> orbs,
            GameEngine engine){
         
        int halfWidth = width / 2;
        
        int camOffsetY = (engine != null) ? (int) Math.round(engine.getCameraY()) : 0;

        // gündüz tarafı
        g.setColor(new Color(186, 230, 253)); // açık mavi(gökyzü)
        g.fillRect(0, 0, halfWidth, height);

        g.setColor(new Color(250, 204, 21));  //  güneş
        g.fillOval(60, 50, 70, 70);

        // gece tarafı
        g.setColor(new Color(15, 23, 42));    // koyu laci(gece)
        g.fillRect(halfWidth, 0, width - halfWidth, height);

        g.setColor(new Color(241, 245, 249)); // ay
        g.fillOval(width - 130, 50, 65, 65);

        // orta çizgi sınır
        g.setColor(Color.WHITE);
        g.drawLine(halfWidth, 0, halfWidth, height);
        
        g.translate(0, -camOffsetY);

        // platformlar
        for (Platform platform : platforms) {
            platform.draw(g);
        }
        
        // kureler
        if (orbs != null) {
            for (EnergyOrb orb : orbs) {
                orb.draw(g);
            }
        }

        // oyuncuları ciz
        dayPlayer.draw(g);
        nightPlayer.draw(g);
        
        if (engine != null && engine.isWpPopupActive()) {
            float alpha = (float) engine.getWpPopupAlpha();
            int px = (int) engine.getWpPopupX();
            int py = (int) (engine.getWpPopupY() - (1.0f - alpha) * 26);

            Composite oldComp = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

            g.setColor(new Color(74, 222, 128, 120));
            g.fillOval(px - 10, py - 10, 38, 38);

            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(engine.getLastWpGain() > 0 ? new Color(22, 163, 74) : new Color(192, 132, 252));
            String text = (engine.getLastWpGain() > 0) ? ("+" + engine.getLastWpGain() + " WP") : "+1 SKILL";
            g.drawString(text, px - 14, py - 12);

            g.setComposite(oldComp);
        }

        // kamerayı eski haline getir
        g.translate(0, camOffsetY);
    }
}
