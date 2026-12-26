package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.vocom.GameWorld.GameRenderer;
import com.vocom.GameWorld.GameWorld;
import com.vocom.Helpers.InputHandler;
import com.vocom.Lorenzo.LorenzoGame;

public class GameScreen implements Screen {

    private static final int GAME_WIDTH = 960;
    private static final int GAME_HEIGHT = 720;

    private final GameWorld world;
    private final GameRenderer renderer;

    private float runTime = 0;

    public GameScreen(LorenzoGame game) {
        this(game, 0);
    }

    public GameScreen(LorenzoGame game, int startCountryIndex) {
        world = new GameWorld(GAME_WIDTH, GAME_HEIGHT, game, startCountryIndex);
        renderer = new GameRenderer(world, game.getAssets(), game.getPrefs(), GAME_WIDTH, GAME_HEIGHT);

        Gdx.input.setInputProcessor(new InputHandler(world, renderer, renderer.getViewport()));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void render(float delta) {
        runTime += delta;
        world.update(delta);
        if (!world.isVictory()) {
            renderer.render(delta, runTime);
        }
    }

    @Override
    public void resize(int width, int height) {
        renderer.resize(width, height);
    }

    @Override
    public void show() {
    }

    @Override
    public void hide() {
        renderer.restoreFonts();
    }

    @Override
    public void pause() {
        world.onAppPause();
    }

    @Override
    public void resume() {
        world.onAppResume();
    }

    @Override
    public void dispose() {
        if (renderer != null) {
            renderer.restoreFonts();
            renderer.dispose();
        }
    }

}
