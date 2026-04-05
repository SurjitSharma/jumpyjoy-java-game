/*
 * This file is part of the JumpyJoy Java 2D Game.
 * 
 * Description: Main game engine managing game states and logic.
 * 
 * Author: Original Author (if known)
 * Date: (Add date if needed)
 */

package com.Aman.tilegame;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Iterator;
import com.Aman.db.DatabaseManager;

import com.Aman.graphics.*;
import com.Aman.input.*;
import com.Aman.test.GameCore;
import com.Aman.tilegame.sprites.*;

/**
 * GameManager manages all parts of the game.
 */
public class GameEngine extends GameCore {

    public static void main(String[] args) {
        new GameEngine().run();
    }

    public static final float GRAVITY = 0.002f;

    private Point pointCache = new Point();
    private TileMap map;
    private MapLoader mapLoader;
    private InputManager inputManager;
    private TileMapDrawer drawer;

    private GameAction moveLeft;
    private GameAction moveRight;
    private GameAction jump;
    private GameAction start;
    private GameAction exit;
    private int collectedStars = 0;
    private int numLives = 6;

    private static final int STATE_LOGIN = 0;
    private static final int STATE_PLAYING = 1;
    private static final int STATE_GAMEOVER = 2;
    private static final int STATE_MENU = 3;
    private static final int STATE_SPLASH = 4;
    private static final int STATE_DIFFICULTY = 5;
    private int currentState = STATE_SPLASH; // Start at SPLASH

    private StringBuilder username = new StringBuilder();
    private StringBuilder password = new StringBuilder();
    private boolean focusUsername = true;
    private String loginMessage = "";

    private int highScore = 0;
    private int playerHighScore = 0; // New variable
    private String currentPlayerName = "Guest";
    private GameAction click;
    private String difficulty = "medium";
    private boolean gameWon = false;

    // Difficulty Actions
    private GameAction diffEasy;
    private GameAction diffMed;
    private GameAction diffHard;

    public void init() {
        super.init();

        // set up input manager
        initInput();

        // start resource manager
        mapLoader = new MapLoader(screen.getFullScreenWindow().getGraphicsConfiguration());

        // load resources
        drawer = new TileMapDrawer();
        drawer.setBackground(mapLoader.loadImage("background.jpg"));

        // load first map
        map = mapLoader.loadNextMap();
        DatabaseManager.initDB();
        highScore = DatabaseManager.getGlobalHighScore();
    }

    /**
     * Closes any resurces used by the GameManager.
     */
    public void stop() {
        super.stop();

    }

    private void initInput() {
        moveLeft = new GameAction("moveLeft");
        moveRight = new GameAction("moveRight");
        jump = new GameAction("jump", GameAction.DETECT_INITAL_PRESS_ONLY);
        start = new GameAction("start", GameAction.DETECT_INITAL_PRESS_ONLY);
        exit = new GameAction("exit", GameAction.DETECT_INITAL_PRESS_ONLY);

        inputManager = new InputManager(screen.getFullScreenWindow());
        inputManager.setCursor(InputManager.INVISIBLE_CURSOR);

        inputManager.mapToKey(moveLeft, KeyEvent.VK_LEFT);
        inputManager.mapToKey(moveRight, KeyEvent.VK_RIGHT);
        inputManager.mapToKey(jump, KeyEvent.VK_SPACE);
        inputManager.mapToKey(start, KeyEvent.VK_ENTER);
        inputManager.mapToKey(exit, KeyEvent.VK_ESCAPE);

        diffEasy = new GameAction("easy", GameAction.DETECT_INITAL_PRESS_ONLY);
        diffMed = new GameAction("medium", GameAction.DETECT_INITAL_PRESS_ONLY);
        diffHard = new GameAction("hard", GameAction.DETECT_INITAL_PRESS_ONLY);

        inputManager.mapToKey(diffEasy, KeyEvent.VK_1);
        inputManager.mapToKey(diffMed, KeyEvent.VK_2);
        inputManager.mapToKey(diffHard, KeyEvent.VK_3);

        click = new GameAction("click", GameAction.DETECT_INITAL_PRESS_ONLY);
        inputManager.mapToMouse(click, InputManager.MOUSE_BUTTON_1);
    }

