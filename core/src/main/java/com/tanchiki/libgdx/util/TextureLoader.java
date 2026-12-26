package com.tanchiki.libgdx.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.TextureLoader.TextureParameter;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

public class TextureLoader {

    private static TextureLoader textureLoader = null;

    public static TextureLoader getInstance() {
        if (textureLoader == null) textureLoader = new TextureLoader();
        return textureLoader;
    }

    private Texture bonus;
    private Texture icons;
    private Texture expl;
    private Texture tank_light;
    private Texture tank_heavy;
    private Texture tank_siege;
    private Texture tank_kamikaze;
    private Texture tank_user_hd;
    private Texture tank_user_hd_night;
    private Texture tank_user_hd_desert;
    private Texture walls;
    private Texture terrains;
    private Texture rings;
    private Texture bullets;
    private Texture builds;
    private Texture buildings;
    private Texture track;
    private Texture tree;
    private Texture mines;
    private Texture health_red, health_yell;
    private Texture airplane;
    private Texture spike;
    private Texture cloud;
    private Texture art;
    private Texture triggers;
    private Texture panel_health;
    private Texture overrlaps;
    private Texture turret;
    private Texture overlay_corner;
    private Texture explRed;
    private Texture explPlazma;
    private TextureRegion[][] tl;
    private TextureRegion[][] te;
    private TextureRegion[][] th;
    private TextureRegion[][] w;
    private TextureRegion[][] t;
    private TextureRegion[][] ts;
    private TextureRegion[][] tk;
    private TextureRegion[][] tuhd;
    private TextureRegion[][] tuhdNight;
    private TextureRegion[][] tuhdDesert;
    private TextureRegion[][] r;
    private TextureRegion[][] b;
    private TextureRegion[][] e;
    private TextureRegion[][] bu;
    private TextureRegion[][] bui;
    private TextureRegion[][] tr;
    private TextureRegion[][] hr, hy;
    private TextureRegion[][] i;
    private TextureRegion[][] bo;
    private TextureRegion[][] m;
    private TextureRegion[][] air;
    private TextureRegion[][] s;
    private TextureRegion[][] c;
    private TextureRegion[][] tu;
    private TextureRegion[][] trig;
    private TextureRegion[][] ph;
    private TextureRegion[][] o;
    private TextureRegion[][] co;
    private TextureRegion[][] er;
    private TextureRegion[][] ep;

    public TextureRegion d = billet();

    /** Asset path for a texture, following the Classic / HD setting. */
    public static String path(String rel) {
        return (Settings.hdGraphics ? "texture_hd/" : "texture/") + rel;
    }

    private static TextureRegion billet() {
        Texture texture = new Texture(path("ui/billet.png"));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return new TextureRegion(texture);
    }
    public static AssetManager manager = new AssetManager();

