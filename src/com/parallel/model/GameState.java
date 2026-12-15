
package com.parallel.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameState {

    public GamePhase phase = GamePhase.CLIMB;
    public double remainingTime = 75.0;
    
    // benim
    // 7 sn capraz yardim buff sureleri
    public double sunCrystalTimer = 0.0;
    public double moonOrbTimer = 0.0;

    // alarm
    public boolean swapAlarmActive = false;
    public double swapCountdown = 0.0;
    public final double SWAP_DURATION = 5.0;
    public double nextSwapTimer = 18.0;
    public boolean daySwapReady = false;
    public boolean nightSwapReady = false;
    public String swapMessage = "";

    // Ekran sallantı süresi
    public double shakeTimer = 0.0;

    // Showdown 
    public final List<Projectile> projectiles = new ArrayList<>();
    public final List<Projectile.HitEffect> hitEffects = new ArrayList<>();
    public boolean showdownInitialized = false;
    public double showdownElapsed = 0.0;
    public int collapsedTiers = 0;
    public String winnerSideText = "";

    public final Player dayPlayer;
    public final Player nightPlayer;
    public final List<EnergyOrb> orbs;
    private final double startY;

    public GameState(Player dayPlayer, Player nightPlayer, List<EnergyOrb> orbs, double startY) {
        this.dayPlayer = dayPlayer;
        this.nightPlayer = nightPlayer;
        this.orbs = orbs;
        this.startY = startY;
    }

    public void reset() {
        phase = GamePhase.CLIMB;
        remainingTime = 75.0;
        sunCrystalTimer = 0.0;
        moonOrbTimer = 0.0;
        swapAlarmActive = false;
        swapCountdown = 0.0;
        nextSwapTimer = 18.0;
        daySwapReady = false;
        nightSwapReady = false;
        swapMessage = "";
        shakeTimer = 0.0;
        projectiles.clear();
        hitEffects.clear();
        showdownInitialized = false;
        showdownElapsed = 0.0;
        collapsedTiers = 0;
        winnerSideText = "";
    }
    
    public boolean isSunCrystalActive() {
        return sunCrystalTimer > 0.0;
    }

    public boolean isMoonOrbActive() {
        return moonOrbTimer > 0.0;
    }

    // önceki paneli tamamen temizleyip temiz düello arenasını kurar
    public void prepareShowdownArena(List<Platform> activePlatforms) {
        if (showdownInitialized) {
            return;
        }

        activePlatforms.clear();
        if (orbs != null) {
            orbs.clear();
        }
        projectiles.clear();
        hitEffects.clear();

        // Kat 0: Zemin (y = 530) -> İlk 10. saniyede çöker
        addTierPlatform(activePlatforms, 0, 530, 500, 70, WorldSide.DAY, 0);
        addTierPlatform(activePlatforms, 500, 530, 500, 70, WorldSide.NIGHT, 0);

        // Kat 1: Alt platformlar (y = 420) -> 20. saniyede çöker
        addTierPlatform(activePlatforms, 90, 420, 190, 18, WorldSide.DAY, 1);
        addTierPlatform(activePlatforms, 720, 420, 190, 18, WorldSide.NIGHT, 1);

        // Kat 2: Orta köprü (y = 325) -> 30. saniyede çöker
        addTierPlatform(activePlatforms, 380, 325, 120, 18, WorldSide.DAY, 2);
        addTierPlatform(activePlatforms, 500, 325, 120, 18, WorldSide.NIGHT, 2);

        // Kat 3: Üst kanatlar (y = 225) -> 40. saniyede çöker
        addTierPlatform(activePlatforms, 140, 225, 170, 18, WorldSide.DAY, 3);
        addTierPlatform(activePlatforms, 690, 225, 170, 18, WorldSide.NIGHT, 3);

        dayPlayer.hp = dayPlayer.maxHp;
        nightPlayer.hp = nightPlayer.maxHp;
        
        dayPlayer.x = 160;
        dayPlayer.y = 530 - dayPlayer.height;
        dayPlayer.dx = 0;
        dayPlayer.dy = 0;
        dayPlayer.isGrounded = true;

        nightPlayer.x = 800;
        nightPlayer.y = 530 - nightPlayer.height;
        nightPlayer.dx = 0;
        nightPlayer.dy = 0;
        nightPlayer.isGrounded = true;

        showdownElapsed = 0.0;
        collapsedTiers = 0;
        showdownInitialized = true;
    }

    private void addTierPlatform(List<Platform> list, double x, double y, double w, double h, WorldSide side, int tier) {
        Platform p = new Platform(x, y, w, h, side);
        p.arenaTier = tier;
        list.add(p);
    }

    // showdown sırasında her 10 saniyede bir en alttaki katı düşürür
    public void updateShowdownCollapse(double dt, List<Platform> activePlatforms) {
        if (phase != GamePhase.SHOWDOWN) {
            return;
        }

        showdownElapsed += dt;
        int targetTierToCollapse = (int) (showdownElapsed / 10.0);

        if (targetTierToCollapse > collapsedTiers && collapsedTiers <= 3) {
            for (Platform p : activePlatforms) {
                if (p.arenaTier == collapsedTiers && !p.falling) {
                    p.falling = true;
                    p.fallSpeed = 40.0;
                }
            }
            shakeTimer = 0.65; // platform düşerken ekran sallantısı
            collapsedTiers++;
        }

        // ekran dışına düşen platformları listeden tamamen sil
        activePlatforms.removeIf(p -> p.broken);
    }

    public void spawnHitEffect(double x, double y, WorldSide source) {
        hitEffects.add(new Projectile.HitEffect(x, y, source));
    }

    public void updateEffects(double dt) {
        if (shakeTimer > 0.0) {
            shakeTimer = Math.max(0.0, shakeTimer - dt);
        }
        if (sunCrystalTimer > 0.0) {
            sunCrystalTimer = Math.max(0.0, sunCrystalTimer - dt);
        }
        if (moonOrbTimer > 0.0) {
            moonOrbTimer = Math.max(0.0, moonOrbTimer - dt);
        }

        Iterator<Projectile.HitEffect> it = hitEffects.iterator();
        while (it.hasNext()) {
            Projectile.HitEffect effect = it.next();
            effect.update(dt);
            if (effect.isFinished()) {
                it.remove();
            }
        }
    }

    public void updateSwapAlarm(double dt, boolean dayPressedE, boolean nightPressedEnter) {
        if (phase != GamePhase.CLIMB) {
            swapAlarmActive = false;
            return;
        }

        if (!swapAlarmActive) {
            nextSwapTimer -= dt;
            if (nextSwapTimer <= 0.0) {
                swapAlarmActive = true;
                swapCountdown = SWAP_DURATION;
                daySwapReady = false;
                nightSwapReady = false;
                swapMessage = "ALARM! E + ENTER";
                shakeTimer = 0.65; // alarm öttüğünde ekran sallantısı
            }
        } else {
            if (dayPressedE) {
                daySwapReady = true;
            }
            if (nightPressedEnter) {
                nightSwapReady = true;
            }
            if (daySwapReady && nightSwapReady) {
                // Basarili swap: +15m ve +15 WP (3 yesil kure karsiligi)
                dayPlayer.heightMeters += 15.0;
                nightPlayer.heightMeters += 15.0;
                dayPlayer.y -= 120.0;
                nightPlayer.y -= 120.0;
                dayPlayer.wpOrbs += 3;
                nightPlayer.wpOrbs += 3;
                swapMessage = "SWAP OK! +15m +15 WP";

                swapAlarmActive = false;
                swapCountdown = 0.0;
                nextSwapTimer = 18.0;
                daySwapReady = false;
                nightSwapReady = false;
                return;
            }

            swapCountdown -= dt;
            if (swapCountdown <= 0.0) {
                dayPlayer.wpOrbs = Math.max(0, dayPlayer.wpOrbs - 2);
                nightPlayer.wpOrbs = Math.max(0, nightPlayer.wpOrbs - 2);
                dayPlayer.y += 40.0;
                nightPlayer.y += 40.0;
                swapMessage = "SWAP MISSED!";
                
                swapAlarmActive = false;
                swapCountdown = 0.0;
                nextSwapTimer = 18.0;
                daySwapReady = false;
                nightSwapReady = false;
            }
        }
    }

    public void update(double dt) {
        if (phase != GamePhase.CLIMB) {
            return;
        }

        remainingTime -= dt;
        if (remainingTime <= 0) {
            remainingTime = 0;
            phase = GamePhase.SHOWDOWN;
            return;
        }

        updatePlayer(dayPlayer);
        updatePlayer(nightPlayer);
    }

    private void updatePlayer(Player p) {
        double meters = (startY - p.y) / 40.0;
        if (meters > p.heightMeters) {
            p.heightMeters = meters;
        }

        for (EnergyOrb orb : orbs) {
            if (!orb.collected && orb.side == p.side && p.getBounds().intersects(orb.getBounds())) {
                orb.collected = true;
                if (orb.type == OrbType.WP_ORB) {
                    p.wpOrbs++;
                } else {
                    p.skillOrbs++;
                }
            }
        }
    }
}
