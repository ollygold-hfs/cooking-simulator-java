package com.cookingsim;

/** "Bread Duplicate": the loaf that follows the player and goes into the oven. */
public class CarriedBread extends Entity {
    public CarriedBread(Assets assets) {
        costume = assets.breadCarried;
        reset();
    }

    public void reset() {
        x = 5f;
        y = 0f;
        visible = false;
    }

    @Override
    public void update(World world, float dt) {
        // The Scratch sprite follows the player's location at +50 on x every frame.
        x = world.player.x + 50f;
        y = world.player.y;

        if (world.scene != World.Scene.KITCHEN) {
            visible = false;
            return;
        }

        if (world.breadTouched) {
            visible = true;
        }

        // "put in oven": touching the stove while visible.
        if (world.ovenResetTimer <= 0f && visible && overlaps(world.oven)) {
            visible = false;
            world.breadInOven = true;
            world.breadTouched = false;
            world.ovenResetTimer = 5f;
        }
    }
}