    private void checkInput(long elapsedTime) {

        if (exit.isPressed()) {
            stop();
        }

        if (currentState == STATE_SPLASH) {
            if (start.isPressed()) {
                // Enter key -> Play as Guest
                currentState = STATE_MENU;
                currentPlayerName = "Guest";
                playerHighScore = DatabaseManager.getPlayerHighScore("Guest");
                loginMessage = "Welcome Guest!";
            }
            // Check for 'L' key for Login -> we can add a key mapping or just check typed
            // messages if we didn't add an action.
            // Adding an action is better but requires initInput change.
            // We can check typed messages for 'l' or 'L'.
            String typed = inputManager.getTypedMessages();
            if (typed.toLowerCase().contains("l")) {
                currentState = STATE_LOGIN;
                loginMessage = "";
                username.setLength(0);
                password.setLength(0);
                focusUsername = true;
            }
            // Also check mouse clicks on buttons
            if (click.isPressed()) {
                int mx = inputManager.getMouseX();
                int my = inputManager.getMouseY();
                int sw = screen.getWidth();

                // Button 1: Start Game (Guest)
                // e.g., center 300, 200 size 200x50
                if (mx >= sw / 2 - 100 && mx <= sw / 2 + 100 && my >= 300 && my <= 350) {
                    currentState = STATE_MENU;
                    currentPlayerName = "Guest";
                    playerHighScore = DatabaseManager.getPlayerHighScore("Guest");
                    loginMessage = "Welcome Guest!";
                }

                // Button 2: Login
                if (mx >= sw / 2 - 100 && mx <= sw / 2 + 100 && my >= 400 && my <= 450) {
                    currentState = STATE_LOGIN;
                    loginMessage = "";
                    username.setLength(0);
                    password.setLength(0);
                    focusUsername = true;
                }
            }
            return;
        }

        if (currentState == STATE_LOGIN) {
            String input = inputManager.getTypedMessages();
            for (int i = 0; i < input.length(); i++) {
                char c = input.charAt(i);
                if (c == '\b') { // Backspace
                    if (focusUsername) {
                        if (username.length() > 0)
                            username.setLength(username.length() - 1);
                    } else {
                        if (password.length() > 0)
                            password.setLength(password.length() - 1);
                    }
                } else if (c == '\n' || c == '\r') { // Enter
                    if (focusUsername) { // If on username, enter moves to password
                        if (username.length() > 0)
                            focusUsername = false;
                    } else { // If on password, enter tries to login
                        String u = username.toString().trim();
                        String p = password.toString().trim();

                        if (u.isEmpty() || p.isEmpty()) {
                            loginMessage = "Fields cannot be empty or just spaces!";
                        } else if (u.length() < 3 || p.length() < 3) {
                            loginMessage = "Username/Password must be at least 3 chars!";
                        } else if (u.contains(" ") || p.contains(" ")) {
                            loginMessage = "Spaces are not allowed!";
                        } else {
                            String result = DatabaseManager.loginOrRegister(u, p);
                            if (result.equals("Login Successful!") || result.equals("New User Registered!")) {
                                currentState = STATE_MENU;
                                currentPlayerName = u;
                                playerHighScore = DatabaseManager.getPlayerHighScore(currentPlayerName);
                                loginMessage = result;
                            } else {
                                loginMessage = result;
                            }
                        }
                    }
                } else if (c == '\t') {
                    focusUsername = !focusUsername;
                } else if (!Character.isISOControl(c)) {
                    if (focusUsername)
                        username.append(c);
                    else
                        password.append(c);
                }
            }
            return;
        }

        if (currentState == STATE_MENU) {
            // Remove direct difficulty toggle here if we have a separate screen,
            // or keep it for convenience. "make screen for that" suggests moving it.
            // Let's move it entirely to the new screen.

            if (start.isPressed() || jump.isPressed()) {
                currentState = STATE_DIFFICULTY; // Go to Difficulty Screen
            }
            return;
        }

        if (currentState == STATE_DIFFICULTY) {
            boolean diffSelected = false;

            if (diffEasy.isPressed()) {
                difficulty = "easy";
                diffSelected = true;
            } else if (diffMed.isPressed()) {
                difficulty = "medium";
                diffSelected = true;
            } else if (diffHard.isPressed()) {
                difficulty = "hard";
                diffSelected = true;
            }

            // Mouse interaction for Difficulty Buttons
            if (click.isPressed()) {
                int mx = inputManager.getMouseX();
                int my = inputManager.getMouseY();
                int sw = screen.getWidth();
                int bx = sw / 2 - 100;

                // Button 1: Easy (y=200)
                if (mx >= bx && mx <= bx + 200 && my >= 200 && my <= 250) {
                    difficulty = "easy";
                    diffSelected = true;
                }
                // Button 2: Medium (y=300)
                else if (mx >= bx && mx <= bx + 200 && my >= 300 && my <= 350) {
                    difficulty = "medium";
                    diffSelected = true;
                }
                // Button 3: Hard (y=400)
                else if (mx >= bx && mx <= bx + 200 && my >= 400 && my <= 450) {
                    difficulty = "hard";
                    diffSelected = true;
                }
            }

            if (diffSelected) {
                mapLoader.setDifficulty(difficulty);
                mapLoader.currentMap = 0;
                map = mapLoader.loadNextMap();
                currentState = STATE_PLAYING;
            }
            return;
        }

        if (currentState == STATE_GAMEOVER) {
            if (start.isPressed()) {
                currentState = STATE_MENU;
                gameWon = false;
                numLives = 6;
                collectedStars = 0;
                mapLoader.currentMap = 0;
                map = mapLoader.loadNextMap();
                // Refresh high scores
                highScore = DatabaseManager.getGlobalHighScore();
                playerHighScore = DatabaseManager.getPlayerHighScore(currentPlayerName);
            }

            // Check for Quit Button Click
            if (click.isPressed()) {
                int mx = inputManager.getMouseX();
                int my = inputManager.getMouseY();
                // Button coords: (screen.getWidth()/2 - 100, 400, 200, 50)
                int bx = screen.getWidth() / 2 - 100;
                int by = 500;
                if (mx >= bx && mx <= bx + 200 && my >= by && my <= by + 50) {
                    gameWon = false;
                    currentState = STATE_LOGIN;
                    numLives = 6;
                    collectedStars = 0;
                    mapLoader.currentMap = 0;
                    map = mapLoader.loadNextMap();
                    password.setLength(0); // Clear password
                    loginMessage = "";
                    focusUsername = true;
                    // Refresh high score
                    highScore = DatabaseManager.getGlobalHighScore();
                }
            }
            return;
        }

        Player player = (Player) map.getPlayer();
        if (player.isAlive()) {
            float velocityX = 0;
            if (moveLeft.isPressed()) {
                velocityX -= player.getMaxSpeed();
            }
            if (moveRight.isPressed()) {
                velocityX += player.getMaxSpeed();
            }
            if (jump.isPressed()) {
                player.jump(false);
            }
            player.setVelocityX(velocityX);
        }

    }

