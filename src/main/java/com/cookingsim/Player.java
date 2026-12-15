package com.cookingsim;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Ben. Port of the Scratch player: acceleration on WASD, 0.8x damping,
 * then position += velocity, once per 1/30s tick.
 *
 * Added for the expanded version: a small squash-and-stretch walk wobble and
 * dust puffs when he changes direction hard. Both are drawn only, so the
 * Scratch physics and hit boxes are untouched.
 */
public class Player extends Entity {
    private final Assets assets;
    public float velocityX;
    public float velocityY;
    /** Set when the order is complete: Ben stops where D-Money thanks him. */
    public boolean frozen;

    private float bobPhase;
    private float dustTimer;

    public Player(Assets assets) {
        this.assets = assets;
        reset();
    }

    public void reset() {
        x = 0f;
        y = 0f;
        velocityX = 0f;
        velocityY = 0f;
        frozen = false;
        bobPhase = 0f;
        dustTimer = 0f;
        costume = assets.benA;
        visible = false;
        tint.set(com.badlogic.gdx.graphics.Color.WHITE);
    }

    @Override
    public void update(World world, float dt) {
        if (frozen) {
            velocityX = 0f;
            velocityY = 0f;
            return;
        }

        float inputX = (world.inputRight ? 1f : 0f) - (world.inputLeft ? 1f : 0f);
        float inputY = (world.inputUp ? 1f : 0f) - (world.inputDown ? 1f : 0f);

        velocityX = (velocityX + inputX) * 0.8f;
        velocityY = (velocityY + inputY) * 0.8f;

        x += velocityX;
        y += velocityY;

        float speed = (float) Math.sqrt(velocityX * velocityX + velocityY * velocityY);
        bobPhase += dt * (4f + speed * 2.2f);

        dustTimer -= dt;
        if (dustTimer <= 0f && speed > 1.8f) {
            dustTimer = 0.18f;
            world.spawnDust(x, bottom() + 2f, -velocityX * 0.25f, 2f);
        }
    }

    @Override
    public void draw(SpriteBatch batch) {
        if (!visible || costume == null) {
            return;
        }

        float speed = (float) Math.sqrt(velocityX * velocityX + velocityY * velocityY);
        if (frozen || speed < 0.35f) {
            costume.draw(batch, x, y, tint);
            return;
        }

        float amount = Math.min(1f, speed / 3.2f);
        float squash = (float) Math.sin(bobPhase * 2f) * 0.055f * amount;
        float bob = Math.abs((float) Math.sin(bobPhase)) * 1.6f * amount;
        costume.drawScaled(batch, x, y + bob, 1f - squash, 1f + squash);
    }
}
