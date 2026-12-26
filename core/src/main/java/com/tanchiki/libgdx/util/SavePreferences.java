package com.tanchiki.libgdx.util;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.tanchiki.libgdx.stage.GameStage;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;

public class SavePreferences {
    private static SavePreferences instance = null;

    public static SavePreferences getInstance() {
        if (instance == null)
            instance = new SavePreferences();
        return instance;
    }

    private final String dir = storageDir();

    private static String storageDir() {
        try {
            String path = Gdx.files.getLocalStoragePath();
            if (path != null && path.length() > 0)
                return path.endsWith("/") ? path : path + "/";
        } catch (Exception ignored) {
        }
        return Gdx.app.getType().equals(Application.ApplicationType.Android) ?
                "/data/data/com.tanchiki.libgdx/files/" : "";
    }

    private SavePreferences() {
    }

    public void save(int slot) {
        save("slot" + slot);
    }

    public void load(int slot) {
        load("slot" + slot);
    }

    public void loadContinues() {
        load("slot_autosave");
    }

    public void saveContinues() {
        save("slot_autosave");
    }

    public void reset() {
        try {
            GameStage.next_level = 0;
            for (Field f : WeaponData.class.getFields()) {
                f.set(null, 0);
            }
            for (Field f : WeaponData.Upgrade.class.getFields()) {
                f.set(null, 0);
            }
            Settings.TankUserSettings.coin = 100;
            Settings.TankUserSettings.star = 0;
            Settings.TankUserSettings.tank_level = 1;
            Settings.TankUserSettings.bullet_type = 1;
            Settings.TankUserSettings.plus_bullet_type1 = 1;
            Settings.TankUserSettings.plus_bullet_type2 = 1;

            WeaponData.live = 4;
            WeaponData.light_bullet = 100;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean haveContinues() {
        loadContinues();
        return GameStage.next_level > 0;
    }

    private synchronized void save(String name) {
        try {
            FileOutputStream out = new FileOutputStream(dir + name);
            out.write(ByteBuffer.allocate(4).putInt(GameStage.next_level).array());
            for (Field f : WeaponData.class.getFields()) {
                out.write(ByteBuffer.allocate(4).putInt(f.getInt(null)).array());
            }
            for (Field f : Settings.TankUserSettings.class.getFields()) {
                out.write(ByteBuffer.allocate(4).putInt(f.getInt(null)).array());
            }
            for (Field f : WeaponData.Upgrade.class.getFields()) {
                out.write(ByteBuffer.allocate(4).putInt(f.getInt(null)).array());
            }
            out.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void load(String name) {
        try {
            FileInputStream in = new FileInputStream(dir + name);
            byte[] bytes = new byte[4];
            in.read(bytes);
            GameStage.next_level = ByteBuffer.wrap(bytes).getInt();
            for (Field f : WeaponData.class.getFields()) {
                in.read(bytes);
                f.set(null, ByteBuffer.wrap(bytes).getInt());
            }
            for (Field f : Settings.TankUserSettings.class.getFields()) {
                in.read(bytes);
                f.set(null, ByteBuffer.wrap(bytes).getInt());
            }
            for (Field f : WeaponData.Upgrade.class.getFields()) {
                in.read(bytes);
                f.set(null, ByteBuffer.wrap(bytes).getInt());
            }
            in.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public synchronized void saveSettings() {
        try {
            FileOutputStream out = new FileOutputStream(dir + "settings");
            out.write(ByteBuffer.allocate(10).putFloat(Settings.volumeMusic).array());
            out.write(ByteBuffer.allocate(10).putFloat(Settings.volumeEffect).array());
            out.write(ByteBuffer.allocate(10).putFloat(Settings.zoom).array());
            out.write(ByteBuffer.allocate(10).putFloat(Settings.tankSpeed).array());
            out.write(ByteBuffer.allocate(10).putFloat(Settings.turnSpeed).array());
            out.write(ByteBuffer.allocate(10).putFloat(Settings.bulletSpeed).array());
            out.write(ByteBuffer.allocate(10).putInt(Settings.tankSkin).array());
            out.write(ByteBuffer.allocate(10).putInt(Settings.hdGraphics ? 1 : 0).array());
            out.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static float clampSpeed(float value) {
        if (Float.isNaN(value) || value <= 0) return 1f;
        return Math.max(0.3f, Math.min(2f, value));
    }

    public void loadSettings() {
        try {
            FileInputStream in = new FileInputStream(dir + "settings");
            byte[] bytes = new byte[10];
            in.read(bytes);
            Settings.volumeMusic = ByteBuffer.wrap(bytes).getFloat();
            in.read(bytes);
            Settings.volumeEffect = ByteBuffer.wrap(bytes).getFloat();
            in.read(bytes);
            Settings.zoom = ByteBuffer.wrap(bytes).getFloat();
            // Speed settings were added later; older settings files end here.
            if (in.read(bytes) == bytes.length)
                Settings.tankSpeed = clampSpeed(ByteBuffer.wrap(bytes).getFloat());
            if (in.read(bytes) == bytes.length)
                Settings.turnSpeed = clampSpeed(ByteBuffer.wrap(bytes).getFloat());
            if (in.read(bytes) == bytes.length)
                Settings.bulletSpeed = clampSpeed(ByteBuffer.wrap(bytes).getFloat());
            // Tank skin was added later; older settings files end here.
            if (in.read(bytes) == bytes.length) {
                int skin = ByteBuffer.wrap(bytes).getInt();
                Settings.tankSkin = skin >= Settings.SKIN_CLASSIC
                        && skin <= Settings.SKIN_DESERT ? skin : Settings.SKIN_HD;
            }
            // HD graphics switch was added later; older files end here.
            if (in.read(bytes) == bytes.length)
                Settings.hdGraphics = ByteBuffer.wrap(bytes).getInt() != 0;
            in.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
