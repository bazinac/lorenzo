package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.InputHandler;
import com.vocom.Helpers.SoundController;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Lorenzo.LorenzoGame;

public class IntroScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float TEXT_SCALE = 1.65f;

    private final SoundController sound;
    private float viewLeft = 0f;
    private float safeLeft = 0f;

    private TweenTimeline timeline;
    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private float runTime;
    private final boolean introOnly;

    private Sprite farmSprite;
    private Sprite rainbowSprite;
    private Sprite japanSprite;
    private Sprite cplatformSprite1, cplatformSprite2;
    private Sprite healthy, unhealthy;

    private Sprite lorenzoSprite;
    private Animation<TextureRegion> lorenzoFlyAnim;
    private boolean flying;
    private boolean storyPart;

    private BitmapFont fontBox;
    private String currentTxt;

    public static final String TX1 = "Sad, so utmost sad life\nat swinery in Lety.\n\nSad place with tragic history,\nwhere hundreds of piggies lead\ntheir miserable lives.";
    public static final String TX2 = "No future for young generation.\n\nEven rainbow has no color there.";
    public static final String TX3 = "But one of pigs, Lorenzo,\nhas chance for a better life.\n\nDue to rare precursor\nmutation c.2284del4,\nit has developed a nice\npair of wings.";
    public static final String TX4 = "Driven by its swinish instincts,\nour hero waits for\nopportunity to escape.";
    public static final String TX5 = "One morning, when skies are clear,\nhe spreads his little wings\nand his demanding journey begins.";
    public static final String TX6 = "9000 km ahead. Quite a lot\nfor a little grunty aeronaut.\nDestination is ...";
    public static final String TX7 = "JAPAN!\n\nEastern realm,\nwhere they treat pigs\nwith massive respect.";
    public static final String TX8 = "Make use of cloud platforms.\nJump from one to another.";
    public static final String TX9 = "Tap screen once to jump,\ntap it one more time when jumped\nin order to fly.";
    public static final String TX10 = "But flying consumes fat,\nwhich is pretty precious stuff\nup there in the skies.\n\nRemember.\n\nOut of fat => awful death!";
    public static final String TX11 = "So try to keep fat level\nas high as possible by\neating properly.\n\nAim for high caloric stuff\nthat will keep pig in good shape.\n\nAvoid veggies that\nimpair endurance greatly.";
    public static final String TX12 = "Bon voyage!\nHopefully you can make\nit straight to Japan!";

    public IntroScreen(LorenzoGame game, boolean introOnly) {
        this.game = game;
        this.assets = game.getAssets();
        this.prefs = game.getPrefs();
        this.introOnly = introOnly;

        sound = new SoundController(assets, prefs.isSoundEnabled());
        sound.startLittleFaith();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setInputProcessor(new InputHandler(this, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        setupSprites();
        setupTimeline();

        storyPart = true;
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
    }

    private void setupSprites() {
        farmSprite = new Sprite(assets.farm);
        farmSprite.setColor(1, 1, 1, 0);

        rainbowSprite = new Sprite(assets.rainbow);
        rainbowSprite.setColor(1, 1, 1, 0);

        japanSprite = new Sprite(assets.japan);
        japanSprite.setColor(1, 1, 1, 0);

        lorenzoSprite = new Sprite(assets.lorenzo);
        lorenzoSprite.setColor(1, 1, 1, 0);

        cplatformSprite1 = new Sprite(assets.cplatform);
        cplatformSprite1.setColor(1, 1, 1, 0);

        cplatformSprite2 = new Sprite(assets.cplatform);
        cplatformSprite2.setColor(1, 1, 1, 0);

        unhealthy = new Sprite(assets.burger);
        unhealthy.setColor(1, 1, 1, 0);

        healthy = new Sprite(assets.broccoli);
        healthy.setColor(1, 1, 1, 0);

        float farmScale = GAME_WIDTH / farmSprite.getWidth();
        farmSprite.setBounds(0, GAME_HEIGHT - (farmSprite.getHeight() * farmScale), farmSprite.getWidth() * farmScale, farmSprite.getHeight() * farmScale);

        float rainbowScale = GAME_WIDTH / rainbowSprite.getWidth();
        rainbowSprite.setBounds(0, 0, rainbowSprite.getWidth() * rainbowScale, rainbowSprite.getHeight() * rainbowScale);

        float japanScale = GAME_WIDTH / japanSprite.getWidth();
        japanSprite.setBounds(0, GAME_HEIGHT - (japanSprite.getHeight() * japanScale), japanSprite.getWidth() * japanScale, japanSprite.getHeight() * japanScale);

        lorenzoSprite.setBounds(15, GAME_HEIGHT - 180, 95, 125);
        lorenzoFlyAnim = assets.lorenzoFlyAnim;

        cplatformSprite1.setBounds(100, GAME_HEIGHT * 0.66f, 175, 31);
        cplatformSprite2.setBounds(575, GAME_HEIGHT * 0.66f, 175, 31);

        unhealthy.setBounds(150, GAME_HEIGHT * 0.66f - 75, 75, 75);
        healthy.setBounds(625, GAME_HEIGHT * 0.66f - 75, 75, 75);

        fontBox = assets.fontUpheavalRed;
        fontBox.setColor(1, 1, 1, 0);
        fontBox.getData().setScale(TEXT_SCALE);
        currentTxt = TX1;
        layoutBackdropSprites();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, false);
        float worldW = viewport.getWorldWidth();
        float scale = worldW > 0f ? viewport.getScreenWidth() / worldW : 0f;
        safeLeft = scale > 0f ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        viewLeft = (GAME_WIDTH - worldW) * 0.5f;
        cam.position.set(GAME_WIDTH * 0.5f, GAME_HEIGHT * 0.5f, 0f);
        cam.update();
        layoutBackdropSprites();
    }

    private void layoutBackdropSprites() {
        if (farmSprite == null || rainbowSprite == null || japanSprite == null) {
            return;
        }
        float worldW = viewport.getWorldWidth();
        float farmScale = Math.max(worldW / farmSprite.getRegionWidth(), 0f);
        float farmW = farmSprite.getRegionWidth() * farmScale;
        float farmH = farmSprite.getRegionHeight() * farmScale;
        farmSprite.setBounds(viewLeft, GAME_HEIGHT - farmH, farmW, farmH);

        float rainbowScale = Math.max(worldW / rainbowSprite.getRegionWidth(), GAME_HEIGHT / rainbowSprite.getRegionHeight());
        float rw = rainbowSprite.getRegionWidth() * rainbowScale;
        float rh = rainbowSprite.getRegionHeight() * rainbowScale;
        rainbowSprite.setBounds(viewLeft + (worldW - rw) * 0.5f, (GAME_HEIGHT - rh) * 0.5f, rw, rh);

        float japanScale = Math.max(worldW / japanSprite.getRegionWidth(), GAME_HEIGHT / japanSprite.getRegionHeight());
        float jw = japanSprite.getRegionWidth() * japanScale;
        float jh = japanSprite.getRegionHeight() * japanScale;
        japanSprite.setBounds(viewLeft + (worldW - jw) * 0.5f, GAME_HEIGHT - jh, jw, jh);
    }

    private void restoreFonts() {
        if (fontBox != null) {
            fontBox.getData().setScale(1f);
            fontBox.setColor(1f, 1f, 1f, 1f);
        }
    }

    private void setupTimeline() {
        timeline = new TweenTimeline()
                .parallel(
                        TweenTimeline.fadeSprite(farmSprite, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(rainbowSprite, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(lorenzoSprite, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeFont(fontBox, 1f, 2f, Interpolation.sineIn)
                )
                .delay(10f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        currentTxt = TX2;
                    }
                })
                .delay(5f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        currentTxt = TX3;
                    }
                })
                .delay(10f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        currentTxt = TX4;
                    }
                })
                .delay(8f)
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX5;
                                flying = true;
                            }
                        }),
                        TweenTimeline.moveSpriteX(lorenzoSprite, 300f, 3f, Interpolation.linear),
                        TweenTimeline.moveSpriteY(lorenzoSprite, GAME_HEIGHT - 500f, 3f, Interpolation.linear)
                )
                .delay(5f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        currentTxt = TX6;
                        flying = true;
                    }
                })
                .delay(5f)
                .parallel(
                        TweenTimeline.fadeSprite(farmSprite, 0f, 0.5f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(rainbowSprite, 0f, 0.5f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(lorenzoSprite, 0f, 0.1f, Interpolation.sineIn),
                        TweenTimeline.fadeFont(fontBox, 1f, 1f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(japanSprite, 1f, 2f, Interpolation.sine),
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX7;
                                flying = false;
                            }
                        })
                )
                .delay(5f)
                .add(TweenTimeline.fadeSprite(japanSprite, 0f, 2f, Interpolation.sine))
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX8;
                                storyPart = false;
                                flying = false;
                                lorenzoSprite.setBounds(150, (GAME_HEIGHT * 0.66f) - 120, 95, 125);
                            }
                        }),
                        TweenTimeline.fadeSprite(cplatformSprite1, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(cplatformSprite2, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(lorenzoSprite, 1f, 2f, Interpolation.sineIn)
                )
                .delay(5f)
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX9;
                                storyPart = false;
                                flying = false;
                            }
                        }),
                        TweenTimeline.moveSpriteX(lorenzoSprite, 400f, 3f, Interpolation.linear),
                        TweenTimeline.moveSpriteY(lorenzoSprite, (GAME_HEIGHT * 0.66f) - 120 - 100, 3f, Interpolation.linear)
                )
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                storyPart = false;
                                flying = true;
                            }
                        }),
                        TweenTimeline.moveSpriteX(lorenzoSprite, 1000f, 3f, Interpolation.linear),
                        TweenTimeline.moveSpriteY(lorenzoSprite, (GAME_HEIGHT * 0.66f) - 120 - 200 - 125, 3f, Interpolation.linear)
                )
                .call(new Runnable() {
                    @Override
                    public void run() {
                        currentTxt = TX10;
                        storyPart = false;
                        flying = false;
                    }
                })
                .delay(10f)
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX11;
                                storyPart = false;
                                flying = false;
                            }
                        }),
                        TweenTimeline.fadeSprite(healthy, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(unhealthy, 1f, 2f, Interpolation.sineIn)
                )
                .delay(12f)
                .parallel(
                        TweenTimeline.callStep(new Runnable() {
                            @Override
                            public void run() {
                                currentTxt = TX12;
                                storyPart = false;
                                flying = false;
                            }
                        }),
                        TweenTimeline.fadeSprite(healthy, 0f, 0.5f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(unhealthy, 0f, 0.5f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(cplatformSprite1, 0f, 1f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(cplatformSprite2, 0f, 1f, Interpolation.sineIn)
                )
                .delay(3f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        prefs.setIntroPlayed(true);
                        finishIntro();
                    }
                });
    }

    private void finishIntro() {
        sound.stopLittleFaith();
        fontBox.getData().setScale(1f);
        if (!introOnly) {
            game.setScreen(new GameScreen(game));
        } else {
            game.setScreen(new MenuScreen(game));
        }
    }

    @Override
    public void render(float delta) {
        runTime += delta;
        this.render(delta, runTime);
    }

    public void render(float delta, float runTime) {
        timeline.update(delta);
        Gdx.gl.glClearColor(1, 1, 1, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        // BG
        float worldW = viewport.getWorldWidth();
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(Color.LIGHT_GRAY);
        shapeRenderer.rect(viewLeft, 0, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        // sprity
        batcher.begin();
        if (storyPart) {
            japanSprite.draw(batcher);
            rainbowSprite.draw(batcher);
            farmSprite.draw(batcher);
        } else {
            cplatformSprite1.draw(batcher);
            cplatformSprite2.draw(batcher);
            healthy.draw(batcher);
            unhealthy.draw(batcher);
        }

        if (flying) {
            batcher.draw(lorenzoFlyAnim.getKeyFrame(runTime), lorenzoSprite.getX(), lorenzoSprite.getY(), 95, 125, 95, 125, 1, 1, 1);
        } else {
            lorenzoSprite.draw(batcher);
        }

        fontBox.getData().setScale(TEXT_SCALE);
        float textX = Math.max(20f, viewLeft + safeLeft + 56f);
        fontBox.draw(batcher, currentTxt, textX, 40f);

        fontBox.getData().setScale(1.05f);
        fontBox.setColor(0.25f, 0.25f, 0.30f, 0.85f);
        fontBox.draw(batcher, "TAP TWICE TO SKIP", viewLeft + worldW - 290f, GAME_HEIGHT - 44f);
        fontBox.setColor(1f, 1f, 1f, 1f);
        fontBox.getData().setScale(TEXT_SCALE);
        batcher.end();
    }

    public void skipIntro() {
        prefs.setIntroPlayed(true);
        finishIntro();
    }

    public void returnToMenu() {
        sound.stopLittleFaith();
        fontBox.getData().setScale(1f);
        game.setScreen(new MenuScreen(game));
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        restoreFonts();
    }

    @Override
    public void pause() {
        sound.pauseAllMusic();
    }

    @Override
    public void resume() {
        sound.resumeAllMusic();
    }

    @Override
    public void dispose() {
        restoreFonts();
        if (batcher != null) {
            batcher.dispose();
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

}
