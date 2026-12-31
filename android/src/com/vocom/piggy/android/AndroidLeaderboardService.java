package com.vocom.piggy.android;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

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
    private final Object pendingLock = new Object();
    private boolean initialized = false;
    private int pendingDistanceKm = 0;
    private long pendingVictoryTimeMs = 0L;
    private volatile boolean needsFreshLoad = false;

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
                if (authed) {
                    flushPendingScores(null);
                }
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
                            boolean authed = task.isSuccessful()
                                    && task.getResult() != null
                                    && task.getResult().isAuthenticated();
                            if (!task.isSuccessful()) {
                                Log.w(TAG, "Play Games sign-in failed", task.getException());
                            }
                            if (authed) {
                                flushPendingScores(onComplete);
                            } else {
                                postToGdx(onComplete);
                            }
                        });
            } catch (Throwable t) {
                Log.w(TAG, "Play Games sign-in error", t);
                postToGdx(onComplete);
            }
        });
    }

    @Override
    public void submitDistanceKm(final int distanceKm) {
        if (distanceKm <= 0 || !configured || !hasValidLeaderboardId(bestDistanceId)) {
            return;
        }
        synchronized (pendingLock) {
            if (distanceKm > pendingDistanceKm) {
                pendingDistanceKm = distanceKm;
            }
        }
        needsFreshLoad = true;
        if (!initialized) {
            return;
        }
        submitScoreIfAuthenticated(bestDistanceId, distanceKm, true, null);
    }

    @Override
    public void submitVictoryTimeMs(final long durationMs) {
        if (durationMs <= 0L || !configured || !hasValidLeaderboardId(fastestVictoryId)) {
            return;
        }
        synchronized (pendingLock) {
            if (pendingVictoryTimeMs <= 0L || durationMs < pendingVictoryTimeMs) {
                pendingVictoryTimeMs = durationMs;
            }
        }
        needsFreshLoad = true;
        if (!initialized) {
            return;
        }
        submitScoreIfAuthenticated(fastestVictoryId, durationMs, false, null);
    }

    private void flushPendingScores(final Runnable onComplete) {
        final int dist;
        final long victoryMs;
        synchronized (pendingLock) {
            dist = hasValidLeaderboardId(bestDistanceId) ? pendingDistanceKm : 0;
            victoryMs = hasValidLeaderboardId(fastestVictoryId) ? pendingVictoryTimeMs : 0L;
        }
        int total = (dist > 0 ? 1 : 0) + (victoryMs > 0L ? 1 : 0);
        if (total == 0) {
            postToGdx(onComplete);
            return;
        }
        final AtomicInteger remaining = new AtomicInteger(total);
        Runnable doneOne = () -> {
            if (remaining.decrementAndGet() == 0) {
                postToGdx(onComplete);
            }
        };
        if (dist > 0) {
            submitScoreIfAuthenticated(bestDistanceId, dist, true, doneOne);
        }
        if (victoryMs > 0L) {
            submitScoreIfAuthenticated(fastestVictoryId, victoryMs, false, doneOne);
        }
    }

    private void submitScoreIfAuthenticated(final String leaderboardId, final long score,
                                            final boolean isDistance, final Runnable onDone) {
        activity.runOnUiThread(() -> {
            try {
                PlayGames.getGamesSignInClient(activity).isAuthenticated()
                        .addOnSuccessListener(result -> {
                            if (result == null || !result.isAuthenticated()) {
                                if (onDone != null) {
                                    onDone.run();
                                }
                                return;
                            }
                            LeaderboardsClient client = PlayGames.getLeaderboardsClient(activity);
                            client.submitScoreImmediate(leaderboardId, score)
                                    .addOnSuccessListener(data -> {
                                        Log.i(TAG, "Submitted score " + score + " to " + leaderboardId);
                                        clearPendingIfSatisfied(score, isDistance);
                                        needsFreshLoad = true;
                                    })
                                    .addOnFailureListener(e ->
                                            Log.w(TAG, "submitScoreImmediate failed for " + leaderboardId + " score=" + score, e))
                                    .addOnCompleteListener(t -> {
                                        if (onDone != null) {
                                            onDone.run();
                                        }
                                    });
                        })
                        .addOnFailureListener(e -> {
                            Log.w(TAG, "Could not verify Play Games auth for score submit", e);
                            if (onDone != null) {
                                onDone.run();
                            }
                        });
            } catch (Throwable t) {
                Log.w(TAG, "Error submitting score to Play Games", t);
                if (onDone != null) {
                    onDone.run();
                }
            }
        });
    }

    private void clearPendingIfSatisfied(long submittedScore, boolean isDistance) {
        synchronized (pendingLock) {
            if (isDistance) {
                if (pendingDistanceKm <= submittedScore) {
                    pendingDistanceKm = 0;
                }
            } else {
                if (pendingVictoryTimeMs > 0L && pendingVictoryTimeMs >= submittedScore) {
                    pendingVictoryTimeMs = 0L;
                }
            }
        }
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
        final boolean effectiveForceReload = forceReload || needsFreshLoad;
        needsFreshLoad = false;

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
                                fetchTopAndCurrentScores(leaderboardId, variantSpan, effectiveForceReload, playerId, callback);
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
                        ScoreEntry matchedMeInTop = null;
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
                                        ScoreEntry entry = toScoreEntry(ls, isMe);
                                        entries.add(entry);
                                        if (isMe && matchedMeInTop == null) {
                                            matchedMeInTop = entry;
                                        }
                                    }
                                }
                            } finally {
                                scoresObj.release();
                            }
                        }

                        // Skip redundant second API call when current player is already in top scores
                        if (matchedMeInTop != null) {
                            postResult(callback, LoadResult.ok(entries, matchedMeInTop));
                            return;
                        }

                        // Fallback for players outside top 25 using loadPlayerCenteredScores (more reliable than loadCurrentPlayerLeaderboardScore)
                        client.loadPlayerCenteredScores(leaderboardId, variantSpan, LeaderboardVariant.COLLECTION_PUBLIC, 1, forceReload)
                                .addOnCompleteListener(meTask -> {
                                    ScoreEntry meEntry = null;
                                    if (!meTask.isSuccessful()) {
                                        Log.w(TAG, "Failed to load player-centered score", meTask.getException());
                                    } else if (meTask.getResult() != null) {
                                        LeaderboardsClient.LeaderboardScores meScores = meTask.getResult().get();
                                        if (meScores != null) {
                                            try {
                                                LeaderboardScoreBuffer buf = meScores.getScores();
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
                                                        if (isMe || (currentPlayerId == null && count == 1)) {
                                                            meEntry = toScoreEntry(ls, true);
                                                            break;
                                                        }
                                                    }
                                                }
                                            } finally {
                                                meScores.release();
                                            }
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
        showLeaderboardInternal(null);
    }

    @Override
    public void showLeaderboard(final Board board) {
        showLeaderboardInternal(board);
    }

    private void showLeaderboardInternal(final Board board) {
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
                        openLeaderboardOrAllIntent(board);
                    } else {
                        signInClient.signIn().addOnCompleteListener(signTask -> {
                            boolean nowAuthed = signTask.isSuccessful()
                                    && signTask.getResult() != null
                                    && signTask.getResult().isAuthenticated();
                            if (nowAuthed) {
                                openLeaderboardOrAllIntent(board);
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

    private void openLeaderboardOrAllIntent(final Board board) {
        if (board == null) {
            openAllLeaderboardsIntent();
            return;
        }
        final String leaderboardId = board == Board.FASTEST_VICTORY ? fastestVictoryId : bestDistanceId;
        if (!hasValidLeaderboardId(leaderboardId)) {
            openAllLeaderboardsIntent();
            return;
        }
        try {
            PlayGames.getLeaderboardsClient(activity).getLeaderboardIntent(leaderboardId)
                    .addOnSuccessListener((Intent intent) -> {
                        try {
                            activity.startActivityForResult(intent, RC_LEADERBOARD_UI);
                        } catch (Throwable t) {
                            Log.w(TAG, "Could not launch leaderboard activity for " + leaderboardId, t);
                            openAllLeaderboardsIntent();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "Failed to load leaderboard intent for " + leaderboardId, e);
                        openAllLeaderboardsIntent();
                    });
        } catch (Throwable t) {
            Log.w(TAG, "Error requesting leaderboard intent for " + leaderboardId, t);
            openAllLeaderboardsIntent();
        }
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
