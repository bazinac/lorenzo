package com.vocom.piggy.android;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.google.android.gms.games.GamesSignInClient;
import com.google.android.gms.games.LeaderboardsClient;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.vocom.Helpers.LeaderboardService;

/**
 * Google Play Games Services v2 implementation of {@link LeaderboardService}.
 * Safely guards all calls while placeholder IDs remain in res/values/games-ids.xml.
 */
public class AndroidLeaderboardService implements LeaderboardService {

    private static final String TAG = "LorenzoPlayGames";
    private static final String PLACEHOLDER_PREFIX = "REPLACE_WITH_";
    private static final int RC_LEADERBOARD_UI = 9004;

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
        if (!configured || !initialized) {
            return;
        }
        activity.runOnUiThread(() -> {
            try {
                PlayGames.getGamesSignInClient(activity).signIn()
                        .addOnFailureListener(e -> Log.w(TAG, "Play Games sign-in failed", e));
            } catch (Throwable t) {
                Log.w(TAG, "Play Games sign-in error", t);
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
