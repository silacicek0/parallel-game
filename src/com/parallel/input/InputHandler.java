package com.parallel.input;

import java.awt.event.*;

public class InputHandler extends KeyAdapter{
    //oyuncuların tuslara basması / bırakması (girdi kontrolü)
    
    // day oyuncusu
    public boolean dayLeft; // sola yatay
    public boolean dayRight; // saga yatay
    public boolean dayJump; // ziplama
    public boolean dayDown; // asagi yon / platformdan inme
    public boolean dayAction1; // cift ziplama
    public boolean dayE; // world swap esnasinda enter ile birlikte basilan tus
    
    // night oyuncusu
    public boolean nightLeft; // sola yatay
    public boolean nightRight; // saga yatay
    public boolean nightJump; // ziplama
    public boolean nightDown; // asagi yon / platformdan inme
    public boolean nightEnter; // world swap sirasinda e ile birlikte basilan tus
    public boolean nightAction1; // ek hareket
    
    // tuslara basma
    @Override
    public void keyPressed(KeyEvent e){
        // day tusları
        if(e.getKeyCode() == KeyEvent.VK_A){
            dayLeft = true;
        } else if(e.getKeyCode() == KeyEvent.VK_D){
            dayRight = true;
        } else if(e.getKeyCode() == KeyEvent.VK_W){
            dayJump = true;
        } else if(e.getKeyCode() == KeyEvent.VK_S){
            dayDown = true;
        } else if(e.getKeyCode() == KeyEvent.VK_F){
            dayAction1 = true;
        } else if(e.getKeyCode() == KeyEvent.VK_E){
            dayE = true;
            
        // night tusları
        } else if(e.getKeyCode() == KeyEvent.VK_LEFT){
            nightLeft = true;
        } else if(e.getKeyCode() == KeyEvent.VK_RIGHT){
            nightRight = true;
        } else if(e.getKeyCode() == KeyEvent.VK_UP){
            nightJump = true;
        } else if(e.getKeyCode() == KeyEvent.VK_DOWN){
            nightDown = true;
        } else if(e.getKeyCode() == KeyEvent.VK_ENTER){
            nightEnter = true;
        } else if(e.getKeyCode() == KeyEvent.VK_SHIFT){
            nightAction1 = true;
        }
    }
    
    // tusları bırakma
    @Override
    public void keyReleased(KeyEvent e){
        // day tusları
        if(e.getKeyCode() == KeyEvent.VK_A){
            dayLeft = false;
        } else if(e.getKeyCode() == KeyEvent.VK_D){
            dayRight = false;
        } else if(e.getKeyCode() == KeyEvent.VK_W){
            dayJump = false;
        } else if(e.getKeyCode() == KeyEvent.VK_S){
            dayDown = false;
        } else if(e.getKeyCode() == KeyEvent.VK_F){
            dayAction1 = false;
        } else if(e.getKeyCode() == KeyEvent.VK_E){
            dayE = false;
            
        // night tusları
        } else if(e.getKeyCode() == KeyEvent.VK_LEFT){
            nightLeft = false;
        } else if(e.getKeyCode() == KeyEvent.VK_RIGHT){
            nightRight = false;
        } else if(e.getKeyCode() == KeyEvent.VK_UP){
            nightJump = false;
        } else if(e.getKeyCode() == KeyEvent.VK_DOWN){
            nightDown = false;
        } else if(e.getKeyCode() == KeyEvent.VK_ENTER){
            nightEnter = false;
        } else if(e.getKeyCode() == KeyEvent.VK_SHIFT){
            nightAction1 = false;
        }
    }
}

