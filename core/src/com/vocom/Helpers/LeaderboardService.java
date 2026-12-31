package com.vocom.Helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Platform-agnostic leaderboard service interface.
 * Desktop and iOS default to {@link #NOOP} until platform backends are wired up.
 */
public interface LeaderboardService {

    enum Board {
        BEST_DISTANCE,
        FASTEST_VICTORY
    }

    enum TimeSpan {
        ALL_TIME,
        WEEKLY,
        DAILY
    }

    final class ScoreEntry {
        public final long rank;
        public final String displayRank;
        public final String playerName;
        public final long rawScore;
        public final String displayScore;
        public final boolean currentPlayer;

        public ScoreEntry(long rank, String displayRank, String playerName,
                          long rawScore, String displayScore, boolean currentPlayer) {
            this.rank = rank;
            this.displayRank = displayRank != null ? displayRank : String.valueOf(rank);
            this.playerName = playerName != null ? playerName : "";
            this.rawScore = rawScore;
            this.displayScore = displayScore != null ? displayScore : String.valueOf(rawScore);
            this.currentPlayer = currentPlayer;
        }
    }

    final class LoadResult {
        public enum Status {
            OK,
            NOT_SIGNED_IN,
            NOT_CONFIGURED,
            ERROR
        }

        public final Status status;
        public final List<ScoreEntry> topScores;
        public final ScoreEntry currentPlayerScore;
        public final String errorMessage;

        private LoadResult(Status status, List<ScoreEntry> topScores,
                           ScoreEntry currentPlayerScore, String errorMessage) {
            this.status = status;
            if (topScores == null || topScores.isEmpty()) {
                this.topScores = Collections.emptyList();
            } else {
                this.topScores = Collections.unmodifiableList(new ArrayList<ScoreEntry>(topScores));
            }
            this.currentPlayerScore = currentPlayerScore;
            this.errorMessage = errorMessage;
        }

        public static LoadResult ok(List<ScoreEntry> topScores, ScoreEntry currentPlayerScore) {
            return new LoadResult(Status.OK, topScores, currentPlayerScore, null);
        }

        public static LoadResult notSignedIn() {
            return new LoadResult(Status.NOT_SIGNED_IN, null, null, null);
        }

        public static LoadResult notConfigured() {
            return new LoadResult(Status.NOT_CONFIGURED, null, null, null);
        }

        public static LoadResult error(String message) {
            return new LoadResult(Status.ERROR, null, null, message);
        }
    }

    interface LoadCallback {
        void onResult(LoadResult result);
    }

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
        public void signIn(Runnable onComplete) {
            if (onComplete != null) {
                onComplete.run();
            }
        }

        @Override
        public void submitDistanceKm(int distanceKm) {
        }

        @Override
        public void submitVictoryTimeMs(long durationMs) {
        }

        @Override
        public void loadScores(Board board, TimeSpan span, boolean forceReload, LoadCallback callback) {
            if (callback != null) {
                callback.onResult(LoadResult.notConfigured());
            }
        }

        @Override
        public void showLeaderboards() {
        }
    };

    boolean isSupported();

    boolean isConfigured();

    void signIn();

    void signIn(Runnable onComplete);

    void submitDistanceKm(int distanceKm);

    void submitVictoryTimeMs(long durationMs);

    void loadScores(Board board, TimeSpan span, boolean forceReload, LoadCallback callback);

    void showLeaderboards();

    default void showLeaderboard(Board board) {
        showLeaderboards();
    }

}
