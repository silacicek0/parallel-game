package com.parallel.input;

import java.awt.event.*;

public class InputHandler extends KeyAdapter {
    // oyuncuların tuslara basması / bırakması (girdi kontrolü)

    // day oyuncusu
    public boolean dayLeft;     // A - sola yatay
    public boolean dayRight;    // D - saga yatay
    public boolean dayJump;     // W - ziplama
    public boolean dayDown;     // S - silah degistirme (duello)
    public boolean dayAction1;  // F - ates etme (duello)
    public boolean daySpecial;  // Q - ozel guc (dash)
    public boolean dayE;        // E - world swap

    // night oyuncusu
    public boolean nightLeft;    // Sol ok - sola yatay
    public boolean nightRight;   // Sag ok - saga yatay
    public boolean nightJump;    // Yukari ok - ziplama
    public boolean nightDown;    // Asagi ok - silah degistirme (duello)
    public boolean nightEnter;   // Enter - world swap
    public boolean nightAction1; // Shift - ates etme (duello)
    public boolean nightSpecial; // Numpad 0 / 0 - ozel guc (double jump)

    // tuslara basma
    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        // day tusları
        if (code == KeyEvent.VK_A) {
            dayLeft = true;
        } else if (code == KeyEvent.VK_D) {
            dayRight = true;
        } else if (code == KeyEvent.VK_W) {
            dayJump = true;
        } else if (code == KeyEvent.VK_S) {
            dayDown = true;
        } else if (code == KeyEvent.VK_F) {
            dayAction1 = true;
        } else if (code == KeyEvent.VK_Q) {
            daySpecial = true;
        } else if (code == KeyEvent.VK_E) {
            dayE = true;

            // night tusları
        } else if (code == KeyEvent.VK_LEFT) {
            nightLeft = true;
        } else if (code == KeyEvent.VK_RIGHT) {
            nightRight = true;
        } else if (code == KeyEvent.VK_UP) {
            nightJump = true;
        } else if (code == KeyEvent.VK_DOWN) {
            nightDown = true;
        } else if (code == KeyEvent.VK_ENTER) {
            nightEnter = true;
        } else if (code == KeyEvent.VK_SHIFT) {
            nightAction1 = true;
        } else if (code == KeyEvent.VK_NUMPAD0 || code == KeyEvent.VK_0) {
            nightSpecial = true;
        }
    }

    // tusları bırakma
    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();

        // day tusları
        if (code == KeyEvent.VK_A) {
            dayLeft = false;
        } else if (code == KeyEvent.VK_D) {
            dayRight = false;
        } else if (code == KeyEvent.VK_W) {
            dayJump = false;
        } else if (code == KeyEvent.VK_S) {
            dayDown = false;
        } else if (code == KeyEvent.VK_F) {
            dayAction1 = false;
        } else if (code == KeyEvent.VK_Q) {
            daySpecial = false;
        } else if (code == KeyEvent.VK_E) {
            dayE = false;

            // night tusları
        } else if (code == KeyEvent.VK_LEFT) {
            nightLeft = false;
        } else if (code == KeyEvent.VK_RIGHT) {
            nightRight = false;
        } else if (code == KeyEvent.VK_UP) {
            nightJump = false;
        } else if (code == KeyEvent.VK_DOWN) {
            nightDown = false;
        } else if (code == KeyEvent.VK_ENTER) {
            nightEnter = false;
        } else if (code == KeyEvent.VK_SHIFT) {
            nightAction1 = false;
        } else if (code == KeyEvent.VK_NUMPAD0 || code == KeyEvent.VK_0) {
            nightSpecial = false;
        }
    }
}
