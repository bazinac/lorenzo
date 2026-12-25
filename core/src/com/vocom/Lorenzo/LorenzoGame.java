package com.vocom.Lorenzo;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.vocom.Helpers.AssetLoader;
import com.vocom.Screens.SplashScreen;

public class LorenzoGame extends Game {

    @Override
    public void create() {
        AssetLoader.load();
        setScreen(new SplashScreen(this));
    }

    @Override
    public void setScreen(Screen screen) {
        final Screen previous = getScreen();
        super.setScreen(screen);
        if (previous != null && previous != screen) {
            Gdx.app.postRunnable(new Runnable() {
                @Override
                public void run() {
                    previous.dispose();
                }
            });
        }
    }

    @Override
    public void dispose() {
        Screen current = getScreen();
        if (current != null) {
            current.dispose();
        }
        super.dispose();
        AssetLoader.dispose();
    }

}
