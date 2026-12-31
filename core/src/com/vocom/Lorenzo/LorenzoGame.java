package com.vocom.Lorenzo;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.LeaderboardService;
import com.vocom.Journey.RunStats;
import com.vocom.Screens.SplashScreen;
import com.vocom.Screens.VictoryScreen;

public class LorenzoGame extends Game {

    private final LeaderboardService leaderboardService;
    private final boolean previewVictory;
    private GameAssets assets;
    private GamePrefs prefs;

    public LorenzoGame() {
        this(LeaderboardService.NOOP, false);
    }

    public LorenzoGame(LeaderboardService leaderboardService) {
        this(leaderboardService, false);
    }

    public LorenzoGame(LeaderboardService leaderboardService, boolean previewVictory) {
        this.leaderboardService = leaderboardService != null ? leaderboardService : LeaderboardService.NOOP;
        this.previewVictory = previewVictory;
    }

    @Override
    public void create() {
        assets = new GameAssets();
        prefs = GamePrefs.loadDefault();
        L10n.setCzech(prefs.isCzech());
        if (prefs.getHighScore() > 0) {
            leaderboardService.submitDistanceKm(prefs.getHighScore());
        }
        if (prefs.getBestVictoryTimeMs() > 0L) {
            leaderboardService.submitVictoryTimeMs(prefs.getBestVictoryTimeMs());
        }
        if (previewVictory) {
            setScreen(new VictoryScreen(this, new RunStats(500, 9000, 10, 142, 7, 11, 78, 542f, true, 9000)));
        } else {
            setScreen(new SplashScreen(this));
        }
    }

    public GameAssets getAssets() {
        return assets;
    }

    public GamePrefs getPrefs() {
        return prefs;
    }

    public LeaderboardService getLeaderboardService() {
        return leaderboardService;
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
