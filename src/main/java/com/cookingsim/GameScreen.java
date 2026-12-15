package com.cookingsim;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.io.File;

public class GameScreen extends ScreenAdapter {
    private static final float TICK = 1f / 30f;

    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private OrthographicCamera camera;
    private Viewport viewport;
    private BitmapFont font;
    private Assets assets;
    private World world;
    private BubbleRenderer bubbleRenderer;

    private final Vector3 pointer = new Vector3();
    private float accumulator;
    private float shakeClock;
    private boolean paused;

    private final long startedAt = System.currentTimeMillis();
    private final String shotsDir = System.getProperty("cookingsim.shots");
    private final float shotInterval = Float.parseFloat(
            System.getProperty("cookingsim.shotIntervalSec", "4"));
    private final long exitAfterMs = Long.getLong("cookingsim.exitAfterMs", 0L);
    private float shotTimer;
    private int shotCount;

    @Override
    public void show() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(480f, 360f, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        camera.position.set(0f, 0f, 0f);
        camera.update();

        batch = new SpriteBatch();
        shapes = new ShapeRenderer();

        font = new BitmapFont();
        font.setColor(Color.BLACK);
        font.getRegion().getTexture().setFilter(
                Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        assets = new Assets();
        world = new World(assets);
        bubbleRenderer = new BubbleRenderer(font);

        String sceneName = System.getProperty("cookingsim.scene");
        if (sceneName != null && !sceneName.isEmpty()) {
            world.debugScene(sceneName);
        }
        if (Boolean.getBoolean("cookingsim.autoplay")) {
            world.startAutoplay();
        }
        if (Boolean.getBoolean("cookingsim.autostart")) {
            world.click(0f, -30f);
        }
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 1f);

        handleKeys();

        if (!world.autoplay && !paused) {
            world.inputLeft = Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT);
            world.inputRight = Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT);
            world.inputUp = Gdx.input.isKeyPressed(Keys.W) || Gdx.input.isKeyPressed(Keys.UP);
            world.inputDown = Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN);
        }

        if (Gdx.input.justTouched() && !paused) {
            pointer.set(Gdx.input.getX(), Gdx.input.getY(), 0f);
            viewport.unproject(pointer);
            world.click(pointer.x, pointer.y);
        }

        float frameDelta = Math.min(delta, 0.2f);
        if (!paused) {
            accumulator += frameDelta;
            while (accumulator >= TICK) {
                world.update(TICK);
                accumulator -= TICK;
            }
        }

        // Screen shake is applied to the camera every frame, so it can never
        // drift: the base position is always re-derived from the timer.
        shakeClock += frameDelta;
        float shakeX = 0f;
        float shakeY = 0f;
        if (world.shakeTime > 0f) {
            float fade = Math.min(1f, world.shakeTime / 0.3f);
            float amount = world.shakeStrength * fade * 0.45f;
            shakeX = (float) Math.sin(shakeClock * 93f) * amount;
            shakeY = (float) Math.cos(shakeClock * 71f) * amount;
        }
        camera.position.set(shakeX, shakeY, 0f);
        camera.update();
        viewport.apply();

        batch.setProjectionMatrix(camera.combined);
        shapes.setProjectionMatrix(camera.combined);

        batch.begin();
        world.renderBackdrop(batch);
        batch.end();

        // Floor layer: oven glow, ants, crumbs and heat shimmer all sit
        // underneath the sprites so the diorama keeps its depth.
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        world.drawOvenGlow(shapes);
        world.drawAnts(shapes);
        world.drawParticles(shapes);
        world.drawOvenHeat(shapes);
        shapes.end();

        batch.begin();
        world.renderEntities(batch);
        batch.end();

        // Say bubbles sit above every sprite.
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        bubbleRenderer.drawShape(shapes, world.dmoney.bubble);
        shapes.end();

        batch.begin();
        bubbleRenderer.drawText(batch, world.dmoney.bubble);
        batch.end();

        if (paused) {
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0f, 0f, 0f, 0.35f);
            shapes.rect(-240f, -180f, 480f, 360f);
            shapes.end();
        }

        handleScreenshots(frameDelta);
    }

    private void handleKeys() {
        if (Gdx.input.isKeyJustPressed(Keys.R)) {
            world.reset();
            paused = false;
        }
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            Gdx.app.exit();
        }
        if (Gdx.input.isKeyJustPressed(Keys.M)) {
            assets.toggleMute();
            world.applyMusicVolume();
        }
        if (Gdx.input.isKeyJustPressed(Keys.P)) {
            paused = !paused;
        }
        if (Gdx.input.isKeyJustPressed(Keys.F11)) {
            toggleFullscreen();
        }
        if (Gdx.input.isKeyJustPressed(Keys.E)) {
            world.dropDecoy();
        }
        if (world.scene == World.Scene.BOARDWALK
                && (Gdx.input.isKeyJustPressed(Keys.ENTER)
                    || Gdx.input.isKeyJustPressed(Keys.SPACE))) {
            world.startEndless();
        }
    }

    private void toggleFullscreen() {
        if (Gdx.graphics.isFullscreen()) {
            Gdx.graphics.setWindowedMode(960, 720);
        } else {
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }
    }

    private void handleScreenshots(float delta) {
        if (shotsDir != null) {
            shotTimer += delta;
            if (shotTimer >= shotInterval) {
                shotTimer = 0f;
                saveScreenshot();
            }
        }
        if (exitAfterMs > 0 && System.currentTimeMillis() - startedAt >= exitAfterMs) {
            if (shotsDir != null) {
                saveScreenshot();
            }
            Gdx.app.exit();
        }
    }

    private void saveScreenshot() {
        File directory = new File(shotsDir);
        if (!directory.exists() && !directory.mkdirs()) {
            return;
        }
        int width = Gdx.graphics.getBackBufferWidth();
        int height = Gdx.graphics.getBackBufferHeight();
        Pixmap pixmap = ScreenUtils.getFrameBufferPixmap(0, 0, width, height);
        flipVertically(pixmap);
        FileHandle file = new FileHandle(new File(directory, String.format("shot_%03d.png", shotCount++)));
        PixmapIO.writePNG(file, pixmap);
        pixmap.dispose();
    }

    /** OpenGL hands back bottom-up rows; PNG expects top-down. */
    private void flipVertically(Pixmap pixmap) {
        int width = pixmap.getWidth();
        int height = pixmap.getHeight();
        int bytesPerRow = width * 4;
        java.nio.ByteBuffer pixels = pixmap.getPixels();
        byte[] top = new byte[bytesPerRow];
        byte[] bottom = new byte[bytesPerRow];
        for (int row = 0; row < height / 2; row++) {
            pixels.position(row * bytesPerRow);
            pixels.get(top, 0, bytesPerRow);
            pixels.position((height - 1 - row) * bytesPerRow);
            pixels.get(bottom, 0, bytesPerRow);
            pixels.position(row * bytesPerRow);
            pixels.put(bottom, 0, bytesPerRow);
            pixels.position((height - 1 - row) * bytesPerRow);
            pixels.put(top, 0, bytesPerRow);
        }
        pixels.rewind();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
        camera.position.set(0f, 0f, 0f);
        camera.update();
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        assets.dispose();
    }
}
