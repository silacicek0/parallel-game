package com.parallel.model;

import java.util.List;

public class GameState {

    public GamePhase phase = GamePhase.CLIMB;
    public double remainingTime = 75.0; // 75 saniyelik tırmanma süresi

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
        // yükseklik (40 piksel = 1 metre) kabul etcez
        double meters = (startY - p.y) / 40.0;
        if (meters > p.heightMeters) {
            p.heightMeters = meters;
        }

        // küre toplama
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
