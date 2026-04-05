package com.aman.jumpyjoy.sprites;

import com.aman.jumpyjoy.game.Animation;
import com.aman.jumpyjoy.game.Sprite;

import java.lang.reflect.Constructor;

public abstract class PowerUp extends Sprite {

    public PowerUp(Animation anim) {
        super(anim);
    }

    public Object clone() {
        Constructor<?> constructor = getClass().getConstructors()[0];
        try {
            return constructor.newInstance(
                    (Animation) anim.clone()
            );
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static class Star extends PowerUp {
        public Star(Animation anim) {
            super(anim);
        }
    }

    public static class Music extends PowerUp {
        public Music(Animation anim) {
            super(anim);
        }
    }

    public static class Goal extends PowerUp {
        public Goal(Animation anim) {
            super(anim);
        }
    }
}
