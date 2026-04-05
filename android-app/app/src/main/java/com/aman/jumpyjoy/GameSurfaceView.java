package com.aman.jumpyjoy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.aman.jumpyjoy.game.Animation;
import com.aman.jumpyjoy.game.Sprite;
import com.aman.jumpyjoy.game.TileMap;
import com.aman.jumpyjoy.game.TileMapDrawer;
import com.aman.jumpyjoy.game.MapLoader;
import com.aman.jumpyjoy.sprites.Creature;
import com.aman.jumpyjoy.sprites.Player;
import com.aman.jumpyjoy.sprites.PowerUp;

import java.util.Iterator;

public class GameSurfaceView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final int STATE_SPLASH = 0;
    private static final int STATE_MENU = 1;
    private static final int STATE_DIFFICULTY = 2;
    private static final int STATE_PLAYING = 3;
    private static final int STATE_GAMEOVER = 4;

    public static final float GRAVITY = 0.002f;

    private Thread gameThread;
    private boolean isRunning;
    private SurfaceHolder holder;
    private Context context;

    private TileMap map;
    private MapLoader mapLoader;
    private TileMapDrawer drawer;

    private int currentState = STATE_SPLASH;
    private int collectedStars = 0;
    private int numLives = 6;
    private String difficulty = "medium";
    private boolean gameWon = false;
    private String currentPlayerName = "Player";
    private int highScore = 0;
    private int playerHighScore = 0;

    private Bitmap background;

    private boolean touchLeft = false;
    private boolean touchRight = false;
    private boolean touchJump = false;

    private int screenWidth, screenHeight;

    private Paint textPaint;
    private DatabaseHelper dbHelper;

    public GameSurfaceView(Context context) {
        super(context);
        this.context = context;
        holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);
        dbHelper = new DatabaseHelper(context);
        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        mapLoader = new MapLoader(context);
        drawer = new TileMapDrawer();
        background = mapLoader.loadBitmap("background.jpg");
        if (background == null) background = mapLoader.loadBitmap("background.JPG");
        drawer.setBackground(background);
        mapLoader.setDifficulty(difficulty);
        map = mapLoader.loadNextMap();
        dbHelper.initDB();
        highScore = dbHelper.getGlobalHighScore();

        isRunning = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        screenWidth = w;
        screenHeight = h;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        isRunning = false;
        try { if (gameThread != null) gameThread.join(); } catch (InterruptedException e) { }
    }

    public void resume() { }

    public void pause() {
        isRunning = false;
        try { if (gameThread != null) gameThread.join(); } catch (InterruptedException e) { }
    }

    @Override
    public void run() {
        long lastTime = System.currentTimeMillis();
        while (isRunning) {
            long now = System.currentTimeMillis();
            long elapsed = now - lastTime;
            lastTime = now;
            if (elapsed > 100) elapsed = 100;

            update(elapsed);

            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    screenWidth = canvas.getWidth();
                    screenHeight = canvas.getHeight();
                    synchronized (holder) { render(canvas); }
                }
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas); } catch (Exception e) { }
                }
            }

            long frameTime = System.currentTimeMillis() - now;
            if (frameTime < 16) {
                try { Thread.sleep(16 - frameTime); } catch (InterruptedException e) { }
            }
        }
    }

    // ======================== UPDATE ========================

    private void update(long elapsedTime) {
        if (currentState != STATE_PLAYING || map == null) return;
        Creature player = (Creature) map.getPlayer();
        if (player == null) return;

        if (player.getState() == Creature.STATE_DEAD) {
            map = mapLoader.reloadMap();
            return;
        }

        if (player.isAlive()) {
            float velocityX = 0;
            if (touchLeft) velocityX -= player.getMaxSpeed();
            if (touchRight) velocityX += player.getMaxSpeed();
            if (touchJump) {
                ((Player) player).jump(false);
                touchJump = false;
            }
            player.setVelocityX(velocityX);
        }

        updateCreature(player, elapsedTime);
        player.update(elapsedTime);

        Iterator<Sprite> i = map.getSprites();
        while (i.hasNext()) {
            Sprite sprite = i.next();
            if (sprite instanceof Creature) {
                Creature creature = (Creature) sprite;
                if (creature.getState() == Creature.STATE_DEAD) {
                    i.remove();
                } else {
                    updateCreature(creature, elapsedTime);
                }
            }
            sprite.update(elapsedTime);
        }
    }

    private void updateCreature(Creature creature, long elapsedTime) {
        if (!creature.isFlying()) {
            creature.setVelocityY(creature.getVelocityY() + GRAVITY * elapsedTime);
        }

        float dx = creature.getVelocityX();
        float newX = creature.getX() + dx * elapsedTime;
        int[] tile = getTileCollision(creature, newX, creature.getY());
        if (tile == null) {
            creature.setX(newX);
        } else {
            if (dx > 0) creature.setX(TileMapDrawer.tilesToPixels(tile[0]) - creature.getWidth());
            else if (dx < 0) creature.setX(TileMapDrawer.tilesToPixels(tile[0] + 1));
            creature.collideHorizontal();
        }
        if (creature instanceof Player) checkPlayerCollision((Player) creature, false);

        float dy = creature.getVelocityY();
        float oldY = creature.getY();
        float newY = oldY + dy * elapsedTime;
        tile = getTileCollision(creature, creature.getX(), newY);
        if (tile == null) {
            creature.setY(newY);
        } else {
            if (dy > 0) creature.setY(TileMapDrawer.tilesToPixels(tile[1]) - creature.getHeight());
            else if (dy < 0) creature.setY(TileMapDrawer.tilesToPixels(tile[1] + 1));
            creature.collideVertical();
        }
        if (creature instanceof Player) {
            boolean canKill = (oldY < creature.getY());
            checkPlayerCollision((Player) creature, canKill);
        }
    }

    private int[] getTileCollision(Sprite sprite, float newX, float newY) {
        float fromX = Math.min(sprite.getX(), newX);
        float fromY = Math.min(sprite.getY(), newY);
        float toX = Math.max(sprite.getX(), newX);
        float toY = Math.max(sprite.getY(), newY);

        int fromTileX = TileMapDrawer.pixelsToTiles(fromX);
        int fromTileY = TileMapDrawer.pixelsToTiles(fromY);
        int toTileX = TileMapDrawer.pixelsToTiles(toX + sprite.getWidth() - 1);
        int toTileY = TileMapDrawer.pixelsToTiles(toY + sprite.getHeight() - 1);

        for (int x = fromTileX; x <= toTileX; x++) {
            for (int y = fromTileY; y <= toTileY; y++) {
                if (x < 0 || x >= map.getWidth() || map.getTile(x, y) != null) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    private boolean isCollision(Sprite s1, Sprite s2) {
        if (s1 == s2) return false;
        if (s1 instanceof Creature && !((Creature) s1).isAlive()) return false;
        if (s2 instanceof Creature && !((Creature) s2).isAlive()) return false;
        int s1x = Math.round(s1.getX()), s1y = Math.round(s1.getY());
        int s2x = Math.round(s2.getX()), s2y = Math.round(s2.getY());
        return (s1x < s2x + s2.getWidth() && s2x < s1x + s1.getWidth() &&
                s1y < s2y + s2.getHeight() && s2y < s1y + s1.getHeight());
    }

    private Sprite getSpriteCollision(Sprite sprite) {
        Iterator<Sprite> i = map.getSprites();
        while (i.hasNext()) {
            Sprite other = i.next();
            if (isCollision(sprite, other)) return other;
        }
        return null;
    }

    private void checkPlayerCollision(Player player, boolean canKill) {
        if (!player.isAlive()) return;
        Sprite collisionSprite = getSpriteCollision(player);
        if (collisionSprite instanceof PowerUp) {
            acquirePowerUp((PowerUp) collisionSprite);
        } else if (collisionSprite instanceof Creature) {
            Creature badguy = (Creature) collisionSprite;
            if (canKill) {
                badguy.setState(Creature.STATE_DYING);
                player.setY(badguy.getY() - player.getHeight());
                player.jump(true);
            } else {
                player.setState(Creature.STATE_DYING);
                numLives--;
                if (numLives == 0) {
                    dbHelper.saveScore(currentPlayerName, collectedStars);
                    highScore = dbHelper.getGlobalHighScore();
                    playerHighScore = dbHelper.getPlayerHighScore(currentPlayerName);
                    currentState = STATE_GAMEOVER;
                }
            }
        }
    }

    private void acquirePowerUp(PowerUp powerUp) {
        map.removeSprite(powerUp);
        if (powerUp instanceof PowerUp.Star) {
            collectedStars++;
            if (collectedStars == 100) { numLives++; collectedStars = 0; }
        } else if (powerUp instanceof PowerUp.Goal) {
            map = mapLoader.loadNextMap();
            if (map == null) {
                gameWon = true;
                dbHelper.saveScore(currentPlayerName, collectedStars);
                highScore = dbHelper.getGlobalHighScore();
                playerHighScore = dbHelper.getPlayerHighScore(currentPlayerName);
                currentState = STATE_GAMEOVER;
            }
        }
    }

    // ======================== DRAW ========================

    private void render(Canvas canvas) {
        if (canvas == null) return;
        switch (currentState) {
            case STATE_SPLASH: drawSplashScreen(canvas); break;
            case STATE_MENU: drawMenuScreen(canvas); break;
            case STATE_DIFFICULTY: drawDifficultyScreen(canvas); break;
            case STATE_PLAYING: drawGameScreen(canvas); break;
            case STATE_GAMEOVER: drawGameOverScreen(canvas); break;
        }
    }

    private void drawBg(Canvas canvas) {
        if (background != null) {
            canvas.drawBitmap(background, null,
                    new android.graphics.Rect(0, 0, screenWidth, screenHeight), null);
        } else {
            canvas.drawColor(Color.rgb(20, 20, 40));
        }
        Paint gp = new Paint();
        gp.setShader(new LinearGradient(0, 0, 0, screenHeight,
                Color.argb(150, 0, 0, 0), Color.argb(220, 0, 0, 0), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, screenWidth, screenHeight, gp);
    }

    private void drawSplashScreen(Canvas canvas) {
        drawBg(canvas);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(screenHeight * 0.1f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("JUMPY JOY", screenWidth / 2f, screenHeight * 0.25f, textPaint);

        textPaint.setTextSize(screenHeight * 0.04f);
        textPaint.setColor(Color.argb(200, 200, 200, 200));
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.ITALIC));
        canvas.drawText("A 2D Platformer Adventure", screenWidth / 2f, screenHeight * 0.32f, textPaint);

        float btnW = screenWidth * 0.3f, btnH = screenHeight * 0.1f;
        float btnX = (screenWidth - btnW) / 2f, btnY = screenHeight * 0.5f;
        drawGlassPanel(canvas, btnX - 20, btnY - 20, btnW + 40, btnH + 40);
        drawStyledButton(canvas, "TAP TO PLAY", btnX, btnY, btnW, btnH, Color.rgb(30, 120, 230));

        textPaint.setTextSize(screenHeight * 0.03f);
        textPaint.setColor(Color.argb(100, 255, 255, 255));
        textPaint.setTypeface(Typeface.DEFAULT);
        canvas.drawText("v1.0", screenWidth / 2f, screenHeight * 0.92f, textPaint);
    }

    private void drawMenuScreen(Canvas canvas) {
        drawBg(canvas);
        drawGlassPanel(canvas, screenWidth * 0.02f, screenHeight * 0.03f, screenWidth * 0.35f, screenHeight * 0.15f);
        textPaint.setColor(Color.CYAN);
        textPaint.setTextSize(screenHeight * 0.045f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Player: " + currentPlayerName, screenWidth * 0.04f, screenHeight * 0.1f, textPaint);
        textPaint.setColor(Color.rgb(255, 165, 0));
        textPaint.setTextSize(screenHeight * 0.035f);
        canvas.drawText("High Score: " + playerHighScore, screenWidth * 0.04f, screenHeight * 0.15f, textPaint);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(screenHeight * 0.12f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("JUMPY JOY", screenWidth / 2f, screenHeight * 0.45f, textPaint);

        textPaint.setColor(Color.GREEN);
        textPaint.setTextSize(screenHeight * 0.06f);
        canvas.drawText("TAP TO START", screenWidth / 2f, screenHeight * 0.7f, textPaint);
    }

    private void drawDifficultyScreen(Canvas canvas) {
        drawBg(canvas);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(screenHeight * 0.08f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("SELECT DIFFICULTY", screenWidth / 2f, screenHeight * 0.2f, textPaint);

        float btnW = screenWidth * 0.35f, btnH = screenHeight * 0.12f;
        float btnX = (screenWidth - btnW) / 2f;
        drawStyledButton(canvas, "EASY", btnX, screenHeight * 0.32f, btnW, btnH, Color.rgb(50, 200, 50));
        drawStyledButton(canvas, "MEDIUM", btnX, screenHeight * 0.50f, btnW, btnH, Color.rgb(200, 200, 50));
        drawStyledButton(canvas, "HARD", btnX, screenHeight * 0.68f, btnW, btnH, Color.rgb(200, 50, 50));
    }

    private void drawGameScreen(Canvas canvas) {
        if (map == null) return;
        drawer.draw(canvas, map, screenWidth, screenHeight);

        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize(screenHeight * 0.04f);

        textPaint.setColor(Color.GREEN);
        canvas.drawText("Score: " + collectedStars, screenWidth * 0.02f, screenHeight * 0.06f, textPaint);
        textPaint.setColor(Color.YELLOW);
        canvas.drawText("Lives: " + numLives, screenWidth * 0.25f, screenHeight * 0.06f, textPaint);
        textPaint.setColor(Color.CYAN);
        canvas.drawText(currentPlayerName, screenWidth * 0.5f, screenHeight * 0.06f, textPaint);
        textPaint.setColor(Color.rgb(255, 165, 0));
        canvas.drawText("Hi: " + highScore, screenWidth * 0.75f, screenHeight * 0.06f, textPaint);

        drawTouchControls(canvas);
    }

    private void drawTouchControls(Canvas canvas) {
        Paint cp = new Paint(Paint.ANTI_ALIAS_FLAG);
        float bs = screenHeight * 0.12f;
        float m = screenWidth * 0.02f;
        float by = screenHeight - m - bs;

        cp.setColor(touchLeft ? Color.argb(150, 100, 150, 255) : Color.argb(80, 255, 255, 255));
        canvas.drawRoundRect(new RectF(m, by, m + bs, by + bs), 15, 15, cp);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(bs * 0.5f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("◀", m + bs / 2, by + bs * 0.65f, textPaint);

        cp.setColor(touchRight ? Color.argb(150, 100, 150, 255) : Color.argb(80, 255, 255, 255));
        canvas.drawRoundRect(new RectF(m * 2 + bs, by, m * 2 + bs * 2, by + bs), 15, 15, cp);
        canvas.drawText("▶", m * 2 + bs * 1.5f, by + bs * 0.65f, textPaint);

        float js = bs * 1.3f;
        cp.setColor(Color.argb(80, 255, 255, 255));
        canvas.drawRoundRect(new RectF(screenWidth - m - js, by - (js - bs) / 2,
                screenWidth - m, by + bs + (js - bs) / 2), 20, 20, cp);
        textPaint.setTextSize(js * 0.35f);
        canvas.drawText("JUMP", screenWidth - m - js / 2, by + bs / 2 + js * 0.1f, textPaint);
    }

    private void drawGameOverScreen(Canvas canvas) {
        drawBg(canvas);
        textPaint.setTextAlign(Paint.Align.CENTER);

        if (gameWon) {
            textPaint.setColor(Color.CYAN);
            textPaint.setTextSize(screenHeight * 0.1f);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText("VICTORY!", screenWidth / 2f, screenHeight * 0.2f, textPaint);
        } else {
            textPaint.setColor(Color.RED);
            textPaint.setTextSize(screenHeight * 0.1f);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText("GAME OVER", screenWidth / 2f, screenHeight * 0.2f, textPaint);
        }

        float pw = screenWidth * 0.5f, ph = screenHeight * 0.4f;
        float px = (screenWidth - pw) / 2f, py = screenHeight * 0.28f;
        drawGlassPanel(canvas, px, py, pw, ph);

        textPaint.setColor(Color.YELLOW);
        textPaint.setTextSize(screenHeight * 0.05f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("Score: " + collectedStars, screenWidth / 2f, py + ph * 0.2f, textPaint);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(screenHeight * 0.04f);
        textPaint.setTypeface(Typeface.DEFAULT);
        canvas.drawText("Difficulty: " + difficulty.toUpperCase(), screenWidth / 2f, py + ph * 0.4f, textPaint);
        canvas.drawText("Global High: " + highScore, screenWidth / 2f, py + ph * 0.6f, textPaint);
        canvas.drawText("Your High: " + playerHighScore, screenWidth / 2f, py + ph * 0.8f, textPaint);

        float bw = screenWidth * 0.3f, bh = screenHeight * 0.1f;
        drawStyledButton(canvas, "PLAY AGAIN", (screenWidth - bw) / 2f, screenHeight * 0.78f, bw, bh, Color.rgb(50, 150, 50));
    }

    private void drawGlassPanel(Canvas canvas, float x, float y, float w, float h) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.argb(40, 255, 255, 255));
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 25, 25, p);
        p.setColor(Color.argb(80, 255, 255, 255));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 25, 25, p);
    }

    private void drawStyledButton(Canvas canvas, String text, float x, float y, float w, float h, int color) {
        Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh.setColor(Color.argb(100, 0, 0, 0));
        canvas.drawRoundRect(new RectF(x + 4, y + 4, x + w + 4, y + h + 4), 15, 15, sh);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(color);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 15, 15, bg);

        Paint bd = new Paint(Paint.ANTI_ALIAS_FLAG);
        bd.setColor(Color.WHITE);
        bd.setStyle(Paint.Style.STROKE);
        bd.setStrokeWidth(2);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 15, 15, bd);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(h * 0.45f);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text, x + w / 2, y + h * 0.65f, textPaint);
    }

    // ======================== TOUCH ========================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();

        switch (currentState) {
            case STATE_SPLASH:
                if (action == MotionEvent.ACTION_DOWN) {
                    currentState = STATE_MENU;
                    currentPlayerName = "Player";
                    playerHighScore = dbHelper.getPlayerHighScore(currentPlayerName);
                }
                return true;

            case STATE_MENU:
                if (action == MotionEvent.ACTION_DOWN) currentState = STATE_DIFFICULTY;
                return true;

            case STATE_DIFFICULTY:
                if (action == MotionEvent.ACTION_DOWN) {
                    float tx = event.getX(), ty = event.getY();
                    float btnW = screenWidth * 0.35f, btnH = screenHeight * 0.12f;
                    float btnX = (screenWidth - btnW) / 2f;

                    if (tx >= btnX && tx <= btnX + btnW) {
                        if (ty >= screenHeight * 0.32f && ty <= screenHeight * 0.32f + btnH) {
                            difficulty = "easy"; startGame();
                        } else if (ty >= screenHeight * 0.50f && ty <= screenHeight * 0.50f + btnH) {
                            difficulty = "medium"; startGame();
                        } else if (ty >= screenHeight * 0.68f && ty <= screenHeight * 0.68f + btnH) {
                            difficulty = "hard"; startGame();
                        }
                    }
                }
                return true;

            case STATE_PLAYING:
                handleGameTouch(event);
                return true;

            case STATE_GAMEOVER:
                if (action == MotionEvent.ACTION_DOWN) {
                    gameWon = false; numLives = 6; collectedStars = 0;
                    mapLoader.reset();
                    mapLoader.setDifficulty(difficulty);
                    map = mapLoader.loadNextMap();
                    highScore = dbHelper.getGlobalHighScore();
                    playerHighScore = dbHelper.getPlayerHighScore(currentPlayerName);
                    currentState = STATE_MENU;
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void handleGameTouch(MotionEvent event) {
        int action = event.getActionMasked();
        int pointerCount = event.getPointerCount();

        touchLeft = false;
        touchRight = false;

        float bs = screenHeight * 0.12f;
        float m = screenWidth * 0.02f;
        float by = screenHeight - m - bs;
        float js = bs * 1.3f;

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            touchLeft = false; touchRight = false; return;
        }

        for (int i = 0; i < pointerCount; i++) {
            if (event.getActionIndex() == i && action == MotionEvent.ACTION_POINTER_UP) continue;
            float tx = event.getX(i), ty = event.getY(i);

            if (tx >= m && tx <= m + bs && ty >= by && ty <= by + bs) touchLeft = true;
            if (tx >= m * 2 + bs && tx <= m * 2 + bs * 2 && ty >= by && ty <= by + bs) touchRight = true;
            if (tx >= screenWidth - m - js && tx <= screenWidth - m &&
                    ty >= by - (js - bs) / 2 && ty <= by + bs + (js - bs) / 2) touchJump = true;
        }
    }

    private void startGame() {
        mapLoader.reset();
        mapLoader.setDifficulty(difficulty);
        map = mapLoader.loadNextMap();
        collectedStars = 0; numLives = 6; gameWon = false;
        currentState = STATE_PLAYING;
    }
}
