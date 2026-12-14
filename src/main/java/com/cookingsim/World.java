package com.cookingsim;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.lwjgl3.audio.OpenALSound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * All game state and the ported Scratch logic.
 *
 * Scratch scripts run once per 30 Hz frame; the screen calls update() with a
 * fixed 1/30s step to preserve the original movement and timing.
 */
public class World {
    public enum Scene {
        HAY_FIELD, GALAXY, KITCHEN, BOARDWALK
    }

    public final Assets assets;
    public Scene scene = Scene.HAY_FIELD;

    public final Player player;
    public final Oven oven;
    public final SpriteEntity breadLoaf;
    public final CarriedBread carriedBread;
    public final DMoney dmoney;
    public final SpriteEntity startButton;
    public final SpriteEntity portal;
    public final SpriteEntity hintTouch;
    public final SpriteEntity hintOven;
    public final SpriteEntity moneyImage;
    public final List<Toast> toasts = new ArrayList<>();
    public final List<Ant> ants = new ArrayList<>();

    // Stage variables from the Scratch project.
    public boolean breadTouched;
    public boolean breadInOven;
    public boolean ovenArmed;
    public boolean ovenCooking;
    public float ovenTimer = 5f;
    public float ovenResetTimer;
    public int breadCount;
    public boolean moneyVisible;
    public float toBoardwalk;
    public boolean boardwalkScheduled;

    public boolean inputLeft;
    public boolean inputRight;
    public boolean inputUp;
    public boolean inputDown;
    public boolean autoplay;

    private static final float MUSIC_VOLUME = 0.75f;

    private final Random random = new Random();
    private final boolean verbose = Boolean.getBoolean("cookingsim.verbose");
    private long dreamHeadId = -1;
    private float musicPitch;
    private boolean pitchLimitLogged;
    private boolean hintTouchDone;
    private boolean hintOvenShown;
    private boolean hintOvenDone;

    private enum AiState {
        GET_BREAD, TO_OVEN, WAIT_BAKE, GET_TOAST, DELIVER, DONE
    }

    private AiState aiState = AiState.GET_BREAD;
    private Toast aiTarget;
    private int aiDelivered;
    private float aiStateTime;

    public World(Assets assets) {
        this.assets = assets;

        player = new Player(assets);
        oven = new Oven(assets);
        breadLoaf = new SpriteEntity(assets.bread, -179.000165f, -134.939963f);
        carriedBread = new CarriedBread(assets);
        dmoney = new DMoney(assets);
        startButton = new SpriteEntity(assets.startButton, 0f, -30f);
        portal = new SpriteEntity(assets.portal, 164.523944f, -115.613497f);
        hintTouch = new SpriteEntity(assets.hintTouch, -26.472372f, -153.801686f);
        hintOven = new SpriteEntity(assets.hintOven, 112.790174f, 128.870020f);
        moneyImage = new SpriteEntity(assets.money, 92f, -77f);

        reset();
    }

    /** Equivalent to pressing the green flag. */
    public void reset() {
        autoplay = false;
        stopInputs();

        player.reset();
        oven.reset();
        carriedBread.reset();
        dmoney.reset();
        toasts.clear();
        ants.clear();

        breadTouched = false;
        breadInOven = false;
        ovenArmed = false;
        ovenCooking = false;
        ovenTimer = 5f;
        ovenResetTimer = 0f;
        breadCount = 0;
        moneyVisible = false;
        boardwalkScheduled = false;
        toBoardwalk = 0f;
        hintTouchDone = false;
        hintOvenShown = false;
        hintOvenDone = false;

        startButton.visible = false;
        portal.visible = false;
        hintTouch.visible = false;
        hintOven.visible = false;
        moneyImage.visible = false;
        breadLoaf.visible = false;
        oven.visible = false;

        assets.stopAllSounds();
        dreamHeadId = -1;
        musicPitch = 0f;
        pitchLimitLogged = false;
        setScene(Scene.HAY_FIELD);
    }

