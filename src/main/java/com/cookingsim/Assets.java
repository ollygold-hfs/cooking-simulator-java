package com.cookingsim;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import com.cookingsim.gfx.Costume;

import java.util.ArrayList;
import java.util.List;

/**
 * Loads every texture, costume and sound used by the game.
 *
 * Costume metrics (natural size and rotation center) are copied from the
 * original Scratch project.json, so sprites keep their exact layout.
 */
public class Assets implements Disposable {
    public Texture hayField;
    public Texture galaxy;
    public Texture kitchenGrid;
    public Texture boardwalk;

    public Texture ovenTexture;
    public Texture toastTexture;
    public Texture moneyTexture;
    public Texture benATexture;
    public Texture benBTexture;
    public Texture benCTexture;
    public Texture benDTexture;
    public Texture breadTexture;
    public Texture breadCarriedTexture;
    public Texture startButtonTexture;
    public Texture portalTexture;
    public Texture hintOvenTexture;
    public Texture hintTouchTexture;

    public Texture dmStanceTexture;
    public Texture dmTopStandTexture;
    public Texture dmTopRLegTexture;
    public Texture dmTopLLegTexture;
    public Texture dmFreezeTexture;
    public Texture dmPopFrontTexture;
    public Texture dmPopDownTexture;
    public Texture dmPopLeftTexture;
    public Texture dmPopRightTexture;
    public Texture dmPopLArmTexture;
    public Texture dmPopStandTexture;
    public Texture dmPopRArmTexture;

    public Costume benA;
    public Costume benB;
    public Costume benC;
    public Costume benD;
    public Costume bread;
    public Costume breadCarried;
    public Costume oven;
    public Costume toast;
    public Costume money;
    public Costume startButton;
    public Costume portal;
    public Costume hintOven;
    public Costume hintTouch;

    public Costume dmStance;
    public Costume dmTopStand;
    public Costume dmTopRLeg;
    public Costume dmTopLLeg;
    public Costume dmFreeze;
    public Costume dmPopFront;
    public Costume dmPopDown;
    public Costume dmPopLeft;
    public Costume dmPopRight;
    public Costume dmPopLArm;
    public Costume dmPopStand;
    public Costume dmPopRArm;

    public Sound ovenDing;
    public Sound pop;
    /** Loaded as a Sound so the ending dialogue can lower its pitch. */
    public Sound dreamHead;
    public Music beachWalk;

    private final List<Texture> textures = new ArrayList<>();
    private boolean muted;

