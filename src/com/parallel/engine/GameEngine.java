
package com.parallel.engine;

import javax.swing.*;
import java.awt.*;
import com.parallel.input.InputHandler;
import com.parallel.model.*;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameEngine {
    
    // timer ile dt hesabı, Player ve Platform kullaniyoruz.
    
    private Player dayPlayer;
    private Player nightPlayer;
    private InputHandler input;
    private List<Platform> platforms;
    private Runnable onUpdate;
    private List<EnergyOrb> orbs;
    private GameState gameState;
    private final Random random = new Random();
    
    private double dayStartX;
    private double nightStartX;
    private double dayStartY;
    private double nightStartY;
    
    private double moveSpeed = 260.0;
    private double gravity = 1150.0;
    private double jumpSpeed = -540.0;
    
    private double cameraY = 0.0;
    private double highestPlatformY = 520.0;
    
    private boolean wpPopupActive = false;
    private int lastWpGain = 0;
    private double wpPopupTimer = 0.0;
    private double wpPopupX = 0.0;
    private double wpPopupY = 0.0;
    
    private Timer timer;
    private long lastTimeNanos;

    public GameEngine(Player dayPlayer, Player nightPlayer, InputHandler input, 
            List<Platform> platforms, List<EnergyOrb> orbs, GameState gameState, Runnable onUpdate) {
        this.dayPlayer = dayPlayer;
        this.nightPlayer = nightPlayer;
        this.input = input;
        this.platforms = platforms;
        this.orbs = orbs;
        this.gameState = gameState;
        this.onUpdate = onUpdate;
        
        this.dayStartX = dayPlayer.x;
        this.dayStartY = dayPlayer.y;
        this.nightStartX = nightPlayer.x;
        this.nightStartY = nightPlayer.y;
        
        initProceduralWorld();
    }
    
    public void initProceduralWorld() {
        platforms.clear();
        orbs.clear();

        cameraY = 0.0;
        highestPlatformY = 520.0;
        wpPopupActive = false;
        wpPopupTimer = 0.0;

        platforms.add(new Platform(0, 520, 500, 80, WorldSide.DAY));
        platforms.add(new Platform(500, 520, 500, 80, WorldSide.NIGHT));

        platforms.add(new Platform(110, 420, 160, 18, WorldSide.DAY));
        platforms.add(new Platform(610, 420, 160, 18, WorldSide.NIGHT));
        highestPlatformY = 420.0;

        generatePlatformsUpTo(-1200.0);
    }
    
    public void start(){
        lastTimeNanos = System.nanoTime();
        
        timer = new Timer(16, (e) -> {
            long now = System.nanoTime();
            double dt = (now - lastTimeNanos) / 1_000_000_000.0;
            lastTimeNanos = now;

            if (dt > 0.05) {
                dt = 0.05;
            }

            update(dt);
            if (onUpdate != null) {
                onUpdate.run();
            }
        });
        timer.start();
    }
    
    public void update(double dt){
        if (gameState != null && gameState.phase == GamePhase.CLIMB) {
            gameState.remainingTime = Math.max(0.0, gameState.remainingTime - dt);
            if (gameState.remainingTime <= 0.0) {
                gameState.phase = GamePhase.SHOWDOWN;
            }
        }

        if (wpPopupTimer > 0.0) {
            wpPopupTimer = Math.max(0.0, wpPopupTimer - dt);
            if (wpPopupTimer == 0.0) {
                wpPopupActive = false;
            }
        }
                
        updatePlayerInput(dayPlayer, input.dayLeft, input.dayRight, input.dayJump);
        updatePlayerInput(nightPlayer, input.nightLeft, input.nightRight, input.nightJump);

        moveHorizontal(dayPlayer, dt);
        moveHorizontal(nightPlayer, dt);

        moveVertical(dayPlayer, dt);
        moveVertical(nightPlayer, dt);
        
        updateMeters(dayPlayer);
        updateMeters(nightPlayer);

        checkOrbCollection(dayPlayer);
        checkOrbCollection(nightPlayer);

        updateCameraAndGeneration();
        cleanupOffscreenEntities();
    }
    
    private void updateCameraAndGeneration() {
        double topPlayerY = Math.min(dayPlayer.y, nightPlayer.y);
        double targetCameraY = topPlayerY - 260.0;

        if (targetCameraY < cameraY) {
            cameraY += (targetCameraY - cameraY) * 0.14;
        }

        generatePlatformsUpTo(cameraY - 700.0);
    }

    private void generatePlatformsUpTo(double targetY) {
        while (highestPlatformY > targetY) {
            double stepY = 75.0 + random.nextInt(35);
            double nextY = highestPlatformY - stepY;

            spawnSidePlatform(nextY, WorldSide.DAY);
            spawnSidePlatform(nextY - 15.0, WorldSide.NIGHT);

            highestPlatformY = nextY;
        }
    }
    
    private void spawnSidePlatform(double y, WorldSide side) {
        double platWidth = 105.0 + random.nextInt(55);
        double platHeight = 16.0;

        double minX = (side == WorldSide.DAY) ? 20.0 : 520.0;
        double maxX = (side == WorldSide.DAY)
                ? (500.0 - platWidth - 20.0)
                : (1000.0 - platWidth - 20.0);

        double platX = minX + random.nextDouble() * Math.max(1.0, maxX - minX);
        platforms.add(new Platform(platX, y, platWidth, platHeight, side));

        if (random.nextDouble() < 0.65) {
            double orbX = platX + (platWidth / 2.0) - 9.0;
            double orbY = y - 28.0;
            OrbType type = (random.nextDouble() < 0.80) ? OrbType.WP_ORB : OrbType.SKILL_ORB;
            orbs.add(new EnergyOrb(orbX, orbY, side, type));
        }
    }
    
    private void checkOrbCollection(Player p) {
        Rectangle pBounds = p.getBounds();
        for (EnergyOrb orb : orbs) {
            if (!orb.collected && orb.side == p.side && pBounds.intersects(orb.getBounds())) {
                orb.collected = true;
                if (orb.type == OrbType.WP_ORB) {
                    p.wpOrbs++;
                    triggerWpPopup(orb.x, orb.y, 5);
                } else {
                    p.skillOrbs++;
                    triggerWpPopup(orb.x, orb.y, 0);
                }
            }
        }
    }
    
    private void triggerWpPopup(double x, double y, int gain) {
        wpPopupActive = true;
        lastWpGain = gain;
        wpPopupTimer = 0.7;
        wpPopupX = x;
        wpPopupY = y;
    }

    private void updateMeters(Player p) {
        double startY = (p.side == WorldSide.DAY) ? dayStartY : nightStartY;
        double meters = (startY - p.y) / 40.0;
        if (meters > p.heightMeters) {
            p.heightMeters = meters;
        }
    }
    
    private void cleanupOffscreenEntities() {
        double bottomLimit = cameraY + 600.0 + 180.0;

        Iterator<Platform> platIt = platforms.iterator();
        while (platIt.hasNext()) {
            Platform p = platIt.next();
            if (p.y > bottomLimit) {
                platIt.remove();
            }
        }

        Iterator<EnergyOrb> orbIt = orbs.iterator();
        while (orbIt.hasNext()) {
            EnergyOrb orb = orbIt.next();
            if (orb.collected || orb.y > bottomLimit) {
                orbIt.remove();
            }
        }
    }
    
    public void stop(){
        if(timer != null){
            timer.stop();
        }
    }
    
    public void resetGame(){
        dayPlayer.reset(dayStartX, dayStartY);
        nightPlayer.reset(nightStartX, nightStartY);
    }
    
    private void updatePlayerInput(Player p, boolean left, boolean right, boolean jump) {
        p.dx = 0;
        if (left) {
            p.dx -= moveSpeed;
        }
        if (right) {
            p.dx += moveSpeed;
        }
        if (jump && p.isGrounded) {
            p.dy = jumpSpeed;
            p.isGrounded = false;
        }
    }
    
    private void moveHorizontal(Player p, double dt) {
        p.x += p.dx * dt;

        if (p.side == WorldSide.DAY) {
            if (p.x < 0) p.x = 0;
            if (p.x + p.width > 500) p.x = 500 - p.width;
        } else {
            if (p.x < 500) p.x = 500;
            if (p.x + p.width > 1000) p.x = 1000 - p.width;
        }

        Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (plat.side != p.side) continue;
            Rectangle platBounds = plat.getBounds();
            if (pBounds.intersects(platBounds)) {
                if (p.dx > 0) {
                    p.x = platBounds.x - p.width;
                } else if (p.dx < 0) {
                    p.x = platBounds.x + platBounds.width;
                }
                pBounds = p.getBounds();
            }
        }
    }
    
    private void moveVertical(Player p, double dt) {
        
        
        p.dy += gravity * dt;
        p.y += p.dy * dt;
        p.isGrounded = false;

        Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (plat.side != p.side) continue;
            Rectangle platBounds = plat.getBounds();
            if (pBounds.intersects(platBounds)) {
                if (p.dy > 0) {
                    p.y = platBounds.y - p.height;
                    p.dy = 0;
                    p.isGrounded = true;
                } else if (p.dy < 0) {
                    p.y = platBounds.y + platBounds.height;
                    p.dy = 0;
                }
                pBounds = p.getBounds();
            }
        
        }
    
    }
    
    public double getCameraY() { return cameraY; }
    public boolean isWpPopupActive() { return wpPopupActive; }
    public int getLastWpGain() { return lastWpGain; }
    public double getWpPopupAlpha() { return Math.min(1.0, wpPopupTimer / 0.7); }
    public double getWpPopupX() { return wpPopupX; }
    public double getWpPopupY() { return wpPopupY; }
}
