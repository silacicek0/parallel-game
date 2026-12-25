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

    private PlatformType lastDayPlatformType = PlatformType.NORMAL;
    private PlatformType lastNightPlatformType = PlatformType.NORMAL;

    private int dayLives = 5;
    private int nightLives = 5;
    private final List<SkyHazard> skyHazards = new java.util.ArrayList<>();
    private final List<SkyHazard> skyHazardPool = new java.util.ArrayList<>();
    private double dayHazardTimer = 3.5;
    private double nightHazardTimer = 5.0;

    private double lastDayPlatX = 110.0;
    private double lastDayPlatW = 160.0;
    private double lastNightPlatX = 610.0;
    private double lastNightPlatW = 160.0;

    private double dayStartX;
    private double nightStartX;
    private double dayStartY;
    private double nightStartY;

    private double remainingTime = 75.0;
    private boolean climbFinished = false;

    private double moveSpeed = 260.0;
    private double gravity = 1150.0;
    private double jumpSpeed = -590.0;

    private double dayCameraY = 0.0;
    private double nightCameraY = 0.0;
    private double highestPlatformY = 520.0;

    private boolean wpPopupActive = false;
    private int lastWpGain = 0;
    private double wpPopupTimer = 0.0;
    private double wpPopupX = 0.0;
    private double wpPopupY = 0.0;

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

        platforms.add(new Platform(110, 395, 160, 18, WorldSide.DAY));
        platforms.add(new Platform(610, 395, 160, 18, WorldSide.NIGHT));
        highestPlatformY = 395.0;

        generatePlatformsUpTo(-1200.0);

        lastDayPlatformType = PlatformType.NORMAL;
        lastNightPlatformType = PlatformType.NORMAL;

        dayLives = 5;
        nightLives = 5;
        skyHazards.clear();
        if (skyHazardPool.isEmpty()) {
            for (int i = 0; i < 10; i++) {
                SkyHazard h = new SkyHazard(-100, -100, 0, WorldSide.DAY);
                h.active = false;
                skyHazardPool.add(h);
            }
        } else {
            for (SkyHazard h : skyHazardPool) {
                h.active = false;
            }
        }
        dayHazardTimer = 2.5 + random.nextDouble() * 3.5;
        nightHazardTimer = 3.0 + random.nextDouble() * 4.0;
    }

    public void start() {
        lastTimeNanos = System.nanoTime();

        if (timer == null) {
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
        }

        if (!timer.isRunning()) {
            timer.start();
        }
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
                    gameState.initShowdownBonusHp(dayLives, nightLives);
                    gameState.prepareShowdownArena(platforms);
                }
                return;
            }

            updateClimbPlayer(dayPlayer, dt, input.dayLeft, input.dayRight, input.dayJump, input.daySpecial);
            updateClimbPlayer(nightPlayer, dt, input.nightLeft, input.nightRight, input.nightJump, input.nightSpecial);

            updateMeters(dayPlayer);
            updateMeters(nightPlayer);

            checkOrbCollection(dayPlayer);
            checkOrbCollection(nightPlayer);

            updateSkyHazards(dt);
            if (dayLives <= 0 || nightLives <= 0) {
                return;
            }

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

        if (!(p.side == WorldSide.DAY && p.specialActive)) {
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

        // CLIMB asamasinda asagi dusen oyuncuyu en yakin platforma geri isinla
        WorldSide activeSide = getActiveSide(p);
        double camY = (activeSide == WorldSide.DAY) ? dayCameraY : nightCameraY;
        if (p.y > camY + 640.0) {
            Platform safe = null;
            double bestDist = Double.MAX_VALUE;
            for (Platform plat : platforms) {
                if (plat.side == activeSide && !plat.broken && plat.y >= camY + 40 && plat.y <= camY + 520) {
                    double dist = Math.abs(plat.y - (camY + 300));
                    if (dist < bestDist) {
                        bestDist = dist;
                        safe = plat;
                    }
                }
            }
            if (safe != null) {
                p.x = safe.x + (safe.width - p.width) / 2.0;
                p.y = safe.y - p.height;
            } else {
                p.x = (activeSide == WorldSide.DAY) ? 200.0 : 700.0;
                p.y = camY + 200.0;
            }
            p.dx = 0;
            p.dy = 0;
            p.isGrounded = false;
        }
    }

    private void updateCameraAndGeneration() {
        double leftPlayerY = (dayPlayer.x < 500.0) ? dayPlayer.y : nightPlayer.y;
        double rightPlayerY = (nightPlayer.x >= 500.0) ? nightPlayer.y : dayPlayer.y;

        dayCameraY = updateSingleCamera(leftPlayerY, dayCameraY);
        nightCameraY = updateSingleCamera(rightPlayerY, nightCameraY);

        double highestCameraY = Math.min(dayCameraY, nightCameraY);
        generatePlatformsUpTo(highestCameraY - 700.0);
    }

    private double updateSingleCamera(double playerY, double currentCameraY) {
        double targetCameraY = Math.min(0.0, playerY - 260.0);

        if (playerY - currentCameraY > 460.0) {
            targetCameraY = Math.min(0.0, playerY - 460.0);
        }
        if (playerY - currentCameraY < 120.0) {
            targetCameraY = Math.min(0.0, playerY - 120.0);
        }

        double factor = (targetCameraY > currentCameraY) ? 0.55 : 0.25;
        return currentCameraY + (targetCameraY - currentCameraY) * factor;
    }

    private void generatePlatformsUpTo(double targetY) {
        while (highestPlatformY > targetY) {
            double stepY = 90.0 + random.nextInt(23); // 90 - 112 px arasi (rahat ziplanabilir)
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

        double prevX = (side == WorldSide.DAY) ? lastDayPlatX : lastNightPlatX;
        double prevW = (side == WorldSide.DAY) ? lastDayPlatW : lastNightPlatW;
        double prevCenter = prevX + prevW / 2.0;

        double platX = minX + random.nextDouble() * Math.max(1.0, maxX - minX);

        double newCenter = platX + platWidth / 2.0;
        double minCenterDelta = 85.0; // yatay mesafeyi makul tut
        if (Math.abs(newCenter - prevCenter) < minCenterDelta) {
            double candidateRight = prevCenter + minCenterDelta - platWidth / 2.0;
            double candidateLeft = prevCenter - minCenterDelta - platWidth / 2.0;

            boolean rightFits = candidateRight <= maxX;
            boolean leftFits = candidateLeft >= minX;

            if (rightFits && leftFits) {
                platX = random.nextBoolean() ? candidateRight : candidateLeft;
            } else if (rightFits) {
                platX = candidateRight;
            } else if (leftFits) {
                platX = candidateLeft;
            } else {
                platX = (prevCenter < (minX + maxX) / 2.0 + platWidth / 2.0) ? maxX : minX;
            }
        }

        if (platWidth > prevW + 25.0) {
            platWidth = Math.max(105.0, prevW + 15.0);
            maxX = (side == WorldSide.DAY)
                    ? (500.0 - platWidth - 20.0)
                    : (1000.0 - platWidth - 20.0);
            platX = Math.max(minX, Math.min(maxX, platX));
        }

        if (side == WorldSide.DAY) {
            lastDayPlatX = platX;
            lastDayPlatW = platWidth;
        } else {
            lastNightPlatX = platX;
            lastNightPlatW = platWidth;
        }

        PlatformType lastType = (side == WorldSide.DAY) ? lastDayPlatformType : lastNightPlatformType;
        boolean blockBreakable = (lastType == PlatformType.BREAKABLE);
        boolean blockPhase = (lastType == PlatformType.PHASE);

        PlatformType pType = PlatformType.NORMAL;
        double r = random.nextDouble();

        if (r < 0.20 && !blockBreakable) {
            pType = PlatformType.BREAKABLE;
        } else if (r < 0.38 && !blockPhase) {
            pType = PlatformType.PHASE;
        } else if (r < 0.20 && blockBreakable && !blockPhase) {
            pType = PlatformType.PHASE;
        }

        if (side == WorldSide.DAY) {
            lastDayPlatformType = pType;
        } else {
            lastNightPlatformType = pType;
        }

        Platform newPlat = new Platform(platX, y, platWidth, platHeight, side, pType);
        newPlat.updateVisuals(0.0, System.nanoTime() / 1_000_000_000.0);
        platforms.add(newPlat);

        if (random.nextDouble() < 0.65) {
            double orbX = platX + (platWidth / 2.0) - 9.0;
            double orbY = y - 28.0;
            double orbRoll = random.nextDouble();
            OrbType type;
            if (orbRoll < 0.60) {
                type = OrbType.WP_ORB;
            } else if (orbRoll < 0.90) {
                type = OrbType.SKILL_ORB;
            } else if (side == WorldSide.DAY) {
                type = OrbType.MOON_ORB;
            } else {
                type = OrbType.SUN_CRYSTAL;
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
                    triggerWpPopup(orb.x, orb.y, 1);
                } else if (orb.type == OrbType.SUN_CRYSTAL || orb.type == OrbType.MOON_ORB) {
                    if (gameState != null) {
                        if (p.side == WorldSide.DAY) {
                            gameState.moonOrbTimer = 5.0;
                            if (gameState.dayBlindTimer <= 0.0) {
                                gameState.dayBlindTimer = 5.0;
                            }
                        } else {
                            gameState.sunCrystalTimer = 5.0;
                            if (gameState.nightFlashTimer <= 0.0) {
                                gameState.nightFlashTimer = 5.0;
                            }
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
        dayPlayer.hp = dayPlayer.maxHp;
        nightPlayer.hp = nightPlayer.maxHp;

        if (gameState != null) {
            gameState.reset();
            gameState.remainingTime = remainingTime;
        }
        initProceduralWorld();

        dayLives = 5;
        nightLives = 5;

        start();

        if (onUpdate != null) {
            onUpdate.run();
        }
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
            double minX = (activeSide == WorldSide.DAY) ? 0.0 : 500.0;
            double maxX = (activeSide == WorldSide.DAY) ? 500.0 : 1000.0;

            if (p.dx < 0 && p.x < minX) {
                p.x = maxX - p.width;
            } else if (p.dx > 0 && p.x + p.width > maxX) {
                p.x = minX;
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

                    if (plat.type == PlatformType.BREAKABLE && !plat.broken) {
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

        if (input.dayDown && !prevDayDown) {
            dayWeapon = nextWeapon(dayWeapon);
        }
        if (input.nightDown && !prevNightDown) {
            nightWeapon = nextWeapon(nightWeapon);
        }
        prevDayDown = input.dayDown;
        prevNightDown = input.nightDown;

        updateDuelPlayer(dayPlayer, dt,
                input.dayLeft, input.dayRight, input.dayJump, input.daySpecial, input.dayAction1);
        updateDuelPlayer(nightPlayer, dt,
                input.nightLeft, input.nightRight, input.nightJump, input.nightSpecial, input.nightAction1);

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

        if (!(p.side == WorldSide.DAY && p.specialActive)) {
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
            gameState.applyShowdownDamage(p.side, 10.0); // 25.0 idi, dusuruldu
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
            gameState.projectiles.add(new Projectile(startX, startY, vx, 0.0, shooter.side, usedType, (int) Math.round(baseDamage * 1.6)));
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
                gameState.applyShowdownDamage(target.side, proj.damage);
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

    private void updateSkyHazards(double dt) {
        dayHazardTimer -= dt;
        if (dayHazardTimer <= 0.0) {
            spawnSkyHazard(WorldSide.DAY, dayCameraY);
            dayHazardTimer = 3.5 + random.nextDouble() * 4.5;
        }

        nightHazardTimer -= dt;
        if (nightHazardTimer <= 0.0) {
            spawnSkyHazard(WorldSide.NIGHT, nightCameraY);
            nightHazardTimer = 4.0 + random.nextDouble() * 5.0;
        }

        Iterator<SkyHazard> it = skyHazards.iterator();
        while (it.hasNext()) {
            SkyHazard h = it.next();
            h.update(dt);

            if (h.x < -60 || h.x > 1060) {
                h.active = false;
                it.remove();
                continue;
            }

            if (checkHazardHit(dayPlayer, h)) {
                h.active = false;
                it.remove();
                dayLives = Math.max(0, dayLives - 1);
                if (gameState != null) {
                    gameState.shakeTimer = 0.45;
                    if (dayLives == 0) {
                        gameState.winnerSideText = "NIGHT";
                        stop();
                        return;
                    }
                }
                continue;
            }

            if (checkHazardHit(nightPlayer, h)) {
                h.active = false;
                it.remove();
                nightLives = Math.max(0, nightLives - 1);
                if (gameState != null) {
                    gameState.shakeTimer = 0.45;
                    if (nightLives == 0) {
                        gameState.winnerSideText = "DAY";
                        stop();
                        return;
                    }
                }
            }
        }
    }

    private void spawnSkyHazard(WorldSide side, double camY) {
        boolean fromLeft = random.nextBoolean();
        double minX = (side == WorldSide.DAY) ? 0.0 : 500.0;
        double maxX = (side == WorldSide.DAY) ? 500.0 : 1000.0;
        double startX = fromLeft ? (minX - 30.0) : (maxX + 30.0);
        double speed = (side == WorldSide.DAY) ? (135.0 + random.nextInt(65)) : (115.0 + random.nextInt(55));
        double vx = fromLeft ? speed : -speed;
        double startY = camY + 80.0 + random.nextDouble() * 340.0;

        SkyHazard reused = null;
        for (SkyHazard h : skyHazardPool) {
            if (!h.active) {
                reused = h;
                break;
            }
        }

        if (reused == null) {
            reused = new SkyHazard(startX, startY, vx, side);
            skyHazardPool.add(reused);
        } else {
            reused.reset(startX, startY, vx, side);
        }

        skyHazards.add(reused);
    }

    private boolean checkHazardHit(Player p, SkyHazard h) {
        if (p == null || !h.active) {
            return false;
        }
        boolean playerInLeft = p.x < 500.0;
        boolean hazardInLeft = h.x < 500.0;
        return playerInLeft == hazardInLeft && p.getBounds().intersects(h.getBounds());
    }

    public List<SkyHazard> getSkyHazards() {
        return skyHazards;
    }

    public int getDayLives() {
        return dayLives;
    }

    public int getNightLives() {
        return nightLives;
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
