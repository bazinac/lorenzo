package com.vocom.Lorenzo;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Screens.SplashScreen;

public class LorenzoGame extends Game {

    private GameAssets assets;
    private GamePrefs prefs;

    @Override
    public void create() {
        assets = new GameAssets();
        prefs = GamePrefs.loadDefault();
        setScreen(new SplashScreen(this));
    }

    public GameAssets getAssets() {
        return assets;
    }

    public GamePrefs getPrefs() {
        return prefs;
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
        if (assets != null) {
            assets.dispose();
        }
    }

}
