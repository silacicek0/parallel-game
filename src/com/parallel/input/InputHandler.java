package com.parallel.input;

import java.awt.event.*;

public class InputHandler extends KeyAdapter{
    //oyuncuların tuslara basması / bırakması (girdi kontrolü)
    
    // day oyuncusu
    public boolean dayLeft;
    public boolean dayRight;
    public boolean dayJump;
    public boolean dayDown;
    public boolean dayAction1;
    public boolean dayAction2;
    
    // night oyuncusu
    public boolean nightLeft;
    public boolean nightRight;
    public boolean nightJump;
    public boolean nightDown;
    public boolean nightEnter;
    public boolean nightAction1;
    public boolean nightAction2;
    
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
            dayAction2 = true;
            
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
        } else if(e.getKeyCode() == KeyEvent.VK_SPACE){
            nightAction2 = true;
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
            dayAction2 = false;
            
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
        } else if(e.getKeyCode() == KeyEvent.VK_SPACE){
            nightAction2 = false;
        } 
    }
}

