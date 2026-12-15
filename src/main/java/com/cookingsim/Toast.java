package com.cookingsim;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * A toasted bread clone. Pops out of the oven, sticks to the player on touch,
 * then is delivered to one of the waiting customers.
 *
 * If nobody grabs it in time it burns and has to be binned, so leaving the
 * bake unattended is punished twice: by the ants and by the oven itself.
 */
public class Toast extends Entity {
    public boolean alive = true;
    /** True once Ben has picked it up; ants can no longer reach it. */
    public boolean attached;
    /** Burnt toasts cannot be delivered and must be picked up to be binned. */
    public boolean burnt;
    /** Seconds left before the toast burns. */
    public float freshTimer;

    private boolean flying;
    private float flightTime;
    private float flightDuration;
    private float fromX;
    private float fromY;
    private float toX;
    private float toY;
    private float smokeTimer;

    public Toast(Assets assets, float x, float y) {
        costume = assets.toast;
        this.x = x;
        this.y = y;
        this.toX = x;
        this.toY = y;
    }

    /** Starts the little arc out of the oven toward the landing spot. */
    public void launchFrom(float ovenX, float ovenY, float duration) {
        flying = true;
        flightTime = 0f;
        flightDuration = Math.max(0.05f, duration);
        fromX = ovenX;
        fromY = ovenY;
        toX = x;
        toY = y;
        x = ovenX;
        y = ovenY;
        visible = true;
    }

    public boolean isFlying() {
        return flying;
    }

    @Override
    public void update(World world, float dt) {
        if (flying) {
            flightTime += dt;
            float t = Math.min(1f, flightTime / flightDuration);
            x = fromX + (toX - fromX) * t;
            y = fromY + (toY - fromY) * t
                    + (float) Math.sin(Math.PI * t) * 34f;
            if (t >= 1f) {
                flying = false;
                x = toX;
                y = toY;
                world.onToastLanded(this);
            }
            return;
        }

        if (!visible || world.scene != World.Scene.KITCHEN) {
            return;
        }

        if (!burnt) {
            if (!attached) {
                freshTimer -= dt;

                // Wisps of smoke warn that the toast is about to burn.
                if (freshTimer < 3.5f) {
                    smokeTimer -= dt;
                    if (smokeTimer <= 0f) {
                        smokeTimer = 0.55f;
                        world.spawnToastSteam(x, y + 4f);
                    }
                }

                if (freshTimer <= 0f) {
                    burnt = true;
                    world.onToastBurnt(this);
                }
            }

            if (world.player.overlaps(this)) {
                attached = true;
                x = world.player.x + 50f;
                y = world.player.y;
            }

            if (!burnt && world.tryDeliver(this)) {
                return;
            }
        }

        if (burnt && world.player.overlaps(this)) {
            world.binBurntToast(this);
        }
    }

    @Override
    public void draw(SpriteBatch batch) {
        if (burnt) {
            tint.set(0.34f, 0.22f, 0.13f, 1f);
        } else if (attached) {
            tint.set(Color.WHITE);
        } else {
            // Darkens from golden to burnt orange as the timer runs out.
            float heat = Math.max(0f, Math.min(1f, freshTimer / 6f));
            tint.set(1f, 0.7f + 0.3f * heat, 0.45f + 0.55f * heat, 1f);
        }
        super.draw(batch);
    }
}
