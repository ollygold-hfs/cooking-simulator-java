package com.cookingsim;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.lwjgl3.audio.OpenALSound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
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
 *
 * Expanded version: two customers order at once, ants get worse with every
 * delivery, breadcrumb decoys redirect them, unattended toast burns, and the
 * ending leads into an endless mode with a saved best streak.
 */
public class World {
    public enum Scene {
        HAY_FIELD, GALAXY, KITCHEN, BOARDWALK
    }

    private static final String BEST_FILE = ".cookingsim/best.txt";
    private static final float DECOY_COOLDOWN = 5f;
    private static final float TOAST_BASE_FRESH = 15f;

    public final Assets assets;
    public Scene scene = Scene.HAY_FIELD;

    public final Player player;
    public final Oven oven;
    public final SpriteEntity breadLoaf;
    public final CarriedBread carriedBread;
    public final DMoney dmoney;
    public final SideCustomer side;
    public final SpriteEntity startButton;
    public final SpriteEntity portal;
    public final SpriteEntity hintTouch;
    public final SpriteEntity hintOven;
    public final SpriteEntity moneyImage;
    public final List<Toast> toasts = new ArrayList<>();
    public final List<Ant> ants = new ArrayList<>();
    public final List<Decoy> decoys = new ArrayList<>();
    public final List<Particle> particles = new ArrayList<>();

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

    // Expanded mechanics.
    /** How many toasts D-Money wants this round. */
    public int orderTarget;
    /** How many toasts the second customer wants this round. */
    public int sideOrderTarget;
    /** Total toasts delivered since the kitchen was entered (difficulty). */
    public int totalDeliveries;
    /** Consecutive deliveries without a ruined toast. */
    public int streak;
    public int bestStreak;
    public boolean endless;
    public int round = 1;
    public float clock;
    public float decoyCooldown;
    public float shakeTime;
    public float shakeStrength;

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
        side = new SideCustomer(assets);
        startButton = new SpriteEntity(assets.startButton, 0f, -30f);
        portal = new SpriteEntity(assets.portal, 164.523944f, -115.613497f);
        hintTouch = new SpriteEntity(assets.hintTouch, -26.472372f, -153.801686f);
        hintOven = new SpriteEntity(assets.hintOven, 112.790174f, 128.870020f);
        moneyImage = new SpriteEntity(assets.money, 92f, -77f);

        bestStreak = loadBest();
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
        side.reset();
        toasts.clear();
        ants.clear();
        decoys.clear();
        particles.clear();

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

        totalDeliveries = 0;
        streak = 0;
        endless = false;
        round = 1;
        clock = 0f;
        decoyCooldown = 0f;
        shakeTime = 0f;
        shakeStrength = 0f;

        orderTarget = 3 + random.nextInt(3);       // 3..5
        sideOrderTarget = 2 + random.nextInt(2);   // 2..3

        startButton.visible = false;
        portal.visible = false;
        hintTouch.visible = false;
        hintOven.visible = false;
        moneyImage.visible = false;
        breadLoaf.visible = false;
        oven.visible = false;
        side.visible = false;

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
                dmoney.intro(orderTarget);
                side.begin(sideOrderTarget);
                // Like the Scratch original, the galaxy music keeps playing
                // over the kitchen until the Boardwalk ending screen.
                break;

