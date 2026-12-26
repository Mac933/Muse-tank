package com.tanchiki.libgdx.stage;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.tanchiki.libgdx.util.TextureLoader;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.tanchiki.libgdx.model.tanks.TankUser;
import com.tanchiki.libgdx.model.ui.*;
import com.tanchiki.libgdx.util.Settings;
import com.tanchiki.libgdx.util.WeaponData;

/**
 * In-game HUD layer.
 *
 * Based on the original PanelStage with one important fix: the pause button
 * never received touches. The MiniMap actor is a height/3 square in the same
 * top-left corner, was added after the pause button and is touchable by
 * default, so it swallowed every tap on the pause button even when the radar
 * (and thus the minimap drawing) was not bought yet. Decorative HUD actors
 * are now explicitly non-touchable and the pause button is added last, on
 * top of everything else. The Android Back button also opens pause.
 */
public class PanelStage extends Stage {
    private static PanelStage panelStage = null;

    public static PanelStage getInstance() {
        if (panelStage == null) panelStage = new PanelStage();
        return panelStage;
    }

    public Group toasts;

    private PanelStage() {
        PanelStage.panelStage = this;

        toasts = new Group();
        toasts.setTouchable(Touchable.disabled);

        CornerOverlayer corners = new CornerOverlayer();
        corners.setTouchable(Touchable.disabled);
        addActor(corners);

        addActor(new TSButton());
        if (!(Gdx.app.getType().equals(Application.ApplicationType.Desktop) ||
                Gdx.app.getType().equals(Application.ApplicationType.WebGL))) {
            addActor(new Buttons());
        }

        InfoPanel info = new InfoPanel();
        info.setTouchable(Touchable.disabled);
        addActor(info);

        MiniMap map = new MiniMap();
        map.setPosition(0, getHeight() - map.getHeight());
        // Drawing only: must never intercept touches meant for the pause
        // button underneath it in the same corner.
        map.setTouchable(Touchable.disabled);
        addActor(map);
        addActor(toasts);

        // Pause button last so it is drawn and hit-tested above the minimap.
        if (!(Gdx.app.getType().equals(Application.ApplicationType.Desktop) ||
                Gdx.app.getType().equals(Application.ApplicationType.WebGL))) {
            addActor(new PauseButton());
        }

        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (GameStage.getInstance().tankUser != null)
                    switch (keycode) {
                        case Input.Keys.A:
                        case Input.Keys.LEFT:
                            GameStage.getInstance().tankUser.setStateMotion(TankUser.Vec.LEFT);
                            break;
                        case Input.Keys.W:
                        case Input.Keys.UP:
                            GameStage.getInstance().tankUser.setStateMotion(TankUser.Vec.UP);
                            break;
                        case Input.Keys.S:
                        case Input.Keys.DOWN:
                            GameStage.getInstance().tankUser.setStateMotion(TankUser.Vec.DOWN);
                            break;
                        case Input.Keys.D:
                        case Input.Keys.RIGHT:
                            GameStage.getInstance().tankUser.setStateMotion(TankUser.Vec.RIGHT);
                            break;
                    }
                return super.keyDown(event, keycode);
            }

            @Override
            public boolean keyUp(InputEvent event, int keycode) {
                if (GameStage.getInstance().tankUser != null && keycode == GameStage.getInstance().tankUser.getCurrentStateMotion().key)
                    GameStage.getInstance().tankUser.setStateMotion(TankUser.Vec.NONE);
                return super.keyUp(event, keycode);
            }
        });
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                switch (keycode) {
                    case Input.Keys.ESCAPE:
                    case Input.Keys.BACK:
                        // Android Back / Esc: pause during a mission, resume
                        // from the pause menu, do nothing in the main menu
                        // (never exit the game by accident).
                        if (Settings.pauseView) {
                            Settings.pauseView = false;
                            Settings.pause = false;
                        } else if (Settings.start_game && !Settings.pause) {
                            Settings.pauseView = true;
                            Settings.pause = true;
                        }
                        break;
                    case Input.Keys.Q:
                        GameStage.getInstance().tankUser.enterHangar();
                        break;
                    case Input.Keys.E:
                        WeaponMenuStage.getInstance().showMenu();
                        break;
                    case Input.Keys.R:
                        GameStage.getInstance().tankUser.doRepair();
                        break;
                }
                return super.keyDown(event, keycode);
            }
        });
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (GameStage.getInstance().tankUser != null)
                    switch (keycode) {
                        case Input.Keys.NUMPAD_1:
                            GameStage.getInstance().tankUser.setStateFire(TankUser.Fire.BULLET);
                            break;
                        case Input.Keys.NUMPAD_2:
                            GameStage.getInstance().tankUser.defaultAI.MINES();
                            break;
                        case Input.Keys.NUMPAD_3:
                            GameStage.getInstance().tankUser.setStateFire(TankUser.Fire.AIR);
                            break;
                    }
                return super.keyDown(event, keycode);
            }

            @Override
            public boolean keyUp(InputEvent event, int keycode) {
                if (GameStage.getInstance().tankUser != null && keycode == GameStage.getInstance().tankUser.getCurrentStateFire().key)
                    GameStage.getInstance().tankUser.setStateFire(TankUser.Fire.NONE);
                return super.keyUp(event, keycode);
            }
        });
    }

    public void addToast(String text) {
        toasts.addActor(new ToastGame(text));
    }

    private static class PauseButton extends TextButton {
        PauseButton() {
            super("", new TextButton.TextButtonStyle(null, null, null, new BitmapFont()));
            Texture pause = new Texture(TextureLoader.path("ui/black/pause.png"));
            Texture pauseH = new Texture(TextureLoader.path("ui/black/pause_h.png"));
            pause.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            pauseH.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            getStyle().up = new TextureRegionDrawable(pause);
            getStyle().checked = getStyle().up;
            getStyle().down = new TextureRegionDrawable(pauseH);

            // Bigger than the original height/7.2 so it is easy to hit with
            // a finger, with a small margin from the screen corner.
            float size = Gdx.graphics.getHeight() / 6f;
            setSize(size, size);
            addListener(new ClickListener() {
                @Override
                public boolean touchDown(InputEvent e, float x, float y, int pointer, int button) {
                    // React on touch down, not on the full click, so pause
                    // opens immediately and reliably.
                    if (Settings.start_game && !Settings.pause) {
                        Settings.pauseView = true;
                        Settings.pause = true;
                    }
                    return super.touchDown(e, x, y, pointer, button);
                }
            });
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            float margin = getHeight() * 0.12f;
            if (WeaponData.radar == 0) {
                setPosition(margin, Gdx.graphics.getHeight() - getHeight() - margin);
            } else {
                // Below the minimap so both stay visible and tappable.
                setPosition(margin, Gdx.graphics.getHeight() - getHeight()
                        - Gdx.graphics.getHeight() / 3f - margin);
            }
        }
    }
}
