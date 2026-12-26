package com.tanchiki.libgdx.model.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.tanchiki.libgdx.util.TextureLoader;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.tanchiki.libgdx.model.tanks.TankUser;
import com.tanchiki.libgdx.stage.GameStage;
import com.tanchiki.libgdx.util.Settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Touch D-pad.
 *
 * Rewritten as a single actor with explicit pointer tracking. The previous
 * version was four separate buttons whose drag handler recomputed the
 * direction from the finger position relative to the pad centre, so a finger
 * resting near a border (or a second finger) kept flipping the direction and
 * the tank drove "куда попало".
 *
 * Rules now:
 *  - each arrow is its own square zone, separated by a gap;
 *  - only the most recently pressed finger controls the tank;
 *  - releasing a finger falls back to any other finger still held down,
 *    releasing a non-active finger never stops the tank;
 *  - sliding across the pad switches direction only when the finger is
 *    clearly inside another arrow's zone (inner margin = hysteresis), so
 *    borders and the centre gap never change the direction.
 */
public class Buttons extends Actor {
    private final GameStage gameStage = GameStage.getInstance();

    /** Size of one arrow zone. */
    private final float size = Gdx.graphics.getHeight() / 6.2f;
    /** Gap between neighbouring arrow zones. */
    private final float gap = size * 0.22f;

    private final Sprite[] normal = new Sprite[4];
    private final Sprite[] pressed = new Sprite[4];
    private static final TankUser.Vec[] DIRS = {
            TankUser.Vec.LEFT, TankUser.Vec.UP, TankUser.Vec.RIGHT, TankUser.Vec.DOWN
    };

    /** Pointers currently down on the pad, in press order (last = active). */
    private final ArrayList<Integer> pointerOrder = new ArrayList<>();
    private final Map<Integer, TankUser.Vec> pointerDir = new HashMap<>();

    public Buttons() {
        Texture texture = new Texture(TextureLoader.path("ui/black/play.png"));
        Texture textureH = new Texture(TextureLoader.path("ui/black/play_h.png"));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        textureH.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        // play.png points right; rotate copies for the other directions,
        // same rotations the original four buttons used.
        int[] rotations = {2, 1, 0, -1}; // LEFT, UP, RIGHT, DOWN (quarter turns CCW)
        for (int i = 0; i < 4; i++) {
            normal[i] = rotated(texture, rotations[i]);
            pressed[i] = rotated(textureH, rotations[i]);
        }

        float total = size * 3 + gap * 2;
        setSize(total, total);
        setPosition(size * 0.25f, size * 0.25f);
        getColor().a = 0.9f;

        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                TankUser.Vec dir = directionAt(x, y, 0f);
                if (dir == null) return false;
                pointerOrder.remove((Integer) pointer);
                pointerOrder.add(pointer);
                pointerDir.put(pointer, dir);
                apply();
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (!pointerDir.containsKey(pointer)) return;
                // Hysteresis: while sliding, only switch when the finger is
                // well inside another zone, not merely across its border.
                TankUser.Vec dir = directionAt(x, y, size * 0.14f);
                if (dir != null && dir != pointerDir.get(pointer)) {
                    pointerDir.put(pointer, dir);
                    // The sliding finger is the one the player is steering with.
                    pointerOrder.remove((Integer) pointer);
                    pointerOrder.add(pointer);
                    apply();
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                pointerOrder.remove((Integer) pointer);
                pointerDir.remove(pointer);
                apply();
            }
        });
    }

    private static Sprite rotated(Texture texture, int quarterTurnsCcw) {
        Sprite sprite = new Sprite(texture);
        for (int i = 0; i < Math.abs(quarterTurnsCcw); i++)
            sprite.rotate90(quarterTurnsCcw < 0);
        return sprite;
    }

    /** Zone rectangle for a direction index, in local coordinates. */
    private float zoneX(int i) {
        switch (DIRS[i]) {
            case LEFT: return 0f;
            case RIGHT: return (size + gap) * 2;
            default: return size + gap; // UP, DOWN
        }
    }

    private float zoneY(int i) {
        switch (DIRS[i]) {
            case DOWN: return 0f;
            case UP: return (size + gap) * 2;
            default: return size + gap; // LEFT, RIGHT
        }
    }

    /**
     * Direction whose zone contains the point, or null for the centre, the
     * gaps and the corners. {@code margin} shrinks every zone (hysteresis
     * while sliding).
     */
    private TankUser.Vec directionAt(float x, float y, float margin) {
        for (int i = 0; i < 4; i++) {
            float zx = zoneX(i), zy = zoneY(i);
            if (x >= zx + margin && x <= zx + size - margin
                    && y >= zy + margin && y <= zy + size - margin)
                return DIRS[i];
        }
        return null;
    }

    /** Only arrow zones are touchable; corners/gaps let touches fall through. */
    @Override
    public Actor hit(float x, float y, boolean touchable) {
        if (touchable && getTouchable() != Touchable.enabled) return null;
        return directionAt(x, y, 0f) != null ? this : null;
    }

    private TankUser.Vec activeDirection() {
        for (int i = pointerOrder.size() - 1; i >= 0; i--) {
            TankUser.Vec dir = pointerDir.get(pointerOrder.get(i));
            if (dir != null) return dir;
        }
        return TankUser.Vec.NONE;
    }

    private void apply() {
        if (gameStage.tankUser != null)
            gameStage.tankUser.setStateMotion(activeDirection());
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        // If the game was paused (or ended) while a finger was held, the
        // touchUp may never reach us; don't leave the tank driving itself.
        if ((Settings.pause || !Settings.start_game) && !pointerOrder.isEmpty()) {
            pointerOrder.clear();
            pointerDir.clear();
            apply();
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        TankUser.Vec active = activeDirection();
        float alpha = getColor().a * parentAlpha;
        for (int i = 0; i < 4; i++) {
            Sprite sprite = DIRS[i] == active ? pressed[i] : normal[i];
            sprite.setBounds(getX() + zoneX(i), getY() + zoneY(i), size, size);
            sprite.setAlpha(alpha);
            sprite.draw(batch);
        }
    }
}
