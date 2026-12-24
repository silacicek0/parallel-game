package com.parallel.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameState {

    public GamePhase phase = GamePhase.CLIMB;
    public double remainingTime = 75.0;

    // 5 sn capraz yardim buff sureleri
    public double sunCrystalTimer = 0.0;
    public double moonOrbTimer = 0.0;

    // (Gunduz kararma / Gece flas)
    public double dayBlindTimer = 0.0;
    public double nightFlashTimer = 0.0;

    // alarm ve swap durumlari
    public boolean swapAlarmActive = false;
    public double swapCountdown = 0.0;
    public final double SWAP_DURATION = 5.0;
    public double nextSwapTimer = 18.0;
    public boolean daySwapReady = false;
    public boolean nightSwapReady = false;
    public boolean worldsSwapped = false;
    public String swapMessage = "";
    public double swapFeedbackTimer = 0.0;

    // Ekran sallantı süresi
    public double shakeTimer = 0.0;

    // Showdown ekstra can (kalan can basina %20 maxHp)
    public double dayBonusHp = 0.0;
    public double dayBonusMaxHp = 0.0;
    public double nightBonusHp = 0.0;
    public double nightBonusMaxHp = 0.0;

    // Showdown
    public final List<Projectile> projectiles = new ArrayList<>();
    public final List<Projectile.HitEffect> hitEffects = new ArrayList<>();
    public boolean showdownInitialized = false;  //arenanın sadece 1 kere olusturulmasını kontrol etmede kullanıyrz
    public double showdownElapsed = 0.0;
    public final double COLLAPSE_INTERVAL = 20.0; // her katın çökme süresi 20 sn
    public int collapsedTiers = 0;
    public String winnerSideText = "";

    public final Player dayPlayer;
    public final Player nightPlayer;
    public final List<EnergyOrb> orbs;

    public GameState(Player dayPlayer, Player nightPlayer, List<EnergyOrb> orbs) {
        this.dayPlayer = dayPlayer;
        this.nightPlayer = nightPlayer;
        this.orbs = orbs;
    }

    public void reset() {
        phase = GamePhase.CLIMB;
        remainingTime = 75.0;
        sunCrystalTimer = 0.0;
        moonOrbTimer = 0.0;
        dayBlindTimer = 0.0;
        nightFlashTimer = 0.0;
        swapAlarmActive = false;
        swapCountdown = 0.0;
        nextSwapTimer = 18.0;
        daySwapReady = false;
        nightSwapReady = false;
        worldsSwapped = false;
        swapMessage = "";
        swapFeedbackTimer = 0.0;
        shakeTimer = 0.0;
        dayBonusHp = 0.0;
        dayBonusMaxHp = 0.0;
        nightBonusHp = 0.0;
        nightBonusMaxHp = 0.0;
        projectiles.clear();
        hitEffects.clear();
        showdownInitialized = false;
        showdownElapsed = 0.0;
        collapsedTiers = 0;
        winnerSideText = "";
    }

    //kalan her can başına %20 ekstra can
    public void initShowdownBonusHp(int dayLives, int nightLives) {
        dayBonusMaxHp = Math.max(0, dayLives) * 0.20 * dayPlayer.maxHp;
        dayBonusHp = dayBonusMaxHp;
        nightBonusMaxHp = Math.max(0, nightLives) * 0.20 * nightPlayer.maxHp;
        nightBonusHp = nightBonusMaxHp;
    }

    public void applyShowdownDamage(WorldSide targetSide, double damage) {
        if (damage <= 0.0) {
            return;
        }
        if (targetSide == WorldSide.DAY) {  //önce ekstradan sonra asıl hpdan damage
            double absorbed = Math.min(dayBonusHp, damage);
            dayBonusHp -= absorbed;
            double remaining = damage - absorbed;
            if (remaining > 0.0) {
                dayPlayer.hp = Math.max(0, (int) Math.round(dayPlayer.hp - remaining));
            }
        } else {
            double absorbed = Math.min(nightBonusHp, damage);
            nightBonusHp -= absorbed;
            double remaining = damage - absorbed;
            if (remaining > 0.0) {
                nightPlayer.hp = Math.max(0, (int) Math.round(nightPlayer.hp - remaining));
            }
        }
    }

    public double getSwapProgress() {
        if (phase != GamePhase.CLIMB) {
            return 0.0;
        }
        if (swapAlarmActive) {
            return 1.0;
        }
        return Math.max(0.0, Math.min(1.0, (18.0 - nextSwapTimer) / 18.0));
    }

    public boolean isSunCrystalActive() {
        return sunCrystalTimer > 0.0;
    }

    public boolean isMoonOrbActive() {
        return moonOrbTimer > 0.0;
    }

    public void prepareShowdownArena(List<Platform> activePlatforms) {
        if (showdownInitialized) {
            return;
        }

        worldsSwapped = false;
        dayBlindTimer = 0.0;
        nightFlashTimer = 0.0;
        swapFeedbackTimer = 0.0;

        activePlatforms.clear();
        if (orbs != null) {
            orbs.clear();
        }
        projectiles.clear();
        hitEffects.clear();

        // Kat 0: Zemin (y = 530) -> 20. saniyede çöker
        addTierPlatform(activePlatforms, 0, 530, 500, 70, WorldSide.DAY, 0);
        addTierPlatform(activePlatforms, 500, 530, 500, 70, WorldSide.NIGHT, 0);

        // Kat 1: Alt platformlar (y = 420) -> 40. saniyede çöker
        addTierPlatform(activePlatforms, 90, 420, 190, 18, WorldSide.DAY, 1);
        addTierPlatform(activePlatforms, 720, 420, 190, 18, WorldSide.NIGHT, 1);

        // Kat 2: Orta köprü (y = 325) -> 60. saniyede çöker
        addTierPlatform(activePlatforms, 380, 325, 120, 18, WorldSide.DAY, 2);
        addTierPlatform(activePlatforms, 500, 325, 120, 18, WorldSide.NIGHT, 2);

        // Kat 3: Üst kanatlar (y = 225) -> 80. saniyede çöker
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

        // Duelloda farkli silah tiplerini hemen kullanabilmek icin en az 3 WP
        if (dayPlayer.wpOrbs < 3) {
            dayPlayer.wpOrbs = 3;
        }
        if (nightPlayer.wpOrbs < 3) {
            nightPlayer.wpOrbs = 3;
        }

        showdownElapsed = 0.0;
        collapsedTiers = 0;
        showdownInitialized = true;
    }

    private void addTierPlatform(List<Platform> list, double x, double y, double w, double h, WorldSide side, int tier) {
        Platform p = new Platform(x, y, w, h, side);
        p.arenaTier = tier;
        list.add(p);
    }

    public void updateShowdownCollapse(double dt, List<Platform> activePlatforms) {
        if (phase != GamePhase.SHOWDOWN) {
            return;
        }

        showdownElapsed += dt;
        int targetTierToCollapse = (int) (showdownElapsed / COLLAPSE_INTERVAL);

        if (targetTierToCollapse > collapsedTiers && collapsedTiers <= 3) {
            for (Platform p : activePlatforms) {
                if (p.arenaTier == collapsedTiers && !p.falling) {
                    p.falling = true;
                    p.fallSpeed = 40.0;
                }
            }
            shakeTimer = 0.65;
            collapsedTiers++;
        }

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
        if (dayBlindTimer > 0.0) {
            dayBlindTimer = Math.max(0.0, dayBlindTimer - dt);
        }
        if (nightFlashTimer > 0.0) {
            nightFlashTimer = Math.max(0.0, nightFlashTimer - dt);
        }
        if (swapFeedbackTimer > 0.0) {
            swapFeedbackTimer = Math.max(0.0, swapFeedbackTimer - dt);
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
                shakeTimer = 0.65;
            }
        } else {
            if (dayPressedE) {
                daySwapReady = true;
            }
            if (nightPressedEnter) {
                nightSwapReady = true;
            }
            if (daySwapReady && nightSwapReady) {
                worldsSwapped = !worldsSwapped;

                double tempX = dayPlayer.x;
                double tempY = dayPlayer.y;
                dayPlayer.x = nightPlayer.x;
                dayPlayer.y = nightPlayer.y;
                nightPlayer.x = tempX;
                nightPlayer.y = tempY;

                dayPlayer.dx = 0.0;
                dayPlayer.dy = 0.0;
                dayPlayer.isGrounded = false;

                nightPlayer.dx = 0.0;
                nightPlayer.dy = 0.0;
                nightPlayer.isGrounded = false;

                dayPlayer.heightMeters += 15.0;
                nightPlayer.heightMeters += 15.0;
                dayPlayer.wpOrbs += 2;
                nightPlayer.wpOrbs += 2;
                swapMessage = "SWAP OK! +15m +2 WP";
                swapFeedbackTimer = 2.0;

                swapAlarmActive = false;
                swapCountdown = 0.0;
                nextSwapTimer = 18.0;
                daySwapReady = false;
                nightSwapReady = false;
                return;
            }

            swapCountdown -= dt;
            if (swapCountdown <= 0.0) {
                if (daySwapReady && !nightSwapReady) {
                    if (nightPlayer.wpOrbs > 0) {
                        nightPlayer.wpOrbs = Math.max(0, nightPlayer.wpOrbs - 2);
                        swapMessage = "NIGHT MISSED! -2 WP";
                    } else {
                        swapMessage = "NO WP! FALLING";
                    }
                    nightPlayer.dy = 0.0;
                    nightPlayer.isGrounded = false;
                } else if (!daySwapReady && nightSwapReady) {
                    if (dayPlayer.wpOrbs > 0) {
                        dayPlayer.wpOrbs = Math.max(0, dayPlayer.wpOrbs - 2);
                        swapMessage = "DAY MISSED! -2 WP";
                    } else {
                        swapMessage = "NO WP! FALLING";
                    }
                    dayPlayer.dy = 0.0;
                    dayPlayer.isGrounded = false;
                } else {
                    if (dayPlayer.wpOrbs > 0 || nightPlayer.wpOrbs > 0) {
                        dayPlayer.wpOrbs = Math.max(0, dayPlayer.wpOrbs - 1);
                        nightPlayer.wpOrbs = Math.max(0, nightPlayer.wpOrbs - 1);
                        swapMessage = "BOTH MISSED! -1 WP";
                    } else {
                        swapMessage = "NO WP! FALLING";
                    }
                    dayPlayer.dy = 0.0;
                    nightPlayer.dy = 0.0;
                    dayPlayer.isGrounded = false;
                    nightPlayer.isGrounded = false;
                }

                swapFeedbackTimer = 2.5;
                shakeTimer = 0.5;

                swapAlarmActive = false;
                swapCountdown = 0.0;
                nextSwapTimer = 18.0;
                daySwapReady = false;
                nightSwapReady = false;
            }
        }
    }
}