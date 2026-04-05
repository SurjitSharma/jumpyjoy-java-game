package com.aman.jumpyjoy.game;

import android.graphics.Bitmap;
import java.util.Iterator;
import java.util.LinkedList;

public class TileMap {
    private Bitmap[][] tiles;
    private LinkedList<Sprite> sprites;
    private Sprite player;

    public TileMap(int width, int height) {
        tiles = new Bitmap[width][height];
        sprites = new LinkedList<>();
    }

    public int getWidth() { return tiles.length; }
    public int getHeight() { return tiles[0].length; }

    public Bitmap getTile(int x, int y) {
        if (x < 0 || x >= getWidth() || y < 0 || y >= getHeight()) return null;
        return tiles[x][y];
    }

    public void setTile(int x, int y, Bitmap tile) { tiles[x][y] = tile; }
    public Sprite getPlayer() { return player; }
    public void setPlayer(Sprite player) { this.player = player; }
    public void addSprite(Sprite sprite) { sprites.add(sprite); }
    public void removeSprite(Sprite sprite) { sprites.remove(sprite); }
    public Iterator<Sprite> getSprites() { return sprites.iterator(); }
}
