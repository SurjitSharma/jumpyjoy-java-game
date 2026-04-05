package com.aman.jumpyjoy;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "jumpyjoy.db";
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY, password TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS scores (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT, score INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS users");
        db.execSQL("DROP TABLE IF EXISTS scores");
        onCreate(db);
    }

    public void initDB() {
        getWritableDatabase().close();
    }

    public int getGlobalHighScore() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT MAX(score) FROM scores", null);
        int score = 0;
        if (c.moveToFirst()) score = c.getInt(0);
        c.close();
        return score;
    }

    public int getPlayerHighScore(String username) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT MAX(score) FROM scores WHERE username = ?", new String[]{username});
        int score = 0;
        if (c.moveToFirst()) score = c.getInt(0);
        c.close();
        return score;
    }

    public void saveScore(String username, int score) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("username", username);
        cv.put("score", score);
        db.insert("scores", null, cv);
    }

    public String loginOrRegister(String username, String password) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT password FROM users WHERE username = ?", new String[]{username});
        if (c.moveToFirst()) {
            String storedPass = c.getString(0);
            c.close();
            if (storedPass.equals(password)) return "Login Successful!";
            else return "Wrong Password!";
        } else {
            c.close();
            ContentValues cv = new ContentValues();
            cv.put("username", username);
            cv.put("password", password);
            db.insert("users", null, cv);
            return "New User Registered!";
        }
    }
}