    public void setScene(Scene newScene) {
        scene = newScene;
        if (verbose) {
            System.out.println("[game] scene -> " + newScene);
        }

        switch (newScene) {
            case HAY_FIELD:
                startButton.visible = true;
                player.visible = false;
                portal.visible = false;
                break;

            case GALAXY:
                startButton.visible = false;
                player.visible = true;
                portal.visible = true;
                startDreamHead();
                break;

            case KITCHEN:
                startButton.visible = false;
                portal.visible = false;
                player.visible = true;
                oven.visible = true;
                breadLoaf.visible = true;
                hintTouch.visible = !hintTouchDone;
                hintOven.visible = false;
                moneyImage.visible = false;
                dmoney.intro();
                // Like the Scratch original, the galaxy music keeps playing
                // over the kitchen until the Boardwalk ending screen.
                break;

            case BOARDWALK:
                stopAllAudio();
                breadCount = 0;
                oven.visible = false;
                breadLoaf.visible = false;
                moneyImage.visible = false;
                carriedBread.visible = false;
                hintTouch.visible = false;
                hintOven.visible = false;
                portal.visible = false;
                startButton.visible = false;
                for (Toast toast : toasts) {
                    toast.visible = false;
                }
                toasts.clear();
                ants.clear();

                player.visible = true;
                player.setCostume(assets.benC);
                player.frozen = true;
                player.velocityX = 0f;
                player.velocityY = 0f;
                player.x = -143f;
                player.y = -49f;

                startMusic(assets.beachWalk);
                break;
        }
    }

    public void click(float stageX, float stageY) {
        if (scene == Scene.HAY_FIELD && startButton.visible
                && startButton.containsPoint(stageX, stageY)) {
            setScene(Scene.GALAXY);
        }
    }

    public void update(float dt) {
        if (autoplay) {
            updateAutoplay(dt);
        }

        player.update(this, dt);
        carriedBread.update(this, dt);
        oven.update(this, dt);

        // Sprite4: walking into the green box takes Ben to the kitchen.
        if (scene == Scene.GALAXY && player.overlaps(portal)) {
            setScene(Scene.KITCHEN);
        }

        // Ben touching the loaf broadcasts "bread ready" and arms the oven.
        if (scene == Scene.KITCHEN && !breadTouched && player.overlaps(breadLoaf)) {
            breadTouched = true;
            ovenArmed = true;
            hintTouchDone = true;
        }

        if (scene == Scene.KITCHEN) {
            // Sprite6 ("Touch the bread") disappears for good after the first
            // pickup. Sprite3 ("Put the bread in the oven") is a one-shot hint:
            // it appears on the first pickup and hides when the loaf goes in.
            hintTouch.visible = !hintTouchDone;
            if (breadTouched) {
                hintOvenShown = true;
            }
            if (breadInOven) {
                hintOvenDone = true;
            }
            hintOven.visible = hintOvenShown && !hintOvenDone;
        }

        for (Iterator<Toast> iterator = toasts.iterator(); iterator.hasNext(); ) {
            Toast toast = iterator.next();
            toast.update(this, dt);
            if (!toast.alive) {
                iterator.remove();
            }
        }

        for (Iterator<Ant> iterator = ants.iterator(); iterator.hasNext(); ) {
            Ant ant = iterator.next();
            ant.update(this, dt);
            if (!ant.alive) {
                iterator.remove();
            }
        }

        // Ben's own script: at five breads he walks over to D-Money and stops
        // moving for the whole ending sequence.
        if (scene == Scene.KITCHEN && breadCount >= 5 && !player.frozen) {
            player.frozen = true;
            stopInputs();
            player.velocityX = 0f;
            player.velocityY = 0f;
            player.x = 29f;
            player.y = -92f;
        }

        dmoney.update(this, dt);

        // Stage script on the kitchen backdrop: once D-Money has his five
        // breads, the still-playing music has its pitch lowered by 2 every
        // frame (Scratch clamps at -360) and its volume set to 75, until the
        // Boardwalk ending resets the sound effects.
        if (scene == Scene.KITCHEN && breadCount >= 5) {
            applyFinalePitch();
        }

        // "put in oven" returns to 0 five seconds after the bread is dropped in.
        if (ovenResetTimer > 0f) {
            ovenResetTimer -= dt;
            if (ovenResetTimer <= 0f) {
                ovenResetTimer = 0f;
                breadInOven = false;
            }
        }

        // The stage waits five seconds after the "money" broadcast before
        // switching to the Boardwalk ending.
        if (boardwalkScheduled && scene == Scene.KITCHEN) {
            toBoardwalk -= dt;
            if (toBoardwalk <= 0f) {
                boardwalkScheduled = false;
                setScene(Scene.BOARDWALK);
            }
        }
    }

    public void finishBaking() {
        assets.ovenDing.play(0.65f);
        // One loaf of toast comes out per bake. Five bakes are needed to
        // satisfy D-Money's order.
        float toastX = 50f + random.nextFloat() * 49f;
        float toastY = 80f + random.nextFloat() * 34f;
        Toast toast = new Toast(assets, toastX, toastY);
        toasts.add(toast);

        // The smell attracts ants. If the toast is not picked up quickly,
        // they reach it and eat it, and the player has to bake again.
        spawnAnts(toast);
    }

