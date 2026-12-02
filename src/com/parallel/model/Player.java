 
package com.parallel.model; 
import java.awt.*;

public class Player {
    public double x, y;
    public double dx, dy;
    public double width = 36, height = 48;
    public boolean isGrounded = false;
    public WorldSide side;

    public Player(double x, double y, WorldSide side) {
        this.x = x;
        this.y = y;
        this.side = side;
        reset(x, y);
    }
    
    public void reset(double startX, double startY){
        this.x = startX;
        this.y = startY;
        this.dx = 0;
        this.dy = 0;
        this.isGrounded = false;
    }
    
    public Rectangle getBounds(){
        return new Rectangle((int) x , (int) y, (int) width, (int) height);
    }
    
    public void draw(Graphics2D g){
        int px = (int) x;
        int py = (int) y;
        int pw = (int) width;
        int ph = (int) height;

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
