package com.vocom.piggy.android;

import java.util.ArrayList;
import java.util.List;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.badlogic.gdx.Gdx;
import com.google.android.gms.games.AnnotatedData;
import com.google.android.gms.games.GamesSignInClient;
import com.google.android.gms.games.LeaderboardsClient;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.android.gms.games.Player;
import com.google.android.gms.games.leaderboard.LeaderboardScore;
import com.google.android.gms.games.leaderboard.LeaderboardScoreBuffer;
import com.google.android.gms.games.leaderboard.LeaderboardVariant;
import com.vocom.Helpers.LeaderboardService;

/**
 * Google Play Games Services v2 implementation of {@link LeaderboardService}.
 * Supports both in-game custom LeaderboardScreen score fetching and native fallback UI.
 */
public class AndroidLeaderboardService implements LeaderboardService {

    private static final String TAG = "LorenzoPlayGames";
    private static final String PLACEHOLDER_PREFIX = "REPLACE_WITH_";
    private static final int RC_LEADERBOARD_UI = 9004;
    private static final int MAX_TOP_SCORES = 25;

    private final Activity activity;
    private final String projectId;
    private final String bestDistanceId;
    private final String fastestVictoryId;
    private final boolean configured;
    private boolean initialized = false;

    public AndroidLeaderboardService(Activity activity) {
        this.activity = activity;
        this.projectId = activity.getString(R.string.game_services_project_id).trim();
        this.bestDistanceId = activity.getString(R.string.leaderboard_best_distance).trim();
        this.fastestVictoryId = activity.getString(R.string.leaderboard_fastest_victory).trim();
        this.configured = hasValidProjectId(projectId)
                && (hasValidLeaderboardId(bestDistanceId) || hasValidLeaderboardId(fastestVictoryId));
    }

