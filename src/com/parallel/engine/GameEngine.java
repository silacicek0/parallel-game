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
    // nesne olusturma
    private Player dayPlayer;
    private Player nightPlayer;
    private InputHandler input;
    private List<Platform> platforms;
    private Runnable onUpdate;
    private List<EnergyOrb> orbs;
    private GameState gameState;
    private Random random = new Random();

    // baslangic koordinatlari
    private double dayStartX;
    private double nightStartX;
    private double dayStartY;
    private double nightStartY;

    private double remainingTime = 75.0;
    private boolean climbFinished = false;

    private double moveSpeed = 260.0;
    private double gravity = 1150.0;
    private double jumpSpeed = -540.0; // yukarı yon negatif

    private double dayCameraY = 0.0;
    private double nightCameraY = 0.0;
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

        dayCameraY = 0.0;
        nightCameraY = 0.0;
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

    public void start() {
        lastTimeNanos = System.nanoTime(); // dongu baslamadan onceki referans zamani kaydeder (nanosaniye)

        timer = new Timer(16, (e) -> {
            long now = System.nanoTime(); // o anki tetiklenme anını nanosaniye olarak alir
            double dt = (now - lastTimeNanos) / 1000000000.0;
            // simdiki zamandan bi onceki zamani cikariyor ve saniyeye ceviriyor

            lastTimeNanos = now; // son zamanı simdiki zamana guncelledi

            // pencere beklemesi gibi durumlarda fizigin bozulmasini engeller
            if (dt > 0.05) {
                dt = 0.05; // simulasyonun bozulmasını engeller 
            }

            update(dt);
            if (onUpdate != null) {
                onUpdate.run(); // ekran yeniden cizilir
            }
        });
        timer.start();
    }

    public void update(double dt) {
        double worldTime = System.nanoTime() / 1_000_000_000.0;
        for (Platform plat : platforms) {
            plat.updateVisuals(dt, worldTime);
        }

        if (gameState != null) {
            gameState.updateEffects(dt);
        }

        if (wpPopupTimer > 0.0) {
            wpPopupTimer = Math.max(0.0, wpPopupTimer - dt);
            if (wpPopupTimer == 0.0) {
                wpPopupActive = false;
            }
        }

        if (!climbFinished) {
            remainingTime = Math.max(0.0, remainingTime - dt);
            if (gameState != null) {
                gameState.remainingTime = remainingTime;
                gameState.updateSwapAlarm(dt, input.dayE, input.nightEnter);
            }

            if (remainingTime <= 0.0) {
                climbFinished = true;
                if (gameState != null) {
                    gameState.phase = GamePhase.SHOWDOWN;
                    gameState.prepareShowdownArena(platforms);
                }
                return;
            }

            updateClimbPlayer(dayPlayer, dt, input.dayLeft, input.dayRight, input.dayJump, input.dayAction1);
            updateClimbPlayer(nightPlayer, dt, input.nightLeft, input.nightRight, input.nightJump, input.nightAction1);

            // oyuncuların tus durumlarini okur, hareketleri guncellenir
            // updatePlayerInput(dayPlayer, input.dayLeft, input.dayRight, input.dayJump);
            // updatePlayerInput(nightPlayer, input.nightLeft, input.nightRight, input.nightJump);
            // yuksekligi gunceller
            updateMeters(dayPlayer);
            updateMeters(nightPlayer);

            // kureleri toplamaya yarar
            checkOrbCollection(dayPlayer);
            checkOrbCollection(nightPlayer);

            // ekranı hareket ettirir oyuncuya göre
            updateCameraAndGeneration();
            // ekranın altında kalan blokları vs temizler (memory usage)
            cleanupOffscreenEntities();
        } else if (gameState != null && gameState.phase == GamePhase.SHOWDOWN) {
            updateShowdown(dt);
        }
    }

    private void updateClimbPlayer(Player p, double dt, boolean left, boolean right, boolean jump, boolean specialKey) {
        p.updateWeek3Timers(dt);

        if (specialKey) {
            p.activateSpecial();
        }

        if (!p.specialActive || p.side == WorldSide.NIGHT) {
            p.dx = 0;
            if (left) {
                p.dx -= moveSpeed;
                p.facing = -1;
            }
            if (right) {
                p.dx += moveSpeed;
                p.facing = 1;
            }
        }

        if (jump && p.isGrounded) {
            p.dy = jumpSpeed;
            p.isGrounded = false;
        }

        moveHorizontal(p, dt);
        moveVertical(p, dt, true);
    }

    private void updateCameraAndGeneration() {
        dayCameraY = updateSingleCamera(dayPlayer.y, dayCameraY);
        nightCameraY = updateSingleCamera(nightPlayer.y, nightCameraY);

        double highestCameraY = Math.min(dayCameraY, nightCameraY);
        generatePlatformsUpTo(highestCameraY - 700.0);
    }

    private double updateSingleCamera(double playerY, double currentCameraY) {
        double targetCameraY = Math.min(0.0, playerY - 260.0);
        return currentCameraY + (targetCameraY - currentCameraY) * 0.25;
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

        PlatformType pType = PlatformType.NORMAL;
        double r = random.nextDouble();
        if (r < 0.20) {
            pType = PlatformType.BREAKABLE;
        } else if (r < 0.38) {
            pType = PlatformType.PHASE;
        }

        Platform newPlat = new Platform(platX, y, platWidth, platHeight, side, pType);
        newPlat.updateVisuals(0.0, System.nanoTime() / 1_000_000_000.0);
        platforms.add(newPlat);

        if (random.nextDouble() < 0.65) {
            double orbX = platX + (platWidth / 2.0) - 9.0;
            double orbY = y - 28.0;
            double orbRoll = random.nextDouble();
            OrbType type;
            if (orbRoll < 0.70) {
                type = OrbType.WP_ORB;
            } else if (orbRoll < 0.85) {
                type = OrbType.SUN_CRYSTAL;
            } else {
                type = OrbType.MOON_ORB;
            }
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
                } else if (orb.type == OrbType.SUN_CRYSTAL) {
                    if (gameState != null) {
                        gameState.sunCrystalTimer = 7.0;
                    }
                    triggerWpPopup(orb.x, orb.y, 0);
                } else if (orb.type == OrbType.MOON_ORB) {
                    if (gameState != null) {
                        gameState.moonOrbTimer = 7.0;
                    }
                    triggerWpPopup(orb.x, orb.y, 0);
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
        double bottomLimit = Math.max(dayCameraY, nightCameraY) + 600.0 + 180.0;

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

    public void stop() {
        if (timer != null) {
            timer.stop();
        }
    }

    public void resetGame() {
        remainingTime = 75.0;
        climbFinished = false;

        dayPlayer.reset(dayStartX, dayStartY);
        nightPlayer.reset(nightStartX, nightStartY);

        if (gameState != null) {
            gameState.reset();
        }
        initProceduralWorld();
    }

    private boolean isPlatformSolidForPlayer(Player p, Platform plat) {
        if (plat.broken) {
            return false;
        }
        // Night Shadow Phase aktifken platformlardan gecebilir
        if (p.side == WorldSide.NIGHT && p.specialActive) {
            return false;
        }
        // PHASE platformlari: Sun Crystal aktifse veya kendi katilik zamanlamasindaysa kati
        if (plat.type == PlatformType.PHASE) {
            boolean crystalBoost = (gameState != null && gameState.isSunCrystalActive());
            return crystalBoost || plat.solidState;
        }
        return true;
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

        if (!climbFinished) {
            if (p.side == WorldSide.DAY) {
                if (p.x < 0) {
                    p.x = 0;
                }
                if (p.x + p.width > 500) {
                    p.x = 500 - p.width;
                }
            } else {
                if (p.x < 500) {
                    p.x = 500;
                }
                if (p.x + p.width > 1000) {
                    p.x = 1000 - p.width;
                }
            }
        } else {
            if (p.x < 0) {
                p.x = 0;
            }
            if (p.x + p.width > 1000) {
                p.x = 1000 - p.width;
            }
        }

        java.awt.Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (!climbFinished && plat.side != p.side) {
                continue;
            }
            if (!isPlatformSolidForPlayer(p, plat)) {
                continue;
            }

            java.awt.Rectangle platBounds = plat.getBounds();
            if (pBounds.intersects(platBounds)) {
                // Day Sun Dash sirasinda kirilabilir blok kirilir ve ekstra WP verir
                if (p.side == WorldSide.DAY && p.specialActive && plat.type == PlatformType.BREAKABLE) {
                    plat.broken = true;
                    p.wpOrbs++;
                    triggerWpPopup(plat.x + plat.width / 2.0, plat.y, 5);
                    continue;
                }

                if (p.dx > 0) {
                    p.x = platBounds.x - p.width;
                } else if (p.dx < 0) {
                    p.x = platBounds.x + platBounds.width;
                }
                pBounds = p.getBounds();
            }
        }
    }

    private void moveVertical(Player p, double dt, boolean allowUpdraft) {
        double effectiveGravity = gravity;
        // Day tarafinda Moon Orb aktifse yukari hava akimi
        if (allowUpdraft && p.side == WorldSide.DAY && gameState != null && gameState.isMoonOrbActive()) {
            effectiveGravity = 600.0;
        }

        p.dy += effectiveGravity * dt;
        p.y += p.dy * dt;
        p.isGrounded = false;

        java.awt.Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (!climbFinished && plat.side != p.side) {
                continue;
            }

            if (!isPlatformSolidForPlayer(p, plat)) {
                continue;
            }

            java.awt.Rectangle platBounds = plat.getBounds();
            if (pBounds.intersects(platBounds)) {
                if (p.side == WorldSide.DAY && p.specialActive && plat.type == PlatformType.BREAKABLE) {
                    plat.broken = true;
                    p.wpOrbs++;
                    triggerWpPopup(plat.x + plat.width / 2.0, plat.y, 5);
                    continue;
                }

                if (p.dy > 0) {
                    p.y = platBounds.y - p.height;
                    p.dy = 0;
                    p.isGrounded = true;

                    if (plat.type == PlatformType.BREAKABLE) {
                        plat.breaking = true;
                    }
                } else if (p.dy < 0) {
                    p.y = platBounds.y + platBounds.height;
                    p.dy = 0;
                }
                pBounds = p.getBounds();
            }
        }
    }

    private void updateShowdown(double dt) {
        gameState.prepareShowdownArena(platforms);
        gameState.updateShowdownCollapse(dt, platforms);

        updateDuelPlayer(dayPlayer, dt,
                input.dayLeft, input.dayRight, input.dayJump, input.dayAction1, input.dayDown);
        updateDuelPlayer(nightPlayer, dt,
                input.nightLeft, input.nightRight, input.nightJump, input.nightAction1, input.nightDown);

        updateProjectiles(dt);
        checkShowdownEnd();
    }

    private void updateDuelPlayer(Player p, double dt,
            boolean left, boolean right, boolean jump, boolean specialKey, boolean shootKey) {
        p.updateWeek3Timers(dt);

        if (specialKey) {
            p.activateSpecial();
        }

        if (!p.specialActive || p.side == WorldSide.NIGHT) {
            p.dx = 0;
            if (left) {
                p.dx -= moveSpeed;
                p.facing = -1;
            }
            if (right) {
                p.dx += moveSpeed;
                p.facing = 1;
            }
        }

        if (jump && p.isGrounded) {
            p.dy = jumpSpeed;
            p.isGrounded = false;
        }

        // Atis: Day -> Solar Shot, Night -> Crescent Shot
        if (shootKey && p.shootCooldown <= 0.0) {
            spawnProjectile(p);
            p.shootCooldown = p.shootCooldownMax;
        }

        moveHorizontal(p, dt);
        moveVertical(p, dt, false);

        // Asagi duserse hasar alip tekrar arenaya ciksin
        if (p.y > 650) {
            p.hp = Math.max(0, p.hp - 25);
            p.x = (p.side == WorldSide.DAY) ? 220 : 740;
            p.y = 200;
            p.dy = 0;
        }
    }

    private void spawnProjectile(Player shooter) {
        double speed = (shooter.side == WorldSide.DAY) ? 620.0 : 540.0;
        double vx = shooter.facing * speed;
        // Night tarafinda hilal atisi hafif kavisli gider
        double vy = (shooter.side == WorldSide.NIGHT) ? -30.0 : 0.0;
        double startX = shooter.x + (shooter.facing > 0 ? shooter.width + 8 : -8);
        double startY = shooter.y + shooter.height / 2.0;

        gameState.projectiles.add(new Projectile(startX, startY, vx, vy, shooter.side));
    }

    private void updateProjectiles(double dt) {
        Iterator<Projectile> it = gameState.projectiles.iterator();
        while (it.hasNext()) {
            Projectile proj = it.next();
            if (!proj.active) {
                it.remove();
                continue;
            }

            proj.x += proj.vx * dt;
            proj.y += proj.vy * dt;

            if (proj.x < -30 || proj.x > 1030 || proj.y < -30 || proj.y > 650) {
                it.remove();
                continue;
            }

            Player shooter = (proj.owner == WorldSide.DAY) ? dayPlayer : nightPlayer;
            Player target = (proj.owner == WorldSide.DAY) ? nightPlayer : dayPlayer;

            if (proj.getBounds().intersects(target.getBounds())) {
                target.hp = Math.max(0, target.hp - shooter.getShotDamage());
                gameState.spawnHitEffect(proj.x, proj.y, proj.owner);
                proj.active = false;
                it.remove();
            }
        }
    }

    private void checkShowdownEnd() {
        if (dayPlayer.hp <= 0) {
            gameState.winnerSideText = "NIGHT";
            stop();
        } else if (nightPlayer.hp <= 0) {
            gameState.winnerSideText = "DAY";
            stop();
        }
    }

    public double getCameraY() {
        return Math.min(dayCameraY, nightCameraY);
    }

    public double getDayCameraY() {
        return dayCameraY;
    }

    public double getNightCameraY() {
        return nightCameraY;
    }

    public boolean isWpPopupActive() {
        return wpPopupActive;
    }

    public int getLastWpGain() {
        return lastWpGain;
    }

    public double getWpPopupAlpha() {
        return Math.min(1.0, wpPopupTimer / 0.7);
    }

    public double getWpPopupX() {
        return wpPopupX;
    }

    public double getWpPopupY() {
        return wpPopupY;
    }

    public double getClimbTimeRemaining() {
        return remainingTime;
    }

    public boolean isClimbFinished() {
        return climbFinished;
    }
}
