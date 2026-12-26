package com.vocom.Helpers;

/**
 * Platform-agnostic leaderboard service interface.
 * Desktop and iOS default to {@link #NOOP} until platform backends are wired up.
 */
public interface LeaderboardService {

    LeaderboardService NOOP = new LeaderboardService() {
        @Override
        public boolean isSupported() {
            return false;
        }

        @Override
        public boolean isConfigured() {
            return false;
        }

        @Override
        public void signIn() {
        }

        @Override
        public void submitDistanceKm(int distanceKm) {
        }

        @Override
        public void submitVictoryTimeMs(long durationMs) {
        }

        @Override
        public void showLeaderboards() {
        }
    };

    boolean isSupported();

    boolean isConfigured();

    void signIn();

    void submitDistanceKm(int distanceKm);

    void submitVictoryTimeMs(long durationMs);

    void showLeaderboards();

}
