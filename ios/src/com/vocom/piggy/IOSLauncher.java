package com.vocom.piggy;

import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIRectEdge;

import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import com.vocom.Lorenzo.LorenzoGame;


public class IOSLauncher extends IOSApplication.Delegate {
    @Override
    protected IOSApplication createApplication() {
        IOSApplicationConfiguration config = new IOSApplicationConfiguration();
        config.orientationLandscape = true;
        config.orientationPortrait = false;
        config.preventScreenDimming = true;
        config.statusBarVisible = false;
        config.hideHomeIndicator = true;
        config.screenEdgesDeferringSystemGestures = UIRectEdge.All;
        config.useAccelerometer = false;
        config.useCompass = false;
        config.useHaptics = false;
        config.preferredFramesPerSecond = 60;
        return new IOSApplication(new LorenzoGame(), config);
    }

    public static void main(String[] argv) {
        NSAutoreleasePool pool = new NSAutoreleasePool();
        UIApplication.main(argv, null, IOSLauncher.class);
        pool.close();
    }
}