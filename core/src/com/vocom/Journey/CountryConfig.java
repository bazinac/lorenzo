package com.vocom.Journey;

import java.util.Collections;
import java.util.List;

import com.vocom.GameObjects.Food.Kind;

public final class CountryConfig {

    public enum AmbientParticles {
        NONE,
        SNOW,
        SAKURA
    }

    public final int index;
    public final String id;
    public final String displayName;
    public final String bannerSubtitle;
    public final int startFloor;
    public final int endFloor;

    public final float skyR, skyG, skyB;
    public final float platformTintR, platformTintG, platformTintB;
    public final String horizonPath;
    public final float horizonParallax;
    public final AmbientParticles ambientParticles;
    public final String musicPath;

    public final int scrollSpeed;
    public final int platformWidth;
    public final int platformGap;
    public final float gravity;
    public final int yMin;
    public final int yMax;
    public final int maxUp;
    public final int maxDown;

    public final int onPlatBonus;
    public final int onPlatNeutral;
    public final int onPlatMalus;
    public final int onPlatEmpty;

    public final int aerialBonus;
    public final int aerialNeutral;
    public final int aerialMalus;
    public final int aerialEmpty;

    public final int specialsPer50;

    public final List<Kind> bonusPool;
    public final List<Kind> neutralPool;
    public final List<Kind> malusPool;
    public final List<Kind> specialPool;

    public CountryConfig(
            int index, String id, String displayName, String bannerSubtitle,
            int startFloor, int endFloor,
            int skyHex, int platformTintHex,
            String horizonPath, float horizonParallax, AmbientParticles ambientParticles,
            String musicPath,
            int scrollSpeed, int platformWidth, int platformGap, float gravity,
            int yMin, int yMax, int maxUp, int maxDown,
            int onPlatBonus, int onPlatNeutral, int onPlatMalus, int onPlatEmpty,
            int aerialBonus, int aerialNeutral, int aerialMalus, int aerialEmpty,
            int specialsPer50,
            List<Kind> bonusPool, List<Kind> neutralPool, List<Kind> malusPool, List<Kind> specialPool
    ) {
        this.index = index;
        this.id = id;
        this.displayName = displayName;
        this.bannerSubtitle = bannerSubtitle;
        this.startFloor = startFloor;
        this.endFloor = endFloor;

        this.skyR = ((skyHex >> 16) & 0xFF) / 255f;
        this.skyG = ((skyHex >> 8) & 0xFF) / 255f;
        this.skyB = (skyHex & 0xFF) / 255f;
        this.platformTintR = ((platformTintHex >> 16) & 0xFF) / 255f;
        this.platformTintG = ((platformTintHex >> 8) & 0xFF) / 255f;
        this.platformTintB = (platformTintHex & 0xFF) / 255f;

        this.horizonPath = horizonPath;
        this.horizonParallax = horizonParallax;
        this.ambientParticles = ambientParticles;
        this.musicPath = musicPath;

        this.scrollSpeed = scrollSpeed;
        this.platformWidth = platformWidth;
        this.platformGap = platformGap;
        this.gravity = gravity;
        this.yMin = yMin;
        this.yMax = yMax;
        this.maxUp = maxUp;
        this.maxDown = maxDown;

        this.onPlatBonus = onPlatBonus;
        this.onPlatNeutral = onPlatNeutral;
        this.onPlatMalus = onPlatMalus;
        this.onPlatEmpty = onPlatEmpty;

        this.aerialBonus = aerialBonus;
        this.aerialNeutral = aerialNeutral;
        this.aerialMalus = aerialMalus;
        this.aerialEmpty = aerialEmpty;

        this.specialsPer50 = specialsPer50;

        this.bonusPool = Collections.unmodifiableList(bonusPool);
        this.neutralPool = Collections.unmodifiableList(neutralPool);
        this.malusPool = Collections.unmodifiableList(malusPool);
        this.specialPool = Collections.unmodifiableList(specialPool);
    }

}
