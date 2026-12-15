
package com.parallel.view;

import com.parallel.engine.*;
import com.parallel.input.*;
import com.parallel.model.*;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.awt.event.*;

public class GamePanel extends JPanel {
    
    private int width = 1000;
    private int heigth = 600;
    
    // oyuncuların ve oyunun verilerini tutan nesneler
    private Player dayPlayer;
    private Player nightPlayer;
    private List<Platform> platforms;
    private WorldRenderer renderer;
    private HudRenderer hudRenderer;
    private InputHandler input;
    private GameEngine engine;
    private List<EnergyOrb> orbs;
    private GameState gameState;
    
    private boolean muted = false;
    
    public GamePanel(){
        setPreferredSize(new Dimension(width, heigth));
        setFocusable(true); // key listener icin sart!!
        
        double startY = 472.0;
        
        // baslangic konumlari
        dayPlayer = new Player(180, startY, WorldSide.DAY);
        nightPlayer = new Player(680, startY, WorldSide.NIGHT);
        
        // platform ve kureleri olustur
        platforms = new ArrayList<>();
        orbs = new ArrayList<>();
        gameState = new GameState(dayPlayer, nightPlayer, orbs, startY);
        
        platforms.add(new Platform(0, 520, 500, 80, WorldSide.DAY));
        platforms.add(new Platform(120, 400, 180, 20, WorldSide.DAY));
        
        platforms.add(new Platform(500, 520, 500, 80, WorldSide.NIGHT));
        platforms.add(new Platform(620, 400, 180, 20, WorldSide.NIGHT));

        // hud ve dunya cizici nesneler
        hudRenderer = new HudRenderer();
        renderer = new WorldRenderer();
        input = new InputHandler();
        addKeyListener(input);
        
        // oyun motoru tum model/girdi/durum nesneleriyle kuruldu.
        // her update'den sonra repaint ekranı tekrar yeniler
        engine = new GameEngine(dayPlayer, nightPlayer, input, platforms, orbs, gameState, this::repaint);
        
        // sound ve reset butonları için mouse adapter
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (hudRenderer.isSoundClicked(e.getPoint())) {
                    muted = !muted;
                    repaint(); // hud'u tekrar çizer
                } else if (hudRenderer.isResetClicked(e.getPoint())) {
                    engine.resetGame();
                    requestFocusInWindow(); // focusu klavyeden panele verir
                    repaint();
                }
            }
        });
        
        engine.start(); // donguyu baslatir
    }
    
    // cizim metodu
    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        if(g instanceof Graphics2D){
            Graphics2D g2 = (Graphics2D) g;
            // guncel dunyayı cizer
            renderer.render(g2, getWidth(), getHeight(), dayPlayer, nightPlayer, platforms, orbs, engine, gameState);
            // guncel hud kismini cizer
            hudRenderer.render(g2, getWidth(), gameState, dayPlayer, nightPlayer, muted);
        }
    }
}
