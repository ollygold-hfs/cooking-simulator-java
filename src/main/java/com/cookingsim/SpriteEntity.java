package com.cookingsim;

import com.cookingsim.gfx.Costume;

/** A sprite whose only behaviour is handled by the world or by its own scene logic. */
public class SpriteEntity extends Entity {
    public SpriteEntity(Costume costume, float x, float y) {
        this.costume = costume;
        this.x = x;
        this.y = y;
    }
}
