 
package com.parallel.view;
 
import com.parallel.model.Platform;
import com.parallel.model.Player;
import java.awt.*;
import java.util.List;

public class WorldRenderer {
    public void render(Graphics2D g, int width, int height, Player dayPlayer, Player nightPlayer, List<Platform> platforms){
        int halfWidth = width / 2;

        // gündüz tarafı
        g.setColor(new Color(186, 230, 253)); // Açık gökyüzü mavisi
        g.fillRect(0, 0, halfWidth, height);

        g.setColor(new Color(250, 204, 21));  //  güneş
        g.fillOval(60, 50, 70, 70);

        // gece tarafı
        g.setColor(new Color(15, 23, 42));    // Koyu gece laciverti
        g.fillRect(halfWidth, 0, width - halfWidth, height);

        g.setColor(new Color(241, 245, 249)); // ay
        g.fillOval(width - 130, 50, 65, 65);

        // orta çizgi sınır
        g.setColor(Color.WHITE);
        g.drawLine(halfWidth, 0, halfWidth, height);

        // platformlar gelsin
        for (Platform platform : platforms) {
            platform.draw(g);
        }

        // oyuncuları ciz
        dayPlayer.draw(g);
        nightPlayer.draw(g);
    }
}