            case BOARDWALK:
                stopAllAudio();
                oven.visible = false;
                breadLoaf.visible = false;
                moneyImage.visible = false;
                carriedBread.visible = false;
                hintTouch.visible = false;
                hintOven.visible = false;
                portal.visible = false;
                startButton.visible = false;
                side.visible = false;
                dmoney.leaveStage();
                for (Toast toast : toasts) {
                    toast.visible = false;
                }
                toasts.clear();
                ants.clear();
                decoys.clear();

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
            return;
        }

        // Clicking an ant squashes it.
        if (scene == Scene.KITCHEN) {
            Ant closest = null;
            float best = 11f * 11f;
            for (Ant ant : ants) {
                if (!ant.alive) {
                    continue;
                }
                float dx = ant.x - stageX;
                float dy = ant.y - stageY;
                float distance = dx * dx + dy * dy;
                if (distance <= best) {
                    best = distance;
                    closest = ant;
                }
            }
            if (closest != null) {
                closest.squash(this);
            }
        }
    }

    public void update(float dt) {
        clock += dt;

        if (autoplay) {
            updateAutoplay(dt);
        }

        if (shakeTime > 0f) {
            shakeTime = Math.max(0f, shakeTime - dt);
        }
        if (decoyCooldown > 0f) {
            decoyCooldown = Math.max(0f, decoyCooldown - dt);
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

        for (Iterator<Decoy> iterator = decoys.iterator(); iterator.hasNext(); ) {
            Decoy decoy = iterator.next();
            decoy.update(dt);
            if (!decoy.alive) {
                iterator.remove();
            }
        }

        for (Iterator<Particle> iterator = particles.iterator(); iterator.hasNext(); ) {
            Particle particle = iterator.next();
            particle.update(dt);
            if (!particle.alive) {
                iterator.remove();
            }
        }

        side.update(this, dt);

        // The whole order is filled: in the story D-Money celebrates, in
        // endless mode the customers simply place bigger orders.
        if (scene == Scene.KITCHEN && storyComplete()) {
            if (endless) {
                completeRound();
            }
        }

        // Ben's own script: once the order is complete he walks over to
        // D-Money and stops moving for the whole ending sequence.
        if (scene == Scene.KITCHEN && !endless && storyComplete() && !player.frozen) {
            player.frozen = true;
            stopInputs();
            player.velocityX = 0f;
            player.velocityY = 0f;
            player.x = 29f;
            player.y = -92f;
            side.visible = false;   // the second customer steps aside for the finale
            if (verbose) {
                System.out.println("[game] story complete, deliveries=" + totalDeliveries
                        + " dmoney=" + breadCount + "/" + orderTarget
                        + " side=" + side.delivered + "/" + sideOrderTarget
                        + " bestStreak=" + bestStreak);
            }
        }

        dmoney.update(this, dt);

        // Stage script on the kitchen backdrop: once D-Money has his breads,
        // the still-playing music has its pitch lowered by 2 every frame
        // (Scratch clamps at -360) and its volume set to 75, until the
        // Boardwalk ending resets the sound effects.
        if (scene == Scene.KITCHEN && !endless && storyComplete()) {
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

    public boolean dmoneyNeedsMore() {
        return breadCount < orderTarget;
    }

    public boolean sideNeedsMore() {
        return side.delivered < sideOrderTarget;
    }

    /** Both customers have everything they asked for. */
    public boolean storyComplete() {
        return !dmoneyNeedsMore() && !sideNeedsMore();
    }

    public void finishBaking() {
        assets.play(assets.ovenDing, 0.65f);

        // One loaf of toast comes out per bake, launched out of the oven.
        float toastX = 50f + random.nextFloat() * 49f;
        float toastY = 80f + random.nextFloat() * 34f;
        Toast toast = new Toast(assets, toastX, toastY);
        toast.freshTimer = freshnessSeconds();
        toast.launchFrom(oven.x, oven.y - 26f, 0.55f);
        toasts.add(toast);

        // The smell attracts ants. If the toast is not picked up quickly,
        // they reach it and eat it, and the player has to bake again.
        spawnAnts(toast);
    }

    /** How long a fresh toast survives before it burns. Shortens as you progress. */
    public float freshnessSeconds() {
        return Math.max(9f, TOAST_BASE_FRESH - totalDeliveries * 0.3f);
    }

    private void spawnAnts(Toast toast) {
        int count = 3 + Math.min(5, totalDeliveries / 3);
        float baseSpeed = 26f + Math.min(16f, totalDeliveries * 1.1f);

        for (int i = 0; i < count; i++) {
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

            float speed = baseSpeed + random.nextFloat() * 8f;
            ants.add(new Ant(toast, antX, antY, speed, random.nextFloat() * 6f));
        }
        if (verbose) {
            System.out.println("[game] ants spawned, count=" + count);
        }
    }

    public void onToastLanded(Toast toast) {
        spawnCrumbs(toast.x, toast.y, 7);
    }

    /** Called by an ant that reached an unattended toast. */
    public void antsEatToast(Toast toast) {
        if (!toast.alive) {
            return;
        }
        toast.alive = false;
        toast.visible = false;
        assets.play(assets.pop, 0.45f, 0.75f, 0f);
        spawnCrumbs(toast.x, toast.y, 8);
        addShake(4f);
        registerWaste();
        if (verbose) {
            System.out.println("[game] ants ate the toast");
        }
    }

    public void antsEatDecoy(Decoy decoy) {
        if (!decoy.alive) {
            return;
        }
        decoy.alive = false;
        assets.play(assets.pop, 0.3f, 1.05f, 0f);
        spawnCrumbs(decoy.x, decoy.y, 5);
    }

    /** Unattended toast overcooked itself. */
    public void onToastBurnt(Toast toast) {
        spawnSmoke(toast.x, toast.y + 6f);
        addShake(3f);
        registerWaste();
        if (verbose) {
            System.out.println("[game] toast burnt");
        }
    }

    public void binBurntToast(Toast toast) {
        toast.alive = false;
        toast.visible = false;
        assets.play(assets.pop, 0.35f, 0.85f, 0f);
        spawnSmoke(toast.x, toast.y);
        if (verbose) {
            System.out.println("[game] burnt toast binned");
        }
    }

    /**
     * Attempts to hand a toast to whichever customer it is touching.
     * Returns true when the toast was consumed.
     */
    public boolean tryDeliver(Toast toast) {
        if (!toast.visible || toast.burnt) {
            return false;
        }

        if (dmoney.visible && dmoneyNeedsMore() && toast.overlaps(dmoney)) {
            breadCount++;
            consumeDeliveredToast(toast);
            updateOrderBubbles();
            return true;
        }

        if (side.visible && sideNeedsMore() && toast.overlaps(side)) {
            side.delivered++;
            consumeDeliveredToast(toast);
            updateOrderBubbles();
            return true;
        }

        return false;
    }

    private void consumeDeliveredToast(Toast toast) {
        toast.alive = false;
        toast.visible = false;
        totalDeliveries++;
        streak++;
        if (streak > bestStreak) {
            bestStreak = streak;
            saveBest();
        }
        assets.play(assets.pop, 0.35f, 1.25f, 0f);
        spawnCrumbs(toast.x, toast.y, 6);
        if (verbose) {
            System.out.println("[game] toast delivered, total=" + totalDeliveries
                    + " dmoney=" + breadCount + "/" + orderTarget
                    + " side=" + side.delivered + "/" + sideOrderTarget
                    + " streak=" + streak);
        }
    }

    private void updateOrderBubbles() {
        if (dmoneyNeedsMore()) {
            dmoney.bubble.show(dmoney,
                    "I want " + (orderTarget - breadCount) + " Toasted Bread", 0f);
        } else {
            dmoney.bubble.clear();
        }
    }

    private void registerWaste() {
        streak = 0;
    }

    /** Press E near the kitchen floor to drop a breadcrumb. */
    public void dropDecoy() {
        if (scene != Scene.KITCHEN || decoyCooldown > 0f) {
            return;
        }
        decoyCooldown = DECOY_COOLDOWN;
        Decoy decoy = new Decoy(player.x - 22f, player.y - 8f);
        decoys.add(decoy);
        spawnCrumbs(decoy.x, decoy.y, 4);
        if (verbose) {
            System.out.println("[game] decoy dropped");
        }
    }

    /** Nearest breadcrumb close enough to distract an ant, or null. */
    public Decoy lureFor(float x, float y) {
        Decoy nearest = null;
        float best = 170f * 170f;
        for (Decoy decoy : decoys) {
            if (!decoy.alive) {
                continue;
            }
            float dx = decoy.x - x;
            float dy = decoy.y - y;
            float distance = dx * dx + dy * dy;
            if (distance < best) {
                best = distance;
                nearest = decoy;
            }
        }
        return nearest;
    }

    public void onMoney() {
        moneyImage.visible = true;
        moneyVisible = true;
        boardwalkScheduled = true;
        toBoardwalk = 5f;
    }

    /** Rolls the next endless round and keeps the kitchen running. */
    private void completeRound() {
        round++;
        orderTarget = Math.min(8, 3 + random.nextInt(3) + round / 2);
        sideOrderTarget = Math.min(6, 2 + random.nextInt(2) + round / 3);
        breadCount = 0;
        side.delivered = 0;

        // A quick breather between rounds.
        assets.play(assets.ovenDing, 0.4f);
        addShake(2f);
        updateOrderBubbles();

        if (verbose) {
            System.out.println("[game] endless round " + round
                    + " dmoney=" + orderTarget + " side=" + sideOrderTarget
                    + " streak=" + streak + " best=" + bestStreak);
        }
    }

    /** Enters endless mode from the Boardwalk ending (Enter / click). */
    public void startEndless() {
        resetKitchenForEndless();
        endless = true;
        round = 1;
        orderTarget = 3 + random.nextInt(3);
        sideOrderTarget = 2 + random.nextInt(2);
        setScene(Scene.KITCHEN);

        if (verbose) {
            System.out.println("[game] endless mode started, best=" + bestStreak);
        }
    }

    private void resetKitchenForEndless() {
        breadTouched = false;
        breadInOven = false;
        ovenArmed = false;
        ovenCooking = false;
        ovenTimer = 5f;
        ovenResetTimer = 0f;
        breadCount = 0;
        totalDeliveries = 0;
        streak = 0;
        moneyVisible = false;
        boardwalkScheduled = false;
        toBoardwalk = 0f;
        hintTouchDone = true;   // no tutorial hints in endless mode
        hintOvenShown = true;
        hintOvenDone = true;

        toasts.clear();
        ants.clear();
        decoys.clear();
        particles.clear();

        player.reset();
        player.visible = true;
        oven.reset();
        carriedBread.reset();
        dmoney.reset();
        side.reset();

        stopAllAudio();
        musicPitch = 0f;
        pitchLimitLogged = false;
        if (dreamHeadId == -1) {
            dreamHeadId = assets.dreamHead.loop(MUSIC_VOLUME);
        }
        applyMusicPitch();
    }

    public void renderBackdrop(SpriteBatch batch) {
        batch.draw(backdropTexture(), -240f, -180f, 480f, 360f);
    }

    /** Warm oven glow, drawn behind the kitchen sprites. */
    public void drawOvenGlow(ShapeRenderer shapes) {
        if (scene != World.Scene.KITCHEN || !oven.visible) {
            return;
        }
        if (ovenCooking) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(clock * 7f);
            shapes.setColor(1f, 0.5f, 0.14f, 0.13f + 0.06f * pulse);
            shapes.circle(oven.x, oven.y - 10f, 52f + 4f * pulse, 28);
            shapes.setColor(1f, 0.62f, 0.2f, 0.1f);
            shapes.circle(oven.x, oven.y - 10f, 36f, 24);
        }
    }

    /** Rising heat shimmer above the oven, drawn in front of it. */
    public void drawOvenHeat(ShapeRenderer shapes) {
        if (scene != World.Scene.KITCHEN || !ovenCooking || !oven.visible) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            float t = ((clock * 0.9f + i * 0.27f) % 1f);
            float risingY = oven.top() - 4f + t * 34f;
            float sway = (float) Math.sin((clock + i * 1.7f) * 3.1f) * 7f;
            shapes.setColor(1f, 0.94f, 0.85f, 0.18f * (1f - t));
            shapes.circle(oven.x + sway, risingY, 2.1f, 8);
        }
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

    public void drawParticles(ShapeRenderer shapes) {
        if (scene == Scene.HAY_FIELD) {
            return;
        }
        for (Particle particle : particles) {
            particle.draw(shapes);
        }
    }

    public void renderEntities(SpriteBatch batch) {
        // Scratch layer order.
        breadLoaf.draw(batch);      // 1
        oven.draw(batch);           // 2
        dmoney.draw(batch);         // 3
        side.draw(batch);           // 4
        drawSideOrder(batch);
        portal.draw(batch);         // 5
        hintTouch.draw(batch);      // 7
        carriedBread.draw(batch);   // 8
        hintOven.draw(batch);       // 9

        for (Decoy decoy : decoys) {
            float width = assets.breadCarried.width() * 0.45f;
            float height = assets.breadCarried.height() * 0.45f;
            batch.setColor(0.96f, 0.86f, 0.62f, 0.95f);
            batch.draw(assets.breadCarriedTexture,
                    decoy.x - width / 2f, decoy.y - height / 2f, width, height);
            batch.setColor(Color.WHITE);
        }

        for (Toast toast : toasts) {
            toast.draw(batch);      // 10
        }
        startButton.draw(batch);    // 11
        moneyImage.draw(batch);     // 12
        player.draw(batch);         // 13
    }

    /**
     * Small toast icons above the second customer: the order reads at a glance
     * without adding another line of text to the screen.
     */
    private void drawSideOrder(SpriteBatch batch) {
        if (scene != Scene.KITCHEN || !side.visible) {
            return;
        }
        int remaining = side.remaining();
        if (remaining <= 0) {
            return;
        }

        float width = assets.toast.width() * 0.42f;
        float height = assets.toast.height() * 0.42f;
        float spacing = width + 2f;
        float startX = side.x - (remaining * spacing - 2f) / 2f;
        float y = side.top() + 12f;

        batch.setColor(1f, 0.98f, 0.9f, 0.96f);
        for (int i = 0; i < remaining; i++) {
            batch.draw(assets.toastTexture, startX + i * spacing, y, width, height);
        }
        batch.setColor(Color.WHITE);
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

    // ------------------------------------------------------------------
    // Particles and screen shake
    // ------------------------------------------------------------------

    public void spawnCrumbs(float x, float y, int count) {
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2.0);
            float speed = 20f + random.nextFloat() * 55f;
            particles.add(new Particle(x, y,
                    (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed + 30f,
                    0.7f + random.nextFloat() * 0.9f,
                    0.35f + random.nextFloat() * 0.3f,
                    230f,
                    0.62f, 0.4f, 0.16f, 0.95f));
        }
    }

    public void spawnDust(float x, float y, float driftX, float driftY) {
        particles.add(new Particle(
                x + (random.nextFloat() - 0.5f) * 8f, y,
                driftX + (random.nextFloat() - 0.5f) * 10f,
                driftY + random.nextFloat() * 8f,
                1.2f + random.nextFloat() * 0.8f,
                0.4f, 10f,
                0.82f, 0.76f, 0.66f, 0.32f));
    }

    public void spawnSmoke(float x, float y) {
        for (int i = 0; i < 5; i++) {
            particles.add(new Particle(
                    x + (random.nextFloat() - 0.5f) * 10f, y,
                    (random.nextFloat() - 0.5f) * 14f,
                    16f + random.nextFloat() * 18f,
                    2.2f + random.nextFloat() * 1.6f,
                    0.9f, -12f,
                    0.25f, 0.25f, 0.27f, 0.5f));
        }
    }

    /** Small pale wisp that warns an unattended toast is about to burn. */
    public void spawnToastSteam(float x, float y) {
        particles.add(new Particle(
                x + (random.nextFloat() - 0.5f) * 6f, y,
                (random.nextFloat() - 0.5f) * 8f,
                14f + random.nextFloat() * 10f,
                1.1f + random.nextFloat() * 0.6f,
                0.7f, -8f,
                0.96f, 0.94f, 0.9f, 0.35f));
    }

    public void spawnSquash(float x, float y) {
        for (int i = 0; i < 7; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2.0);
            float speed = 12f + random.nextFloat() * 30f;
            particles.add(new Particle(x, y,
                    (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed,
                    0.9f + random.nextFloat() * 0.7f,
                    0.3f, 120f,
                    0.24f, 0.13f, 0.07f, 0.9f));
        }
        addShake(1.5f);
    }

    public void addShake(float strength) {
        shakeStrength = Math.max(shakeStrength, strength);
        shakeTime = Math.max(shakeTime, 0.3f);
    }

    // ------------------------------------------------------------------
    // Best streak persistence
    // ------------------------------------------------------------------

    private int loadBest() {
        try {
            FileHandle file = Gdx.files.external(BEST_FILE);
            if (file.exists()) {
                return Integer.parseInt(file.readString().trim());
            }
        } catch (Exception ignored) {
            // A missing or corrupt score file must never stop the game.
        }
        return 0;
    }

    private void saveBest() {
        try {
            Gdx.files.external(BEST_FILE).writeString(Integer.toString(bestStreak), false);
        } catch (Exception ignored) {
            // Read-only home directories are fine; the score just won't persist.
        }
    }

    // ------------------------------------------------------------------
    // Audio
    // ------------------------------------------------------------------

    private void startDreamHead() {
        stopMusic();
        musicPitch = 0f;
        pitchLimitLogged = false;
        dreamHeadId = assets.dreamHead.loop(MUSIC_VOLUME);
        applyMusicPitch();
    }

    private void startMusic(Music music) {
        stopMusic();
        music.setVolume(assets.isMuted() ? 0f : MUSIC_VOLUME);
        music.play();
    }

    /** Re-applies the mute state to whatever music is currently playing. */
    public void applyMusicVolume() {
        assets.beachWalk.setVolume(assets.isMuted() ? 0f : MUSIC_VOLUME);
        applyMusicPitch();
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
    public void applyMusicPitch() {
        if (dreamHeadId == -1 || !(assets.dreamHead instanceof OpenALSound)) {
            return;
        }
        float rate = (float) Math.pow(2.0, musicPitch / 120.0);
        OpenALSound sound = (OpenALSound) assets.dreamHead;
        sound.setPitch(dreamHeadId, rate);
        sound.setVolume(dreamHeadId, assets.isMuted() ? 0f : MUSIC_VOLUME);
    }

    private void stopAllAudio() {
        stopMusic();
        assets.stopAllSounds();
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
                orderTarget = 5;
                sideOrderTarget = 0;
                side.visible = false;
                setScene(Scene.KITCHEN);
                breadCount = 5;
                break;
            case "finale":
                orderTarget = 5;
                sideOrderTarget = 0;
                side.visible = false;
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
                breadCount = 1;
                side.delivered = 1;
                finishBaking();
                dropDecoy();
                break;
            case "burnt":
                setScene(Scene.KITCHEN);
                finishBaking();
                ants.clear();
                toasts.get(0).freshTimer = 0.2f;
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
            case "endless":
                startEndless();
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

        if (dmoney.isCelebrating() || dmoney.isDone()
                || (!endless && storyComplete())) {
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
                } else if (aiStateTime > 10f) {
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
                } else if (aiStateTime > 10f) {
                    setAiState(AiState.GET_BREAD);
                }
                break;

            case GET_TOAST:
                if (aiTarget == null || !aiTarget.alive || aiTarget.burnt) {
                    // Ants or the oven got to it first; bake another.
                    aiTarget = null;
                    setAiState(AiState.GET_BREAD);
                } else if (aiTarget.attached) {
                    aiTarget = null;
                    setAiState(AiState.DELIVER);
                } else if (aiStateTime > 14f) {
                    aiTarget = null;
                    setAiState(AiState.GET_BREAD);
                } else {
                    steerTo(aiTarget.x, aiTarget.y);
                }
                break;

            case DELIVER:
                if (totalDeliveries > aiDelivered) {
                    aiDelivered = totalDeliveries;
                    setAiState(AiState.GET_BREAD);
                } else if (aiStateTime > 10f) {
                    setAiState(AiState.GET_BREAD);
                } else {
                    steerToNextCustomer();
                }
                break;

            case DONE:
            default:
                stopInputs();
                break;
        }
    }

    /** Steers to whichever waiting customer still needs a toast and is closer. */
    private void steerToNextCustomer() {
        float dmoneyDistance = distanceTo(dmoney.x, dmoney.y);
        float sideDistance = distanceTo(side.x, side.y);

        if (dmoneyNeedsMore() && (!sideNeedsMore() || dmoneyDistance <= sideDistance)) {
            steerTo(dmoney.x, dmoney.y);
        } else if (sideNeedsMore()) {
            steerTo(side.x, side.y);
        } else if (dmoneyNeedsMore()) {
            steerTo(dmoney.x, dmoney.y);
        } else {
            stopInputs();
        }
    }

    private float distanceTo(float targetX, float targetY) {
        float dx = targetX - player.x;
        float dy = targetY - player.y;
        return dx * dx + dy * dy;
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