    public void initialize() {
        if (!configured) {
            Log.i(TAG, "Play Games IDs not configured yet; leaderboards running in safe stub mode.");
            return;
        }
        try {
            PlayGamesSdk.initialize(activity);
            initialized = true;
            GamesSignInClient signInClient = PlayGames.getGamesSignInClient(activity);
            signInClient.isAuthenticated().addOnCompleteListener(task -> {
                boolean authed = task.isSuccessful()
                        && task.getResult() != null
                        && task.getResult().isAuthenticated();
                Log.i(TAG, "Play Games initial auth status: " + authed);
            });
        } catch (Throwable t) {
            initialized = false;
            Log.w(TAG, "Failed to initialize Play Games SDK", t);
        }
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    @Override
    public boolean isConfigured() {
        return configured;
    }

    @Override
    public void signIn() {
        signIn(null);
    }

    @Override
    public void signIn(final Runnable onComplete) {
        if (!configured) {
            postToGdx(onComplete);
            return;
        }
        activity.runOnUiThread(() -> {
            if (!initialized) {
                initialize();
            }
            if (!initialized) {
                postToGdx(onComplete);
                return;
            }
            try {
                PlayGames.getGamesSignInClient(activity).signIn()
                        .addOnCompleteListener(task -> {
                            if (!task.isSuccessful()) {
                                Log.w(TAG, "Play Games sign-in failed", task.getException());
                            }
                            postToGdx(onComplete);
                        });
            } catch (Throwable t) {
                Log.w(TAG, "Play Games sign-in error", t);
                postToGdx(onComplete);
            }
        });
    }

    @Override
    public void submitDistanceKm(final int distanceKm) {
        if (distanceKm <= 0 || !configured || !initialized || !hasValidLeaderboardId(bestDistanceId)) {
            return;
        }
        submitScoreIfAuthenticated(bestDistanceId, distanceKm);
    }

    @Override
    public void submitVictoryTimeMs(final long durationMs) {
        if (durationMs <= 0L || !configured || !initialized || !hasValidLeaderboardId(fastestVictoryId)) {
            return;
        }
        submitScoreIfAuthenticated(fastestVictoryId, durationMs);
    }

    private void submitScoreIfAuthenticated(final String leaderboardId, final long score) {
        activity.runOnUiThread(() -> {
            try {
                PlayGames.getGamesSignInClient(activity).isAuthenticated()
                        .addOnSuccessListener(result -> {
                            if (result != null && result.isAuthenticated()) {
                                LeaderboardsClient client = PlayGames.getLeaderboardsClient(activity);
                                client.submitScore(leaderboardId, score);
                            }
                        })
                        .addOnFailureListener(e -> Log.w(TAG, "Could not verify Play Games auth for score submit", e));
            } catch (Throwable t) {
                Log.w(TAG, "Error submitting score to Play Games", t);
            }
        });
    }

    @Override
    public void loadScores(final Board board, final TimeSpan span,
                           final boolean forceReload, final LoadCallback callback) {
        if (callback == null) {
            return;
        }
        if (!configured) {
            postResult(callback, LoadResult.notConfigured());
            return;
        }
        final String leaderboardId = board == Board.FASTEST_VICTORY ? fastestVictoryId : bestDistanceId;
        if (!hasValidLeaderboardId(leaderboardId)) {
            postResult(callback, LoadResult.notConfigured());
            return;
        }
        final int variantSpan = toVariantTimeSpan(span);

        activity.runOnUiThread(() -> {
            if (!initialized) {
                initialize();
            }
            if (!initialized) {
                postResult(callback, LoadResult.error("Play Games unavailable"));
                return;
            }
            try {
                GamesSignInClient signInClient = PlayGames.getGamesSignInClient(activity);
                signInClient.isAuthenticated().addOnCompleteListener(authTask -> {
                    boolean authed = authTask.isSuccessful()
                            && authTask.getResult() != null
                            && authTask.getResult().isAuthenticated();
                    if (!authed) {
                        postResult(callback, LoadResult.notSignedIn());
                        return;
                    }
                    PlayGames.getPlayersClient(activity).getCurrentPlayerId()
                            .addOnCompleteListener(idTask -> {
                                String playerId = (idTask.isSuccessful() && idTask.getResult() != null)
                                        ? idTask.getResult()
                                        : null;
                                fetchTopAndCurrentScores(leaderboardId, variantSpan, forceReload, playerId, callback);
                            });
                });
            } catch (Throwable t) {
                Log.w(TAG, "Error checking Play Games auth for leaderboard load", t);
                postResult(callback, LoadResult.error(t.getMessage()));
            }
        });
    }

    private void fetchTopAndCurrentScores(final String leaderboardId, final int variantSpan,
                                          final boolean forceReload, final String currentPlayerId,
                                          final LoadCallback callback) {
        try {
            final LeaderboardsClient client = PlayGames.getLeaderboardsClient(activity);
            client.loadTopScores(leaderboardId, variantSpan, LeaderboardVariant.COLLECTION_PUBLIC, MAX_TOP_SCORES, forceReload)
                    .addOnCompleteListener(topTask -> {
                        if (!topTask.isSuccessful() || topTask.getResult() == null) {
                            Exception ex = topTask.getException();
                            Log.w(TAG, "Failed to load top scores", ex);
                            postResult(callback, LoadResult.error(ex != null ? ex.getMessage() : "Load failed"));
                            return;
                        }

                        final List<ScoreEntry> entries = new ArrayList<ScoreEntry>();
                        AnnotatedData<LeaderboardsClient.LeaderboardScores> data = topTask.getResult();
                        LeaderboardsClient.LeaderboardScores scoresObj = data.get();
                        if (scoresObj != null) {
                            try {
                                LeaderboardScoreBuffer buf = scoresObj.getScores();
                                if (buf != null) {
                                    int count = buf.getCount();
                                    for (int i = 0; i < count; i++) {
                                        LeaderboardScore ls = buf.get(i);
                                        if (ls == null) {
                                            continue;
                                        }
                                        Player holder = ls.getScoreHolder();
                                        boolean isMe = currentPlayerId != null
                                                && holder != null
                                                && currentPlayerId.equals(holder.getPlayerId());
                                        entries.add(toScoreEntry(ls, isMe));
                                    }
                                }
                            } finally {
                                scoresObj.release();
                            }
                        }

                        // Also fetch current player's standing (works even outside top 25)
                        client.loadCurrentPlayerLeaderboardScore(leaderboardId, variantSpan, LeaderboardVariant.COLLECTION_PUBLIC)
                                .addOnCompleteListener(meTask -> {
                                    ScoreEntry meEntry = null;
                                    if (meTask.isSuccessful() && meTask.getResult() != null) {
                                        LeaderboardScore meScore = meTask.getResult().get();
                                        if (meScore != null) {
                                            meEntry = toScoreEntry(meScore, true);
                                        }
                                    }
                                    List<ScoreEntry> finalEntries = markCurrentPlayerFallback(entries, meEntry);
                                    postResult(callback, LoadResult.ok(finalEntries, meEntry));
                                });
                    });
        } catch (Throwable t) {
            Log.w(TAG, "Error fetching leaderboard scores", t);
            postResult(callback, LoadResult.error(t.getMessage()));
        }
    }

    private static List<ScoreEntry> markCurrentPlayerFallback(List<ScoreEntry> entries, ScoreEntry meEntry) {
        if (meEntry == null) {
            return entries;
        }
        boolean anyMarked = false;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).currentPlayer) {
                anyMarked = true;
                break;
            }
        }
        if (anyMarked) {
            return entries;
        }
        List<ScoreEntry> updated = new ArrayList<ScoreEntry>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            ScoreEntry e = entries.get(i);
            boolean match = e.rank == meEntry.rank && e.rawScore == meEntry.rawScore;
            if (match) {
                updated.add(new ScoreEntry(e.rank, e.displayRank, e.playerName, e.rawScore, e.displayScore, true));
            } else {
                updated.add(e);
            }
        }
        return updated;
    }

    private static ScoreEntry toScoreEntry(LeaderboardScore ls, boolean isCurrentPlayer) {
        return new ScoreEntry(
                ls.getRank(),
                ls.getDisplayRank(),
                ls.getScoreHolderDisplayName(),
                ls.getRawScore(),
                ls.getDisplayScore(),
                isCurrentPlayer
        );
    }

    private static int toVariantTimeSpan(TimeSpan span) {
        if (span == TimeSpan.WEEKLY) {
            return LeaderboardVariant.TIME_SPAN_WEEKLY;
        }
        if (span == TimeSpan.DAILY) {
            return LeaderboardVariant.TIME_SPAN_DAILY;
        }
        return LeaderboardVariant.TIME_SPAN_ALL_TIME;
    }

    private static void postToGdx(final Runnable runnable) {
        if (runnable == null) {
            return;
        }
        if (Gdx.app != null) {
            Gdx.app.postRunnable(runnable);
        } else {
            runnable.run();
        }
    }

    private static void postResult(final LoadCallback callback, final LoadResult result) {
        if (callback == null) {
            return;
        }
        postToGdx(() -> callback.onResult(result));
    }

    @Override
    public void showLeaderboards() {
        activity.runOnUiThread(() -> {
            if (!configured) {
                Toast.makeText(activity, "Play Games leaderboards not configured yet", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!initialized) {
                initialize();
            }
            if (!initialized) {
                Toast.makeText(activity, "Leaderboards unavailable right now", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                GamesSignInClient signInClient = PlayGames.getGamesSignInClient(activity);
                signInClient.isAuthenticated().addOnCompleteListener(authTask -> {
                    boolean authed = authTask.isSuccessful()
                            && authTask.getResult() != null
                            && authTask.getResult().isAuthenticated();
                    if (authed) {
                        openAllLeaderboardsIntent();
                    } else {
                        signInClient.signIn().addOnCompleteListener(signTask -> {
                            boolean nowAuthed = signTask.isSuccessful()
                                    && signTask.getResult() != null
                                    && signTask.getResult().isAuthenticated();
                            if (nowAuthed) {
                                openAllLeaderboardsIntent();
                            } else {
                                Toast.makeText(activity, "Sign in to Play Games to view leaderboards", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });
            } catch (Throwable t) {
                Log.w(TAG, "Error opening leaderboards", t);
                Toast.makeText(activity, "Leaderboards unavailable right now", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openAllLeaderboardsIntent() {
        try {
            PlayGames.getLeaderboardsClient(activity).getAllLeaderboardsIntent()
                    .addOnSuccessListener((Intent intent) -> {
                        try {
                            activity.startActivityForResult(intent, RC_LEADERBOARD_UI);
                        } catch (Throwable t) {
                            Log.w(TAG, "Could not launch leaderboard activity", t);
                            Toast.makeText(activity, "Could not open leaderboards", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "Failed to load leaderboards intent", e);
                        Toast.makeText(activity, "Could not load leaderboards", Toast.LENGTH_SHORT).show();
                    });
        } catch (Throwable t) {
            Log.w(TAG, "Error requesting leaderboards intent", t);
            Toast.makeText(activity, "Could not open leaderboards", Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean hasValidProjectId(String value) {
        return value != null && !value.isEmpty() && value.matches("[0-9]+") && !value.matches("0+");
    }

    private static boolean hasValidLeaderboardId(String value) {
        return value != null && !value.isEmpty() && !value.startsWith(PLACEHOLDER_PREFIX);
    }

}
