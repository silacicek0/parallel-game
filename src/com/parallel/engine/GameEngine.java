package com.parallel.engine;

import javax.swing.*;
import java.awt.*;
import com.parallel.input.InputHandler;
import com.parallel.model.*;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameEngine {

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
    private double jumpSpeed = -540.0; // yukari yon negatif

    private double dayCameraY = 0.0;
    private double nightCameraY = 0.0;
    private double highestPlatformY = 520.0;

    private boolean wpPopupActive = false;
    private int lastWpGain = 0;
    private double wpPopupTimer = 0.0;
    private double wpPopupX = 0.0;
    private double wpPopupY = 0.0;

    // Silah secimi (varsayilan NORMAL) ve bas-cek kontrolu
    private Projectile.ProjectileType dayWeapon = Projectile.ProjectileType.NORMAL;
    private Projectile.ProjectileType nightWeapon = Projectile.ProjectileType.NORMAL;
    private boolean prevDayDown = false;
    private boolean prevNightDown = false;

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
        lastTimeNanos = System.nanoTime();

        timer = new Timer(16, (e) -> {
            long now = System.nanoTime();
            double dt = (now - lastTimeNanos) / 1000000000.0;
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

            updateMeters(dayPlayer);
            updateMeters(nightPlayer);

            checkOrbCollection(dayPlayer);
            checkOrbCollection(nightPlayer);

            updateCameraAndGeneration();
            cleanupOffscreenEntities();
        } else if (gameState != null && gameState.phase == GamePhase.SHOWDOWN) {
            updateShowdown(dt);
        }
    }

    private WorldSide getActiveSide(Player p) {
        boolean swapped = (gameState != null && gameState.worldsSwapped);
        if (!swapped) {
            return p.side;
        }
        return (p.side == WorldSide.DAY) ? WorldSide.NIGHT : WorldSide.DAY;
    }

    private void updateClimbPlayer(Player p, double dt, boolean left, boolean right, boolean jump, boolean specialKey) {
        p.updateWeek3Timers(dt);

        if (specialKey) {
            p.activateSpecial(jumpSpeed);
        }

        if (!(p.side == WorldSide.NIGHT && p.specialActive)) {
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
        moveVertical(p, dt);
    }

    private void updateCameraAndGeneration() {
        boolean swapped = (gameState != null && gameState.worldsSwapped);
        double leftPlayerY = swapped ? nightPlayer.y : dayPlayer.y;
        double rightPlayerY = swapped ? dayPlayer.y : nightPlayer.y;

        dayCameraY = updateSingleCamera(leftPlayerY, dayCameraY);
        nightCameraY = updateSingleCamera(rightPlayerY, nightCameraY);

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
            if (orbRoll < 0.65) {
                type = OrbType.WP_ORB;
            } else if (orbRoll < 0.80) {
                type = OrbType.SKILL_ORB;
            } else if (side == WorldSide.DAY) {
                type = OrbType.MOON_ORB;    // Gündüz tarafında Ay simgesi (kararma)
            } else {
                type = OrbType.SUN_CRYSTAL; // Gece tarafında Güneş simgesi (flaş)
            }
            orbs.add(new EnergyOrb(orbX, orbY, side, type));
        }
    }

    private void checkOrbCollection(Player p) {
        Rectangle pBounds = p.getBounds();
        WorldSide activeSide = getActiveSide(p);
        for (EnergyOrb orb : orbs) {
            if (!orb.collected && orb.side == activeSide && pBounds.intersects(orb.getBounds())) {
                orb.collected = true;
                if (orb.type == OrbType.WP_ORB) {
                    p.wpOrbs++;
                    triggerWpPopup(orb.x, orb.y, 1); // 1:1 WP
                } else if (orb.type == OrbType.SUN_CRYSTAL) {
                    if (gameState != null) {
                        gameState.sunCrystalTimer = 5.0;
                        if (gameState.nightFlashTimer <= 0.0) {
                            gameState.nightFlashTimer = 5.0;
                        }
                    }
                    triggerWpPopup(orb.x, orb.y, 0);
                } else if (orb.type == OrbType.MOON_ORB) {
                    if (gameState != null) {
                        gameState.moonOrbTimer = 5.0;
                        if (gameState.dayBlindTimer <= 0.0) {
                            gameState.dayBlindTimer = 5.0;
                        }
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
        dayWeapon = Projectile.ProjectileType.NORMAL;
        nightWeapon = Projectile.ProjectileType.NORMAL;
        prevDayDown = false;
        prevNightDown = false;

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
        if (plat.type == PlatformType.PHASE) {
            boolean crystalBoost = (gameState != null && gameState.isSunCrystalActive());
            return crystalBoost || plat.solidState;
        }
        return true;
    }

    private void moveHorizontal(Player p, double dt) {
        p.x += p.dx * dt;
        WorldSide activeSide = getActiveSide(p);

        if (!climbFinished) {
            if (activeSide == WorldSide.DAY) {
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

        Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (!climbFinished && plat.side != activeSide) {
                continue;
            }
            if (!isPlatformSolidForPlayer(p, plat)) {
                continue;
            }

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

        WorldSide activeSide = getActiveSide(p);
        Rectangle pBounds = p.getBounds();
        for (Platform plat : platforms) {
            if (!climbFinished && plat.side != activeSide) {
                continue;
            }
            if (!isPlatformSolidForPlayer(p, plat)) {
                continue;
            }

            Rectangle platBounds = plat.getBounds();
            if (pBounds.intersects(platBounds)) {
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

        // S (dayDown) ve Asagi Ok (nightDown) ile silah degistir (bas-cek)
        if (input.dayDown && !prevDayDown) {
            dayWeapon = nextWeapon(dayWeapon);
        }
        if (input.nightDown && !prevNightDown) {
            nightWeapon = nextWeapon(nightWeapon);
        }
        prevDayDown = input.dayDown;
        prevNightDown = input.nightDown;

        // F (dayAction1) ve SHIFT (nightAction1) ile ates et
        updateDuelPlayer(dayPlayer, dt,
                input.dayLeft, input.dayRight, input.dayJump, input.dayAction1, input.dayAction1);
        updateDuelPlayer(nightPlayer, dt,
                input.nightLeft, input.nightRight, input.nightJump, input.nightAction1, input.nightAction1);

        updateProjectiles(dt);
        checkShowdownEnd();
    }

    private Projectile.ProjectileType nextWeapon(Projectile.ProjectileType current) {
        if (current == Projectile.ProjectileType.NORMAL) {
            return Projectile.ProjectileType.TRIPLE;
        }
        if (current == Projectile.ProjectileType.TRIPLE) {
            return Projectile.ProjectileType.HEAVY;
        }
        return Projectile.ProjectileType.NORMAL;
    }

    private void updateDuelPlayer(Player p, double dt,
            boolean left, boolean right, boolean jump, boolean specialKey, boolean shootKey) {
        p.updateWeek3Timers(dt);

        if (specialKey) {
            p.activateSpecial(jumpSpeed);
        }

        if (!(p.side == WorldSide.NIGHT && p.specialActive)) {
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

        if (shootKey && p.shootCooldown <= 0.0) {
            spawnProjectile(p);
            p.shootCooldown = p.shootCooldownMax;
        }

        moveHorizontal(p, dt);
        moveVertical(p, dt);

        if (p.y > 650) {
            p.hp = Math.max(0, p.hp - 25);
            p.x = (p.side == WorldSide.DAY) ? 220 : 740;
            p.y = 200;
            p.dy = 0;
        }
    }

    private void spawnProjectile(Player shooter) {
        Projectile.ProjectileType selected = (shooter.side == WorldSide.DAY) ? dayWeapon : nightWeapon;
        Projectile.ProjectileType usedType = Projectile.ProjectileType.NORMAL;

        if (selected == Projectile.ProjectileType.TRIPLE && shooter.wpOrbs >= 1) {
            usedType = Projectile.ProjectileType.TRIPLE;
            shooter.wpOrbs -= 1;
        } else if (selected == Projectile.ProjectileType.HEAVY && shooter.wpOrbs >= 2) {
            usedType = Projectile.ProjectileType.HEAVY;
            shooter.wpOrbs -= 2;
        }

        double speed = (shooter.side == WorldSide.DAY) ? 620.0 : 540.0;
        if (usedType == Projectile.ProjectileType.HEAVY) {
            speed *= 0.72;
        }

        double vx = shooter.facing * speed;
        double startX = shooter.x + (shooter.facing > 0 ? shooter.width + 8 : -8);
        double startY = shooter.y + shooter.height / 2.0;
        int baseDamage = shooter.getShotDamage();

        if (usedType == Projectile.ProjectileType.TRIPLE) {
            gameState.projectiles.add(new Projectile(startX, startY, vx, -90.0, shooter.side, usedType, baseDamage));
            gameState.projectiles.add(new Projectile(startX, startY, vx, 0.0, shooter.side, usedType, baseDamage));
            gameState.projectiles.add(new Projectile(startX, startY, vx, 90.0, shooter.side, usedType, baseDamage));
        } else if (usedType == Projectile.ProjectileType.HEAVY) {
            gameState.projectiles.add(new Projectile(startX, startY, vx, 0.0, shooter.side, usedType, baseDamage * 2));
        } else {
            double vy = (shooter.side == WorldSide.NIGHT) ? -30.0 : 0.0;
            gameState.projectiles.add(new Projectile(startX, startY, vx, vy, shooter.side, usedType, baseDamage));
        }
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

            Player target = (proj.owner == WorldSide.DAY) ? nightPlayer : dayPlayer;

            if (proj.getBounds().intersects(target.getBounds())) {
                target.hp = Math.max(0, target.hp - proj.damage);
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

    public String getDayWeaponName() {
        return dayWeapon.name();
    }

    public String getNightWeaponName() {
        return nightWeapon.name();
    }
}
