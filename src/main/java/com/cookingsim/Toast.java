package com.cookingsim;

/** A toasted bread clone. Sticks to the player on touch, then is delivered to D-Money. */
public class Toast extends Entity {
    public boolean alive = true;
    /** True once Ben has picked it up; ants can no longer reach it. */
    public boolean attached;

    public Toast(Assets assets, float x, float y) {
        costume = assets.toast;
        this.x = x;
        this.y = y;
    }

    @Override
    public void update(World world, float dt) {
        if (!visible || world.scene != World.Scene.KITCHEN) {
            return;
        }

        if (world.player.overlaps(this)) {
            attached = true;
            x = world.player.x + 50f;
            y = world.player.y;
        }

        if (overlaps(world.dmoney)) {
            alive = false;
            visible = false;
            world.deliverToast();
        }
    }
}
