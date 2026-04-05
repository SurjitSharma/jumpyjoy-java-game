package com.aman.jumpyjoy.game;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import com.aman.jumpyjoy.sprites.*;
import java.io.*;
import java.util.ArrayList;

public class MapLoader {
    private ArrayList<Bitmap> tiles;
    public int currentMap;
    private String difficulty = "medium";
    private AssetManager assets;

    private Sprite playerSprite, musicSprite, coinSprite, goalSprite, grubSprite, flySprite;

    public MapLoader(Context context) {
        this.assets = context.getAssets();
        loadTileImages();
        loadCreatureSprites();
        loadPowerUpSprites();
    }

    public Bitmap loadBitmap(String name) {
        try {
            InputStream is = assets.open("images/" + name);
            Bitmap bmp = BitmapFactory.decodeStream(is);
            is.close();
            return bmp;
        } catch (IOException e) {
            try {
                String[] files = assets.list("images");
                if (files != null) {
                    for (String f : files) {
                        if (f.equalsIgnoreCase(name)) {
                            InputStream is = assets.open("images/" + f);
                            Bitmap bmp = BitmapFactory.decodeStream(is);
                            is.close();
                            return bmp;
                        }
                    }
                }
            } catch (IOException e2) { }
            return null;
        }
    }

    private Bitmap getMirrorImage(Bitmap image) {
        Matrix m = new Matrix(); m.preScale(-1, 1);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), m, false);
    }

    private Bitmap getFlippedImage(Bitmap image) {
        Matrix m = new Matrix(); m.preScale(1, -1);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), m, false);
    }

    public void reset() { currentMap = 0; }

    public TileMap loadNextMap() {
        TileMap map = null;
        while (map == null) {
            currentMap++;
            try { map = loadMap("maps/" + difficulty + "_map" + currentMap + ".txt"); }
            catch (IOException ex) {
                if (currentMap >= 5) return null;
                currentMap = 0; map = null;
            }
        }
        return map;
    }

    public TileMap reloadMap() {
        try { return loadMap("maps/" + difficulty + "_map" + currentMap + ".txt"); }
        catch (IOException ex) { ex.printStackTrace(); return null; }
    }

    private TileMap loadMap(String filename) throws IOException {
        ArrayList<String> lines = new ArrayList<>();
        int width = 0;
        InputStream is = assets.open(filename);
        BufferedReader reader = new BufferedReader(new InputStreamReader(is));
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.startsWith("#")) { lines.add(line); width = Math.max(width, line.length()); }
        }
        reader.close(); is.close();

        int height = lines.size();
        TileMap newMap = new TileMap(width, height);
        for (int y = 0; y < height; y++) {
            String l = lines.get(y);
            for (int x = 0; x < l.length(); x++) {
                char ch = l.charAt(x);
                int tile = ch - 'A';
                if (tile >= 0 && tile < tiles.size()) newMap.setTile(x, y, tiles.get(tile));
                else if (ch == 'o') addSprite(newMap, coinSprite, x, y);
                else if (ch == '!') addSprite(newMap, musicSprite, x, y);
                else if (ch == '*') addSprite(newMap, goalSprite, x, y);
                else if (ch == '1') addSprite(newMap, grubSprite, x, y);
                else if (ch == '2') addSprite(newMap, flySprite, x, y);
            }
        }

        Sprite player = (Sprite) playerSprite.clone();
        player.setX(TileMapDrawer.tilesToPixels(3));
        player.setY(lines.size());
        newMap.setPlayer(player);
        return newMap;
    }

    private void addSprite(TileMap map, Sprite hostSprite, int tileX, int tileY) {
        if (hostSprite != null) {
            Sprite sprite = (Sprite) hostSprite.clone();
            sprite.setX(TileMapDrawer.tilesToPixels(tileX) + (TileMapDrawer.tilesToPixels(1) - sprite.getWidth()) / 2f);
            sprite.setY(TileMapDrawer.tilesToPixels(tileY + 1) - sprite.getHeight());
            map.addSprite(sprite);
        }
    }

    private void loadTileImages() {
        tiles = new ArrayList<>();
        char ch = 'A';
        while (true) {
            Bitmap bmp = loadBitmap(ch + ".png");
            if (bmp == null) break;
            tiles.add(bmp); ch++;
        }
    }

    private void loadCreatureSprites() {
        Bitmap[][] images = new Bitmap[4][];
        images[0] = new Bitmap[]{ loadBitmap("player.png"), loadBitmap("fly1.png"), loadBitmap("fly2.png"),
                loadBitmap("fly3.png"), loadBitmap("grub1.png"), loadBitmap("grub2.png") };
        if (images[0][0] == null) images[0][0] = loadBitmap("player.PNG");

        images[1] = new Bitmap[images[0].length];
        images[2] = new Bitmap[images[0].length];
        images[3] = new Bitmap[images[0].length];
        for (int i = 0; i < images[0].length; i++) {
            if (images[0][i] != null) {
                images[1][i] = getMirrorImage(images[0][i]);
                images[2][i] = getFlippedImage(images[0][i]);
                images[3][i] = getFlippedImage(images[1][i]);
            }
        }

        Animation[] pa = new Animation[4], fa = new Animation[4], ga = new Animation[4];
        for (int i = 0; i < 4; i++) {
            pa[i] = createAnim(images[i][0], 250);
            fa[i] = createAnim3(images[i][1], images[i][2], images[i][3], 50);
            ga[i] = createAnim2(images[i][4], images[i][5], 250);
        }
        playerSprite = new Player(pa[0], pa[1], pa[2], pa[3]);
        flySprite = new Fly(fa[0], fa[1], fa[2], fa[3]);
        grubSprite = new Grub(ga[0], ga[1], ga[2], ga[3]);
    }

    private Animation createAnim(Bitmap img, long dur) {
        Animation a = new Animation();
        if (img != null) a.addFrame(img, dur);
        return a;
    }
    private Animation createAnim2(Bitmap img1, Bitmap img2, long dur) {
        Animation a = new Animation();
        if (img1 != null) a.addFrame(img1, dur);
        if (img2 != null) a.addFrame(img2, dur);
        return a;
    }
    private Animation createAnim3(Bitmap img1, Bitmap img2, Bitmap img3, long dur) {
        Animation a = new Animation();
        if (img1 != null) a.addFrame(img1, dur);
        if (img2 != null) a.addFrame(img2, dur);
        if (img3 != null) a.addFrame(img3, dur);
        if (img2 != null) a.addFrame(img2, dur);
        return a;
    }

    private void loadPowerUpSprites() {
        Animation anim = new Animation();
        Bitmap heart = loadBitmap("heart.png");
        if (heart != null) anim.addFrame(heart, 150);
        goalSprite = new PowerUp.Goal(anim);

        anim = new Animation();
        String[] coinNames = {"coin1","coin2","coin3","coin4","coin5"};
        for (String n : coinNames) {
            Bitmap b = loadBitmap(n + ".png");
            if (b == null) b = loadBitmap(n + ".PNG");
            if (b != null) anim.addFrame(b, 250);
        }
        coinSprite = new PowerUp.Star(anim);

        anim = new Animation();
        Bitmap m1 = loadBitmap("music1.png"), m2 = loadBitmap("music2.png"), m3 = loadBitmap("music3.png");
        if (m1 != null) anim.addFrame(m1, 150);
        if (m2 != null) anim.addFrame(m2, 150);
        if (m3 != null) anim.addFrame(m3, 150);
        if (m2 != null) anim.addFrame(m2, 150);
        if (m1 == null) {
            Bitmap c = loadBitmap("coin1.png");
            if (c == null) c = loadBitmap("coin1.PNG");
            if (c != null) anim.addFrame(c, 150);
        }
        musicSprite = new PowerUp.Music(anim);
    }

    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
}