    public void draw(Graphics2D g) {
        int sw = screen.getWidth();
        int sh = screen.getHeight();

        if (currentState == STATE_SPLASH) {
            drawCreativeBackground(g);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 60));
            drawCenteredString(g, "JUMPY JOY", sw, 150);

            drawGlassPanel(g, sw / 2 - 150, 250, 300, 250);

            drawStyledButton(g, "Start as Guest", sw / 2 - 100, 300, 200, 50, Color.BLUE);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 14));
            drawCenteredString(g, "(Press Enter)", 200, sw / 2 - 100, 365);

            drawStyledButton(g, "Login", sw / 2 - 100, 400, 200, 50, Color.DARK_GRAY);
            g.setColor(Color.WHITE);
            drawCenteredString(g, "(Press 'L')", 200, sw / 2 - 100, 465);
            return;
        }

        if (currentState == STATE_MENU) {
            drawCreativeBackground(g);
            drawGlassPanel(g, 20, 20, 300, 80);
            g.setColor(Color.CYAN);
            g.setFont(new Font("Arial", Font.BOLD, 22));
            g.drawString("Player: " + currentPlayerName, 40, 55);
            g.setColor(Color.ORANGE);
            g.setFont(new Font("Arial", Font.PLAIN, 18));
            g.drawString("High Score: " + playerHighScore, 40, 85);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 70));
            drawCenteredString(g, "JUMPY JOY", sw, 220);

            g.setColor(Color.GREEN);
            g.setFont(new Font("Arial", Font.BOLD, 40));
            drawCenteredString(g, "Press ENTER to Start", sw, 400);

            return;
        }

        if (currentState == STATE_DIFFICULTY) {
            drawCreativeBackground(g);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Dialog", Font.BOLD, 50));
            drawCenteredString(g, "SELECT DIFFICULTY", sw, 120);

            int bx = (sw - 250) / 2;

            drawStyledButton(g, "EASY (1)", bx, 200, 250, 60, new Color(50, 200, 50));
            drawStyledButton(g, "MEDIUM (2)", bx, 300, 250, 60, new Color(200, 200, 50));
            drawStyledButton(g, "HARD (3)", bx, 400, 250, 60, new Color(200, 50, 50));

            return;
        }

        if (currentState == STATE_LOGIN) {
            drawCreativeBackground(g);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 50));
            drawCenteredString(g, "JumpyJoy Login", sw, 120);

            drawGlassPanel(g, sw / 2 - 200, 180, 400, 300);

            g.setFont(new Font("Arial", Font.PLAIN, 28));
            g.setColor(Color.WHITE);
            String uStr = "Username: " + username.toString() + (focusUsername ? "|" : "");
            drawCenteredString(g, uStr, 400, sw / 2 - 200, 260);

            // Mask password
            String passMasked = "";
            for (int k = 0; k < password.length(); k++)
                passMasked += "*";
            String pStr = "Password: " + passMasked + (!focusUsername ? "|" : "");
            drawCenteredString(g, pStr, 400, sw / 2 - 200, 330);

            g.setColor(Color.PINK);
            g.setFont(new Font("Arial", Font.ITALIC, 20));
            drawCenteredString(g, loginMessage, 400, sw / 2 - 200, 400);

            g.setColor(Color.LIGHT_GRAY);
            g.setFont(new Font("Arial", Font.PLAIN, 18));
            String help = "Use Tab to switch, Enter to login, Esc to quit";
            drawCenteredString(g, help, sw, sh - 60);
            return;
        }

        if (currentState == STATE_GAMEOVER) {
            drawCreativeBackground(g);

            // Title
            if (gameWon) {
                g.setColor(Color.CYAN);
                g.setFont(new Font("Arial", Font.BOLD, 60));
                drawCenteredString(g, "VICTORY!", screen.getWidth(), 150);
            } else {
                g.setColor(Color.RED);
                g.setFont(new Font("Arial", Font.BOLD, 60));
                drawCenteredString(g, "GAME OVER", screen.getWidth(), 150);
            }

            // Results Panel
            int panelW = 400;
            int panelH = 200;
            int panelX = (screen.getWidth() - panelW) / 2;
            int panelY = 200;

            g.setColor(new Color(255, 255, 255, 30));
            g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
            g.setColor(Color.WHITE);
            g.drawRoundRect(panelX, panelY, panelW, panelH, 20, 20);

            g.setFont(new Font("Arial", Font.BOLD, 24));
            g.setColor(Color.YELLOW);
            drawCenteredString(g, "Current Score: " + collectedStars, panelW, panelX, panelY + 40);

            g.setFont(new Font("Arial", Font.PLAIN, 18));
            g.setColor(Color.WHITE);
            drawCenteredString(g, "Difficulty: " + difficulty.toUpperCase(), panelW, panelX, panelY + 80);
            drawCenteredString(g, "Global High Score: " + highScore, panelW, panelX, panelY + 120);
            drawCenteredString(g, "Your High Score: " + playerHighScore, panelW, panelX, panelY + 160);

            // Instructions
            g.setColor(Color.LIGHT_GRAY);
            g.setFont(new Font("Arial", Font.ITALIC, 18));
            String enterMsg = "Press ENTER to Return to Menu";
            drawCenteredString(g, enterMsg, screen.getWidth(), 450);

            // Button
            drawStyledButton(g, "Logout", sw / 2 - 100, 500, 200, 50, Color.DARK_GRAY);

            return;
        }

        drawer.draw(g, map, screen.getWidth(), screen.getHeight());
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 18));
        g.drawString("Press ESC for EXIT.", 10.0f, 20.0f);

        g.setColor(Color.GREEN);
        g.drawString("Score: " + collectedStars, 250.0f, 20.0f);

        g.setColor(Color.YELLOW);
        g.drawString("Lives: " + (numLives), 400.0f, 20.0f);

        g.setColor(Color.CYAN);
        g.drawString("Player: " + currentPlayerName, 550.0f, 20.0f);

        g.setColor(Color.ORANGE);
        g.drawString("High Score: " + highScore, 10.0f, 50.0f);

        // g.setColor(Color.WHITE);
        // g.drawString("Home: " + mapLoader.currentMap, 700.0f, 20.0f);

    }

    /**
     * Gets the current map.
     */
    public TileMap getMap() {
        return map;
    }

    /**
     * Gets the tile that a Sprites collides with. Only the
     * Sprite's X or Y should be changed, not both. Returns null
     * if no collision is detected.
     */
    public Point getTileCollision(Sprite sprite, float newX, float newY) {
        float fromX = Math.min(sprite.getX(), newX);
        float fromY = Math.min(sprite.getY(), newY);
        float toX = Math.max(sprite.getX(), newX);
        float toY = Math.max(sprite.getY(), newY);

        // get the tile locations
        int fromTileX = TileMapDrawer.pixelsToTiles(fromX);
        int fromTileY = TileMapDrawer.pixelsToTiles(fromY);
        int toTileX = TileMapDrawer.pixelsToTiles(
                toX + sprite.getWidth() - 1);
        int toTileY = TileMapDrawer.pixelsToTiles(
                toY + sprite.getHeight() - 1);

        // check each tile for a collision
        for (int x = fromTileX; x <= toTileX; x++) {
            for (int y = fromTileY; y <= toTileY; y++) {
                if (x < 0 || x >= map.getWidth() ||
                        map.getTile(x, y) != null) {
                    // collision found, return the tile
                    pointCache.setLocation(x, y);
                    return pointCache;
                }
            }
        }

        // no collision found
        return null;
    }

    /**
     * Checks if two Sprites collide with one another. Returns
     * false if the two Sprites are the same. Returns false if
     * one of the Sprites is a Creature that is not alive.
     */
    public boolean isCollision(Sprite s1, Sprite s2) {
        // if the Sprites are the same, return false
        if (s1 == s2) {
            return false;
        }

        // if one of the Sprites is a dead Creature, return false
        if (s1 instanceof Creature && !((Creature) s1).isAlive()) {
            return false;
        }
        if (s2 instanceof Creature && !((Creature) s2).isAlive()) {
            return false;
        }

        // get the pixel location of the Sprites
        int s1x = Math.round(s1.getX());
        int s1y = Math.round(s1.getY());
        int s2x = Math.round(s2.getX());
        int s2y = Math.round(s2.getY());

        // check if the two sprites' boundaries intersect
        return (s1x < s2x + s2.getWidth() &&
                s2x < s1x + s1.getWidth() &&
                s1y < s2y + s2.getHeight() &&
                s2y < s1y + s1.getHeight());
    }

    /**
     * Gets the Sprite that collides with the specified Sprite,
     * or null if no Sprite collides with the specified Sprite.
     */
    public Sprite getSpriteCollision(Sprite sprite) {

        // run through the list of Sprites
        Iterator<Sprite> i = map.getSprites();
        while (i.hasNext()) {
            Sprite otherSprite = i.next();
            if (isCollision(sprite, otherSprite)) {
                // collision found, return the Sprite
                return otherSprite;
            }
        }

        // no collision found
        return null;
    }

    /**
     * Updates Animation, position, and velocity of all Sprites
     * in the current map.
     */
    public void update(long elapsedTime) {
        Creature player = (Creature) map.getPlayer();

        // player is dead! start map over
        if (player.getState() == Creature.STATE_DEAD) {
            map = mapLoader.reloadMap();
            return;
        }

        // get keyboard/mouse input
        checkInput(elapsedTime);

        if (currentState != STATE_PLAYING) {
            return;
        }

        // update player
        updateCreature(player, elapsedTime);
        player.update(elapsedTime);

        // update other sprites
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
            // normal update
            sprite.update(elapsedTime);
        }
    }

    /**
     * Updates the creature, applying gravity for creatures that
     * aren't flying, and checks collisions.
     */
    private void updateCreature(Creature creature,
            long elapsedTime) {

        // apply gravity
        if (!creature.isFlying()) {
            creature.setVelocityY(creature.getVelocityY() +
                    GRAVITY * elapsedTime);
        }

        // change x
        float dx = creature.getVelocityX();
        float oldX = creature.getX();
        float newX = oldX + dx * elapsedTime;
        Point tile = getTileCollision(creature, newX, creature.getY());
        if (tile == null) {
            creature.setX(newX);
        } else {
            // line up with the tile boundary
            if (dx > 0) {
                creature.setX(
                        TileMapDrawer.tilesToPixels(tile.x) -
                                creature.getWidth());
            } else if (dx < 0) {
                creature.setX(
                        TileMapDrawer.tilesToPixels(tile.x + 1));
            }
            creature.collideHorizontal();
        }
        if (creature instanceof Player) {
            checkPlayerCollision((Player) creature, false);
        }

        // change y
        float dy = creature.getVelocityY();
        float oldY = creature.getY();
        float newY = oldY + dy * elapsedTime;
        tile = getTileCollision(creature, creature.getX(), newY);
        if (tile == null) {
            creature.setY(newY);
        } else {
            // line up with the tile boundary
            if (dy > 0) {
                creature.setY(
                        TileMapDrawer.tilesToPixels(tile.y) -
                                creature.getHeight());
            } else if (dy < 0) {
                creature.setY(
                        TileMapDrawer.tilesToPixels(tile.y + 1));
            }
            creature.collideVertical();
        }
        if (creature instanceof Player) {
            boolean canKill = (oldY < creature.getY());
            checkPlayerCollision((Player) creature, canKill);
        }

    }

    /**
     * Checks for Player collision with other Sprites. If
     * canKill is true, collisions with Creatures will kill
     * them.
     */
    public void checkPlayerCollision(Player player,
            boolean canKill) {
        if (!player.isAlive()) {
            return;
        }

        // check for player collision with other sprites
        Sprite collisionSprite = getSpriteCollision(player);
        if (collisionSprite instanceof PowerUp) {
            acquirePowerUp((PowerUp) collisionSprite);
        } else if (collisionSprite instanceof Creature) {
            Creature badguy = (Creature) collisionSprite;
            if (canKill) {
                // kill the badguy and make player bounce
                badguy.setState(Creature.STATE_DYING);
                player.setY(badguy.getY() - player.getHeight());
                player.jump(true);
            } else {
                // player dies!
                player.setState(Creature.STATE_DYING);
                numLives--;
                if (numLives == 0) {
                    DatabaseManager.saveScore(currentPlayerName, collectedStars);
                    highScore = DatabaseManager.getGlobalHighScore();
                    playerHighScore = DatabaseManager.getPlayerHighScore(currentPlayerName);
                    currentState = STATE_GAMEOVER;
                }
            }
        }
    }

    /**
     * Gives the player the speicifed power up and removes it
     * from the map.
     */
    public void acquirePowerUp(PowerUp powerUp) {
        // remove it from the map
        map.removeSprite(powerUp);

        if (powerUp instanceof PowerUp.Star) {
            // do something here, like give the player points
            collectedStars++;
            if (collectedStars == 100) {
                numLives++;
                collectedStars = 0;
            }

        } else if (powerUp instanceof PowerUp.Music) {
            // change the music

        } else if (powerUp instanceof PowerUp.Goal) {
            // advance to next map
            map = mapLoader.loadNextMap();
            if (map == null) {
                gameWon = true;
                DatabaseManager.saveScore(currentPlayerName, collectedStars);
                highScore = DatabaseManager.getGlobalHighScore();
                playerHighScore = DatabaseManager.getPlayerHighScore(currentPlayerName);
                currentState = STATE_GAMEOVER;
            }
        }
    }

    private void drawCreativeBackground(Graphics2D g) {
        int sw = screen.getWidth();
        int sh = screen.getHeight();
        Image bg = drawer.getBackground();

        if (bg != null) {
            g.drawImage(bg, 0, 0, sw, sh, null);
        } else {
            g.setColor(new Color(20, 20, 40));
            g.fillRect(0, 0, sw, sh);
        }

        // Apply a dark vignette/overlay
        GradientPaint gp = new GradientPaint(0, 0, new Color(0, 0, 0, 150), 0, sh, new Color(0, 0, 0, 220));
        g.setPaint(gp);
        g.fillRect(0, 0, sw, sh);

        // Animated particles
        g.setColor(new Color(255, 255, 255, 30));
        for (int i = 0; i < 5; i++) {
            int x = (int) (System.currentTimeMillis() / (10 + i) % sw);
            int y = (int) (System.currentTimeMillis() / (20 + i) % sh);
            g.fillOval(x, y, 10 + i * 5, 10 + i * 5);
        }
    }

    private void drawGlassPanel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(255, 255, 255, 40));
        g.fillRoundRect(x, y, w, h, 25, 25);
        g.setColor(new Color(255, 255, 255, 80));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, w, h, 25, 25);
        g.setStroke(new BasicStroke(1));
    }

    private boolean drawStyledButton(Graphics2D g, String text, int x, int y, int w, int h, Color baseColor) {
        int mx = inputManager.getMouseX();
        int my = inputManager.getMouseY();
        boolean hover = (mx >= x && mx <= x + w && my >= y && my <= y + h);
        Color drawColor = hover ? baseColor.brighter() : baseColor;

        g.setColor(new Color(0, 0, 0, 100));
        g.fillRoundRect(x + 4, y + 4, w, h, 15, 15);
        g.setColor(drawColor);
        g.fillRoundRect(x, y, w, h, 15, 15);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(hover ? 3 : 1));
        g.drawRoundRect(x, y, w, h, 15, 15);
        g.setStroke(new BasicStroke(1));
        g.setFont(new Font("Arial", Font.BOLD, 22));
        g.setColor(Color.WHITE);
        drawCenteredString(g, text, w, x, y + h / 2 + 8);
        return hover;
    }

    private void drawCenteredString(Graphics2D g, String text, int width, int y) {
        int x = (width - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    private void drawCenteredString(Graphics2D g, String text, int rectWidth, int rectX, int y) {
        int x = rectX + (rectWidth - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

}