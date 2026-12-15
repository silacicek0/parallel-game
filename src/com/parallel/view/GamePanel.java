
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
        setFocusable(true);
        
        double startY = 472.0;
        
        dayPlayer = new Player(180, startY, WorldSide.DAY);
        nightPlayer = new Player(680, startY, WorldSide.NIGHT);
        
        platforms = new ArrayList<>();
        orbs = new ArrayList<>();
        gameState = new GameState(dayPlayer, nightPlayer, orbs, startY);
        
        platforms.add(new Platform(0, 520, 500, 80, WorldSide.DAY));
        platforms.add(new Platform(120, 400, 180, 20, WorldSide.DAY));
        
        platforms.add(new Platform(500, 520, 500, 80, WorldSide.NIGHT));
        platforms.add(new Platform(620, 400, 180, 20, WorldSide.NIGHT));

        hudRenderer = new HudRenderer();
        renderer = new WorldRenderer();
        input = new InputHandler();
        addKeyListener(input);
        
        engine = new GameEngine(dayPlayer, nightPlayer, input, platforms, orbs, gameState, this::repaint);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (hudRenderer.isSoundClicked(e.getPoint())) {
                    muted = !muted;
                    repaint();
                } else if (hudRenderer.isResetClicked(e.getPoint())) {
                    engine.resetGame();
                    requestFocusInWindow();
                    repaint();
                }
            }
        });
        
        engine.start();
    }
    
    @Override
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        if(g instanceof Graphics2D){
            Graphics2D g2 = (Graphics2D) g;
            renderer.render(g2, getWidth(), getHeight(), dayPlayer, nightPlayer, platforms, orbs, engine, gameState);
            hudRenderer.render(g2, getWidth(), gameState, dayPlayer, nightPlayer, muted);
        }
    }
}


