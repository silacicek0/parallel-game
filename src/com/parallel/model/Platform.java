 
package com.parallel.model; 
import java.awt.*;

public class Platform {
    public double x, y, width, height;
    public WorldSide side;

    public Platform(double x, double y, double width, double height, WorldSide side) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.side = side;
    }
    
    public Rectangle getBounds(){
        return new Rectangle((int) x , (int) y, (int) width, (int) height);
    }
    
    public void draw(Graphics2D g){
        if (side == WorldSide.DAY) {
            g.setColor(new Color(217, 119, 6));  
            g.fillRect((int) x, (int) y, (int) width, (int) height);
            g.setColor(new Color(253, 224, 71));  
            g.fillRect((int) x, (int) y, (int) width, 5);
        } else {
            g.setColor(new Color(30, 27, 75));  
            g.fillRect((int) x, (int) y, (int) width, (int) height);
            g.setColor(new Color(56, 189, 248));  
            g.fillRect((int) x, (int) y, (int) width, 5);
        }
    }
}
