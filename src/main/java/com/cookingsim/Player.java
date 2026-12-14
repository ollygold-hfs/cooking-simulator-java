package com.cookingsim;

/**
 * Ben. Port of the Scratch player: acceleration on WASD, 0.8x damping,
 * then position += velocity, once per 1/30s tick.
 */
public class Player extends Entity {
    private final Assets assets;
    public float velocityX;
    public float velocityY;
    /** Set when the fifth bread is delivered: Ben stops where D-Money thanks him. */
    public boolean frozen;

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
        costume = assets.benA;
        visible = false;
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
    }
}