    public Assets() {
        hayField = texture("images/backdrops/hay_field.png");
        galaxy = texture("images/backdrops/galaxy.png");
        kitchenGrid = texture("images/backdrops/kitchen_grid.png");
        boardwalk = texture("images/backdrops/boardwalk.png");

        ovenTexture = texture("images/oven.png");
        toastTexture = texture("images/toast.png");
        moneyTexture = texture("images/money.png");
        benATexture = texture("images/ben_a.png");
        benBTexture = texture("images/ben_b.png");
        benCTexture = texture("images/ben_c.png");
        benDTexture = texture("images/ben_d.png");
        breadTexture = texture("images/bread.png");
        breadCarriedTexture = texture("images/bread_carried.png");
        startButtonTexture = texture("images/start_button.png");
        portalTexture = texture("images/portal.png");
        hintOvenTexture = texture("images/hint_oven.png");
        hintTouchTexture = texture("images/hint_touch.png");

        dmStanceTexture = texture("images/dmoney/stance.png");
        dmTopStandTexture = texture("images/dmoney/top_stand.png");
        dmTopRLegTexture = texture("images/dmoney/top_r_leg.png");
        dmTopLLegTexture = texture("images/dmoney/top_l_leg.png");
        dmFreezeTexture = texture("images/dmoney/freeze.png");
        dmPopFrontTexture = texture("images/dmoney/pop_front.png");
        dmPopDownTexture = texture("images/dmoney/pop_down.png");
        dmPopLeftTexture = texture("images/dmoney/pop_left.png");
        dmPopRightTexture = texture("images/dmoney/pop_right.png");
        dmPopLArmTexture = texture("images/dmoney/pop_l_arm.png");
        dmPopStandTexture = texture("images/dmoney/pop_stand.png");
        dmPopRArmTexture = texture("images/dmoney/pop_r_arm.png");

        // Scratch size 100% for Ben, breads, button, portal and hints.
        benA = new Costume(benATexture, 108.252716f, 137.554092f, 54f, 69f, 1f);
        benB = new Costume(benBTexture, 108.569260f, 138.569916f, 54f, 69f, 1f);
        benC = new Costume(benCTexture, 145.498581f, 141.600327f, 73f, 71f, 1f);
        benD = new Costume(benDTexture, 88.309425f, 141.600327f, 44f, 71f, 1f);
        bread = new Costume(breadTexture, 69.946160f, 21.000980f, 35.030690f, 10.000975f, 1f);
        breadCarried = new Costume(breadCarriedTexture, 70.946167f, 22.000977f, 37f, 12f, 1f);
        startButton = new Costume(startButtonTexture, 204.040619f, 85.401092f, 102.297288f, 42.977531f, 1f);
        portal = new Costume(portalTexture, 101.841217f, 73.578278f, 50.920609f, 36.789139f, 1f);
        hintOven = new Costume(hintOvenTexture, 243.094727f, 27.781250f, 121.299896f, 15.856250f, 1f);
        hintTouch = new Costume(hintTouchTexture, 155.959961f, 27.781250f, 77.729919f, 15.856250f, 1f);

        oven = new Costume(ovenTexture, 370f, 350f, 185f, 175f, 0.30f);
        toast = new Costume(toastTexture, 140f, 42f, 70f, 21f, 0.50f);
        money = new Costume(moneyTexture, 300f, 264f, 150f, 132f, 0.30f);

        dmStance = new Costume(dmStanceTexture, 97f, 263.5f, 53f, 119f, 0.5f);
        dmTopStand = new Costume(dmTopStandTexture, 85f, 266f, 41f, 122f, 0.5f);
        dmTopRLeg = new Costume(dmTopRLegTexture, 242f, 265f, 109f, 116f, 0.5f);
        dmTopLLeg = new Costume(dmTopLLegTexture, 216f, 265f, 115f, 120f, 0.5f);
        dmFreeze = new Costume(dmFreezeTexture, 173f, 266f, 110f, 117f, 0.5f);
        dmPopFront = new Costume(dmPopFrontTexture, 80f, 266f, 46f, 117f, 0.5f);
        dmPopDown = new Costume(dmPopDownTexture, 64f, 171f, 32f, 37f, 0.5f);
        dmPopLeft = new Costume(dmPopLeftTexture, 133f, 265f, 102f, 125f, 0.5f);
        dmPopRight = new Costume(dmPopRightTexture, 138f, 268f, 39f, 119f, 0.5f);
        dmPopLArm = new Costume(dmPopLArmTexture, 78f, 266f, 45f, 119f, 0.5f);
        dmPopStand = new Costume(dmPopStandTexture, 93f, 266f, 50f, 122f, 0.5f);
        dmPopRArm = new Costume(dmPopRArmTexture, 89f, 265f, 40f, 120f, 0.5f);

        ovenDing = Gdx.audio.newSound(Gdx.files.internal("audio/oven_ding.wav"));
        pop = Gdx.audio.newSound(Gdx.files.internal("audio/pop.wav"));
        dreamHead = Gdx.audio.newSound(Gdx.files.internal("audio/dream_head.wav"));
        beachWalk = Gdx.audio.newMusic(Gdx.files.internal("audio/beach_walk.wav"));
        beachWalk.setLooping(false);
    }

    private Texture texture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        textures.add(texture);
        return texture;
    }

    public void stopAllSounds() {
        dreamHead.stop();
        beachWalk.stop();
        ovenDing.stop();
        pop.stop();
    }

    /** Plays a sound at the given volume unless the game is muted. */
    public void play(Sound sound, float volume) {
        play(sound, volume, 1f, 0f);
    }

    /** Plays a sound with libGDX's volume / pitch / pan controls. */
    public void play(Sound sound, float volume, float pitch, float pan) {
        if (muted || sound == null) {
            return;
        }
        sound.play(volume, pitch, pan);
    }

    public boolean isMuted() {
        return muted;
    }

    public void toggleMute() {
        muted = !muted;
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) {
            texture.dispose();
        }
        ovenDing.dispose();
        pop.dispose();
        dreamHead.dispose();
        beachWalk.dispose();
    }
}
