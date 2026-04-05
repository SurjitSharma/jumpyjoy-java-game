package com.aman.jumpyjoy.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import com.aman.jumpyjoy.sprites.Creature;
import java.util.Iterator;

public class TileMapDrawer {
    private static final int TILE_SIZE = 64;
    private static final int TILE_SIZE_BITS = 6;
    private Bitmap background;

    public static int pixelsToTiles(float pixels) { return pixelsToTiles(Math.round(pixels)); }
    public static int pixelsToTiles(int pixels) { return pixels >> TILE_SIZE_BITS; }
    public static int tilesToPixels(int numTiles) { return numTiles << TILE_SIZE_BITS; }

    public void setBackground(Bitmap background) { this.background = background; }
    public Bitmap getBackground() { return background; }

    public void draw(Canvas canvas, TileMap map, int screenWidth, int screenHeight) {
        if (map == null) return;
        Sprite player = map.getPlayer();
        if (player == null) return;

        int mapWidth = tilesToPixels(map.getWidth());
        int offsetX = screenWidth / 2 - Math.round(player.getX()) - TILE_SIZE;
        offsetX = Math.min(offsetX, 0);
        offsetX = Math.max(offsetX, screenWidth - mapWidth);
        int offsetY = screenHeight - tilesToPixels(map.getHeight());

        if (background == null || screenHeight > background.getHeight()) canvas.drawColor(Color.BLACK);

        if (background != null) {
            int bgW = background.getWidth(), bgH = background.getHeight();
            int diff = screenWidth - mapWidth;
            int x = diff != 0 ? offsetX * (screenWidth - bgW) / diff : 0;
            int y = screenHeight - bgH;
            canvas.drawBitmap(background, new Rect(0, 0, bgW, bgH), new Rect(x, y, x + bgW, y + bgH), null);
        }

        int firstTileX = pixelsToTiles(-offsetX);
        int lastTileX = firstTileX + pixelsToTiles(screenWidth) + 1;
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = firstTileX; x <= lastTileX; x++) {
                Bitmap image = map.getTile(x, y);
                if (image != null) canvas.drawBitmap(image, tilesToPixels(x) + offsetX, tilesToPixels(y) + offsetY, null);
            }
        }

        Bitmap playerImg = player.getImage();
        if (playerImg != null) canvas.drawBitmap(playerImg, Math.round(player.getX()) + offsetX, Math.round(player.getY()) + offsetY, null);

        Iterator<Sprite> i = map.getSprites();
        while (i.hasNext()) {
            Sprite sprite = i.next();
            int sx = Math.round(sprite.getX()) + offsetX;
            int sy = Math.round(sprite.getY()) + offsetY;
            Bitmap img = sprite.getImage();
            if (img != null) canvas.drawBitmap(img, sx, sy, null);
            if (sprite instanceof Creature && sx >= 0 && sx < screenWidth) ((Creature) sprite).wakeUp();
        }
    }
}
