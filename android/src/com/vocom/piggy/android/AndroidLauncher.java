package com.vocom.piggy.android;

import android.annotation.TargetApi;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.RoundedCorner;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.vocom.Helpers.UiText;
import com.vocom.Lorenzo.LorenzoGame;

public class AndroidLauncher extends AndroidApplication {

    private AndroidLeaderboardService leaderboardService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        leaderboardService = new AndroidLeaderboardService(this);
        leaderboardService.initialize();

        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        boolean previewVictory = debuggable && getIntent() != null && getIntent().getBooleanExtra("preview_victory", false);

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        initialize(new LorenzoGame(leaderboardService, previewVictory), config);
        applyImmersiveInsets();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getWindow().getDecorView().setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    updateHardwareCornerInsets(insets);
                    return v.onApplyWindowInsets(insets);
                }
            });
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveInsets();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                updateHardwareCornerInsets(getWindow().getDecorView().getRootWindowInsets());
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.S)
    private void updateHardwareCornerInsets(WindowInsets insets) {
        if (insets == null) {
            return;
        }
        RoundedCorner tlCorner = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT);
        RoundedCorner blCorner = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT);
        RoundedCorner trCorner = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT);
        RoundedCorner brCorner = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT);
        int tl = tlCorner != null ? tlCorner.getRadius() : 0;
        int bl = blCorner != null ? blCorner.getRadius() : 0;
        int tr = trCorner != null ? trCorner.getRadius() : 0;
        int br = brCorner != null ? brCorner.getRadius() : 0;
        int leftPx = Math.round(Math.max(tl, bl) * 0.65f);
        int rightPx = Math.round(Math.max(tr, br) * 0.65f);
        UiText.setHardwareCornerInsets(leftPx, rightPx);
    }

    private void applyImmersiveInsets() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }
}
