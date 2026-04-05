package com.aman.jumpyjoy.game;

import android.graphics.Bitmap;
import java.util.ArrayList;

public class Animation {

    private ArrayList<AnimFrame> frames;
    private int currFrameIndex;
    private long animTime;
    private long totalDuration;

    public Animation() { this(new ArrayList<AnimFrame>(), 0); }

    private Animation(ArrayList<AnimFrame> frames, long totalDuration) {
        this.frames = frames;
        this.totalDuration = totalDuration;
        start();
    }

    public Object clone() { return new Animation(new ArrayList<>(frames), totalDuration); }

    public synchronized void addFrame(Bitmap image, long duration) {
        totalDuration += duration;
        frames.add(new AnimFrame(image, totalDuration));
    }

    public synchronized void start() { animTime = 0; currFrameIndex = 0; }

    public synchronized void update(long elapsedTime) {
        if (frames.size() > 1) {
            animTime += elapsedTime;
            if (animTime >= totalDuration) { animTime = animTime % totalDuration; currFrameIndex = 0; }
            while (animTime > getFrame(currFrameIndex).endTime) currFrameIndex++;
        }
    }

    public synchronized Bitmap getImage() {
        if (frames.size() == 0) return null;
        return getFrame(currFrameIndex).image;
    }

    private AnimFrame getFrame(int i) { return frames.get(i); }

    private static class AnimFrame {
        Bitmap image;
        long endTime;
        AnimFrame(Bitmap image, long endTime) { this.image = image; this.endTime = endTime; }
    }
}