    private void spawnAnts(Toast toast) {
        for (int i = 0; i < 3; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2.0);
            float distance = 110f + random.nextFloat() * 40f;
            float antX = toast.x + (float) Math.cos(angle) * distance;
            float antY = toast.y + (float) Math.sin(angle) * distance;
            antX = Math.max(-232f, Math.min(232f, antX));
            antY = Math.max(-172f, Math.min(172f, antY));

            float dx = antX - toast.x;
            float dy = antY - toast.y;
            if (dx * dx + dy * dy < 80f * 80f) {
                antX = Math.max(-232f, Math.min(232f, toast.x - 120f));
                antY = Math.max(-172f, Math.min(172f, toast.y - 20f));
            }

            float speed = 26f + random.nextFloat() * 8f;
            ants.add(new Ant(toast, antX, antY, speed, random.nextFloat() * 6f));
        }
        if (verbose) {
            System.out.println("[game] ants spawned");
        }
    }

    /** Called by an ant that reached an unattended toast. */
    public void antsEatToast(Toast toast) {
        if (!toast.alive) {
            return;
        }
        toast.alive = false;
        toast.visible = false;
        assets.pop.play(0.45f, 0.75f, 0f);
        if (verbose) {
            System.out.println("[game] ants ate the toast");
        }
    }

    public void deliverToast() {
        // D-Money's order is exactly five breads. The cap guarantees the
        // counter can never run past 5, even if two toasts arrive in one frame.
        if (breadCount < 5) {
            breadCount++;
            if (verbose) {
                System.out.println("[game] toast delivered, count=" + breadCount);
            }
        }
    }

    public void onMoney() {
        moneyImage.visible = true;
        moneyVisible = true;
        boardwalkScheduled = true;
        toBoardwalk = 5f;
    }

    public void renderBackdrop(SpriteBatch batch) {
        batch.draw(backdropTexture(), -240f, -180f, 480f, 360f);
    }

    /** Ants crawl over the floor but underneath every bread sprite. */
    public void drawAnts(ShapeRenderer shapes) {
        if (scene != Scene.KITCHEN) {
            return;
        }
        for (Ant ant : ants) {
            ant.draw(shapes);
        }
    }

    public void renderEntities(SpriteBatch batch) {
        // Scratch layer order.
        breadLoaf.draw(batch);      // 1
        oven.draw(batch);           // 2
        dmoney.draw(batch);         // 3
        portal.draw(batch);         // 5
        hintTouch.draw(batch);      // 7
        carriedBread.draw(batch);   // 8
        hintOven.draw(batch);       // 9
        for (Toast toast : toasts) {
            toast.draw(batch);      // 10
        }
        startButton.draw(batch);    // 11
        moneyImage.draw(batch);     // 12
        player.draw(batch);         // 13
    }

    private Texture backdropTexture() {
        switch (scene) {
            case GALAXY:
                return assets.galaxy;
            case KITCHEN:
                return assets.kitchenGrid;
            case BOARDWALK:
                return assets.boardwalk;
            case HAY_FIELD:
            default:
                return assets.hayField;
        }
    }

    private void startDreamHead() {
        stopMusic();
        musicPitch = 0f;
        pitchLimitLogged = false;
        dreamHeadId = assets.dreamHead.loop(MUSIC_VOLUME);
        applyMusicPitch();
    }

    private void startMusic(Music music) {
        stopMusic();
        music.setVolume(MUSIC_VOLUME);
        music.play();
    }

    private void stopMusic() {
        if (dreamHeadId != -1) {
            assets.dreamHead.stop(dreamHeadId);
            dreamHeadId = -1;
        }
        assets.beachWalk.stop();
        musicPitch = 0f;
    }

    /** Scratch pitch -2 per 30 Hz frame, clamped at -360 (3 octaves down). */
    private void applyFinalePitch() {
        if (dreamHeadId == -1) {
            return;
        }
        musicPitch = Math.max(-360f, musicPitch - 2f);
        applyMusicPitch();

        if (musicPitch <= -360f && !pitchLimitLogged) {
            pitchLimitLogged = true;
            if (verbose) {
                System.out.println("[game] music pitch reached minimum");
            }
        }
    }

    /** Scratch maps a pitch effect value to playback rate 2^(pitch / 120). */
    private void applyMusicPitch() {
        if (dreamHeadId == -1 || !(assets.dreamHead instanceof OpenALSound)) {
            return;
        }
        float rate = (float) Math.pow(2.0, musicPitch / 120.0);
        OpenALSound sound = (OpenALSound) assets.dreamHead;
        sound.setPitch(dreamHeadId, rate);
        sound.setVolume(dreamHeadId, MUSIC_VOLUME);
    }

    private void stopAllAudio() {
        stopMusic();
        assets.ovenDing.stop();
        assets.pop.stop();
    }

    private void stopInputs() {
        inputLeft = false;
        inputRight = false;
        inputUp = false;
        inputDown = false;
    }

    // ------------------------------------------------------------------
    // Developer helpers: static scenes and a self-playing demo.
    // ------------------------------------------------------------------

    public void debugScene(String name) {
        reset();
        if (name == null) {
            return;
        }
        switch (name) {
            case "galaxy":
                setScene(Scene.GALAXY);
                break;
            case "kitchen":
                setScene(Scene.KITCHEN);
                break;
            case "portal":
                setScene(Scene.GALAXY);
                player.x = 150f;
                player.y = -100f;
                break;
            case "celebrate":
                setScene(Scene.KITCHEN);
                breadCount = 5;
                break;
            case "finale":
                setScene(Scene.GALAXY);
                setScene(Scene.KITCHEN);
                breadCount = 5;
                break;
            case "carry":
                setScene(Scene.KITCHEN);
                breadTouched = true;
                hintTouchDone = true;
                break;
            case "toasts":
                setScene(Scene.KITCHEN);
                breadCount = 2;
                finishBaking();
                break;
            case "boardwalk":
                setScene(Scene.KITCHEN);
                dmoney.visible = false;
                dmoney.bubble.clear();
                setScene(Scene.BOARDWALK);
                break;
            case "money":
                setScene(Scene.KITCHEN);
                onMoney();
                break;
            case "hay":
            default:
                break;
        }
    }

    public void startAutoplay() {
        reset();
        setScene(Scene.KITCHEN);
        autoplay = true;
        aiState = AiState.GET_BREAD;
        aiTarget = null;
        aiDelivered = 0;
        aiStateTime = 0f;
    }

    private void setAiState(AiState state) {
        aiState = state;
        aiStateTime = 0f;
    }

    private void updateAutoplay(float dt) {
        aiStateTime += dt;

        if (dmoney.isCelebrating() || dmoney.isDone() || breadCount >= 5) {
            setAiState(AiState.DONE);
            stopInputs();
            return;
        }

        switch (aiState) {
            case GET_BREAD:
                if (breadTouched) {
                    setAiState(AiState.TO_OVEN);
                } else {
                    steerTo(-179f, -135f);
                }
                break;

            case TO_OVEN:
                if (!breadTouched && (ovenCooking || breadInOven)) {
                    setAiState(AiState.WAIT_BAKE);
                    stopInputs();
                } else if (aiStateTime > 8f) {
                    setAiState(AiState.GET_BREAD);
                } else {
                    steerTo(-118f, 95f);
                }
                break;

            case WAIT_BAKE:
                stopInputs();
                if (!ovenCooking && !toasts.isEmpty()) {
                    aiTarget = toasts.get(0);
                    setAiState(AiState.GET_TOAST);
                } else if (aiStateTime > 8f) {
                    setAiState(AiState.GET_BREAD);
                }
                break;

            case GET_TOAST:
                if (aiTarget == null || !aiTarget.alive) {
                    // Ants got to it first; bake another.
                    aiTarget = null;
                    setAiState(AiState.GET_BREAD);
                } else if (aiTarget.attached) {
                    aiTarget = null;
                    setAiState(AiState.DELIVER);
                } else if (aiStateTime > 10f) {
                    aiTarget = null;
                    setAiState(AiState.GET_BREAD);
                } else {
                    steerTo(aiTarget.x, aiTarget.y);
                }
                break;

            case DELIVER:
                if (breadCount > aiDelivered) {
                    aiDelivered = breadCount;
                    setAiState(AiState.GET_BREAD);
                } else if (aiStateTime > 8f) {
                    setAiState(AiState.GET_BREAD);
                } else {
                    steerTo(135f, -95f);
                }
                break;

            case DONE:
            default:
                stopInputs();
                break;
        }
    }

    private void steerTo(float targetX, float targetY) {
        float dx = targetX - player.x;
        float dy = targetY - player.y;
        float deadZone = 5f;

        inputRight = dx > deadZone;
        inputLeft = dx < -deadZone;
        inputUp = dy > deadZone;
        inputDown = dy < -deadZone;
    }
}
