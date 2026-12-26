package com.tanchiki.libgdx;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.RelativeLayout;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.tanchiki.libgdx.screens.GameScreen;

public class MainActivity extends AndroidApplication {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useAccelerometer = false;
        config.useCompass = false;
        config.useWakelock = true;
        config.useImmersiveMode = true;
        // MSAA for smoother edges on modern high-resolution screens.
        config.numSamples = 4;
        // GLES3 allows mipmaps on non-power-of-two sprite sheets; without
        // them the upscaled textures alias when drawn small and the
        // graphics look no better than the original. LibGDX falls back to
        // GLES2 on devices without GLES3 support.
        config.useGL30 = true;

        View game = initializeForView(new GameScreen(), config);
        final RelativeLayout main = new RelativeLayout(this);
        setContentView(main, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        main.addView(game);
    }
}
