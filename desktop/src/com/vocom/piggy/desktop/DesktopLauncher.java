package com.vocom.piggy.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.vocom.Lorenzo.LorenzoGame;

public class DesktopLauncher {
    public static void main(String[] arg) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Lorenzo");
        config.setWindowedMode(960, 720);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new LorenzoGame(), config);
    }
}