    public TextureLoader() {
        icons = manager.get(path("ui/icons.png"));
        track = manager.get(path("terrain/tracks.png"));
        buildings = manager.get(path("builds/buildings.png"));
        expl = manager.get(path("explosion/expl_big.png"));
        builds = manager.get(path("builds/big_builds.png"));
        tank_heavy = manager.get(path("tanks/tank_heavy.png"));
        tank_light = manager.get(path("tanks/tank_light.png"));
        tank_siege = manager.get(path("tanks/tank_siege.png"));
        tank_kamikaze = manager.get(path("tanks/tank_kamikaze.png"));
        tank_user_hd = manager.get("texture/tanks/tank_user_hd.png");
        tank_user_hd_night = manager.get("texture/tanks/tank_user_hd_night.png");
        tank_user_hd_desert = manager.get("texture/tanks/tank_user_hd_desert.png");
        rings = manager.get(path("ui/rings.png"));
        walls = manager.get(path("terrain/walls.png"));
        bullets = manager.get(path("bullet/bullets.png"));
        terrains = manager.get(path("terrain/ground.png"));
        health_red = manager.get(path("ui/health_red.png"));
        health_yell = manager.get(path("ui/health_yell.png"));
        tree = manager.get(path("ui/palms.png"));
        bonus = manager.get(path("ui/powerups.png"));
        mines = manager.get(path("terrain/mines.png"));
        airplane = manager.get(path("builds/aircrafts.png"));
        spike = manager.get(path("terrain/spikes.png"));
        cloud = manager.get(path("terrain/clouds.png"));
        triggers = manager.get(path("terrain/triggers.png"));
        panel_health = manager.get(path("ui/panel_health.png"));
        overrlaps = manager.get(path("ui/overlays.png"));
        turret = manager.get(path("tanks/turret.png"));
        overlay_corner = manager.get(path("ui/overlay_corn.png"));
        explRed = manager.get(path("explosion/expl_big_red.png"));
        explPlazma = manager.get(path("explosion/expl_big_plasma.png"));
        // Smooth scaling on high-resolution phone screens.
        for (Texture texture : new Texture[]{bonus, icons, expl, tank_light, tank_heavy,
                tank_siege, tank_kamikaze, tank_user_hd, tank_user_hd_night, tank_user_hd_desert, walls, terrains, rings, bullets, builds, buildings,
                track, tree, mines, health_red, health_yell, airplane, spike, cloud, art,
                triggers, panel_health, overrlaps, turret, overlay_corner, explRed, explPlazma}) {
            if (texture != null && !Gdx.graphics.isGL30Available())
                texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        split();
    }

    public static void load() {
        // Settings (incl. Classic / HD) must be known before queueing
        // textures; GameStage loads them again later, harmlessly.
        SavePreferences.getInstance().loadSettings();
        TextureParameter parameter = new TextureParameter();
        // The upscaled sheets are drawn much smaller than their texture size
        // on a phone screen. Without mipmaps that downscaling aliases badly
        // ("лесенка" / shimmering) and the upscale is invisible. Sprite
        // sheets are not power-of-two, so mipmaps need GLES3 (enabled in
        // MainActivity); on a GLES2 fallback keep plain Linear, which is
        // the only legal option there.
        boolean mipmaps = Gdx.graphics.isGL30Available();
        parameter.genMipMaps = mipmaps;
        parameter.minFilter = mipmaps
                ? Texture.TextureFilter.MipMapLinearLinear
                : Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        manager.load(path("ui/icons.png"), Texture.class, parameter);
        manager.load(path("terrain/tracks.png"), Texture.class, parameter);
        manager.load(path("builds/buildings.png"), Texture.class, parameter);
        manager.load(path("explosion/expl_big.png"), Texture.class, parameter);
        manager.load(path("builds/big_builds.png"), Texture.class, parameter);
        manager.load(path("tanks/tank_heavy.png"), Texture.class, parameter);
        manager.load(path("tanks/tank_light.png"), Texture.class, parameter);
        manager.load(path("tanks/tank_siege.png"), Texture.class, parameter);
        manager.load(path("tanks/tank_kamikaze.png"), Texture.class, parameter);
        manager.load("texture/tanks/tank_user_hd.png", Texture.class, parameter);
        manager.load("texture/tanks/tank_user_hd_night.png", Texture.class, parameter);
        manager.load("texture/tanks/tank_user_hd_desert.png", Texture.class, parameter);
        manager.load(path("ui/rings.png"), Texture.class, parameter);
        manager.load(path("terrain/walls.png"), Texture.class, parameter);
        manager.load(path("bullet/bullets.png"), Texture.class, parameter);
        manager.load(path("terrain/ground.png"), Texture.class, parameter);
        manager.load(path("ui/health_red.png"), Texture.class, parameter);
        manager.load(path("ui/health_yell.png"), Texture.class, parameter);
        manager.load(path("ui/palms.png"), Texture.class, parameter);
        manager.load(path("ui/powerups.png"), Texture.class, parameter);
        manager.load(path("terrain/mines.png"), Texture.class, parameter);
        manager.load(path("builds/aircrafts.png"), Texture.class, parameter);
        manager.load(path("terrain/spikes.png"), Texture.class, parameter);
        manager.load(path("terrain/clouds.png"), Texture.class, parameter);
        manager.load(path("terrain/triggers.png"), Texture.class, parameter);
        manager.load(path("ui/panel_health.png"), Texture.class, parameter);
        manager.load(path("ui/overlays.png"), Texture.class, parameter);
        manager.load(path("tanks/turret.png"), Texture.class, parameter);
        manager.load(path("ui/overlay_corn.png"), Texture.class, parameter);
        manager.load(path("explosion/expl_big_red.png"), Texture.class, parameter);
        manager.load(path("explosion/expl_big_plasma.png"), Texture.class, parameter);
    }

    private void split() {
        tr = TextureRegion.split(track, track.getWidth() / 20, track.getHeight() / 1);
        tl = TextureRegion.split(tank_light, tank_light.getWidth() / 16, tank_light.getHeight() / 1);
        ts = TextureRegion.split(tank_siege, tank_siege.getWidth() / 16, tank_siege.getHeight() / 1);
        th = TextureRegion.split(tank_heavy, tank_light.getWidth() / 16, tank_light.getHeight() / 1);
        tk = TextureRegion.split(tank_kamikaze, tank_kamikaze.getWidth() / 16, tank_kamikaze.getHeight() / 1);
        tuhd = TextureRegion.split(tank_user_hd, tank_user_hd.getWidth() / 16, tank_user_hd.getHeight() / 1);
        tuhdNight = TextureRegion.split(tank_user_hd_night, tank_user_hd_night.getWidth() / 16, tank_user_hd_night.getHeight() / 1);
        tuhdDesert = TextureRegion.split(tank_user_hd_desert, tank_user_hd_desert.getWidth() / 16, tank_user_hd_desert.getHeight() / 1);
        w = TextureRegion.split(walls, walls.getHeight(), walls.getHeight() / 1);
        t = TextureRegion.split(terrains, terrains.getHeight(), terrains.getHeight() / 1);
        r = TextureRegion.split(rings, rings.getWidth() / 5, rings.getHeight() / 1);
        bu = TextureRegion.split(builds, builds.getWidth() / 2, builds.getHeight() / 1);
        e = TextureRegion.split(expl, expl.getWidth() / 28, expl.getHeight() / 1);
        bui = TextureRegion.split(buildings, buildings.getWidth() / 5, buildings.getHeight() / 1);
        b = TextureRegion.split(bullets, bullets.getWidth() / 23, bullets.getHeight() / 1);
        hr = TextureRegion.split(health_red, health_red.getWidth() / 12, health_red.getHeight() / 1);
        hy = TextureRegion.split(health_yell, health_yell.getWidth() / 12, health_yell.getHeight() / 1);
        te = TextureRegion.split(tree, tree.getWidth() / 5, tree.getHeight() / 1);
        i = TextureRegion.split(icons, icons.getWidth() / 43, icons.getHeight() / 1);
        bo = TextureRegion.split(bonus, bonus.getWidth() / 20, bonus.getHeight() / 1);
        m = TextureRegion.split(mines, mines.getWidth() / 5, mines.getHeight() / 1);
        air = TextureRegion.split(airplane, airplane.getWidth() / 2, airplane.getHeight());
        s = TextureRegion.split(spike, spike.getWidth() / 3, spike.getHeight());
        c = TextureRegion.split(cloud, cloud.getWidth() / 6, cloud.getHeight());
        trig = TextureRegion.split(triggers, triggers.getWidth() / 10, triggers.getHeight());
        ph = TextureRegion.split(panel_health, panel_health.getWidth() / 6, panel_health.getHeight() / 1);
        o = TextureRegion.split(overrlaps, overrlaps.getWidth() / 5, overrlaps.getHeight() / 1);
        tu = TextureRegion.split(turret, turret.getWidth() / 16, turret.getHeight() / 1);
        co = TextureRegion.split(overlay_corner, overlay_corner.getWidth() / 4, overlay_corner.getHeight());
        er = TextureRegion.split(explRed, explRed.getWidth() / 12, explRed.getHeight());
        ep = TextureRegion.split(explPlazma, explPlazma.getWidth() / 12, explPlazma.getHeight());
    }

    public static void init() {
        getInstance();
    }

    public TextureRegion[][] getOverlayCorner() {
        return co;
    }

    public TextureRegion[][] getTurrets() {
        return tu;
    }

    public TextureRegion[][] getOverlayers() {
        return o;
    }

    public TextureRegion[][] getPanelHealth() {
        return ph;
    }

    public TextureRegion[][] getTriggers() {
        return trig;
    }

    public TextureRegion[][] getClouds() {
        return c;
    }

    public TextureRegion[][] getSpike() {
        return s;
    }

    public TextureRegion[][] getAirplane() {
        return air;
    }

    public TextureRegion[][] getMines() {
        return m;
    }

    public TextureRegion[][] getBonus() {
        return bo;
    }

    public TextureRegion[][] getIcons() {
        return i;
    }

    public TextureRegion[][] getPalms() {
        return te;
    }

    public TextureRegion[][] getHealthRed() {
        return hr;
    }

    public TextureRegion[][] getHealthYell() {
        return hy;
    }

    public TextureRegion[][] getTracks() {
        return tr;
    }

    public TextureRegion[][] getBuildings() {
        return bui;
    }

    public TextureRegion[][] getRedExpl() {
        return er;
    }

    public TextureRegion[][] getBlueExpl() {
        return ep;
    }

    public TextureRegion[][] getExpl() {
        return e;
    }

    public TextureRegion[][] getBuilds() {
        return bu;
    }

    public TextureRegion[][] getTankLight() {
        return tl;
    }

    public TextureRegion[][] getTankHeavy() {
        return th;
    }

    public TextureRegion[][] getTankSiege() {
        return ts;
    }

    public TextureRegion[][] getTankKamikaze() {
        return tk;
    }

    /** HD skin of the player tank (16 direction frames). */
    public TextureRegion[][] getTankUserHd() {
        return tuhd;
    }

    /** HD skin frames by Settings.SKIN_* id (classic falls back to silver). */
    public TextureRegion[][] getTankUserSkin(int skin) {
        switch (skin) {
            case Settings.SKIN_NIGHT:
                return tuhdNight;
            case Settings.SKIN_DESERT:
                return tuhdDesert;
            default:
                return tuhd;
        }
    }

    public TextureRegion[][] getWalls() {
        return w;
    }

    public TextureRegion[][] getTerrains() {
        return t;
    }

    public TextureRegion[][] getRings() {
        return r;
    }

    public TextureRegion[][] getBullets() {
        return b;
    }
}
