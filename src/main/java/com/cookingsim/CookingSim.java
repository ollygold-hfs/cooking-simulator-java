package com.cookingsim;

import com.badlogic.gdx.Game;

public class CookingSim extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }
}
