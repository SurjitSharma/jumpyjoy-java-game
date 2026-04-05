package com.aman.jumpyjoy.game;

import android.graphics.Bitmap;

public class Sprite {
    protected Animation anim;
    private float x, y, dx, dy;

    public Sprite(Animation anim) { this.anim = anim; }

    public void update(long elapsedTime) {
        x += dx * elapsedTime;
        y += dy * elapsedTime;
        anim.update(elapsedTime);
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public void setX(float x) { this.x = x; }
    public void setY(float y) { this.y = y; }
    public int getWidth() { Bitmap img = anim.getImage(); return img != null ? img.getWidth() : 0; }
    public int getHeight() { Bitmap img = anim.getImage(); return img != null ? img.getHeight() : 0; }
    public float getVelocityX() { return dx; }
    public float getVelocityY() { return dy; }
    public void setVelocityX(float dx) { this.dx = dx; }
    public void setVelocityY(float dy) { this.dy = dy; }
    public Bitmap getImage() { return anim.getImage(); }
    public Object clone() { return new Sprite(anim); }
}
