package com.techdaily.app;

import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.badge.BadgeDrawable;
import com.techdaily.app.data.remote.ServerWakeManager;
import com.techdaily.app.databinding.ActivityMainBinding;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.viewmodel.DailyBadgesViewModel;

public class MainActivity extends AppCompatActivity {

    @Nullable
    private ActivityMainBinding binding;
    @Nullable
    private NavController navController;
    @Nullable
    private DailyBadgesViewModel badgesViewModel;
    private boolean syncingSelection;
    private boolean navigationReady;
    private boolean wakeVisible;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        badgesViewModel = new ViewModelProvider(this).get(DailyBadgesViewModel.class);
        badgesViewModel.getChallengePending().observe(this, pending ->
                setNavBadge(R.id.nav_challenges, Boolean.TRUE.equals(pending)));
        badgesViewModel.getInsightPending().observe(this, pending ->
                setNavBadge(R.id.nav_insights, Boolean.TRUE.equals(pending)));

        binding.wakeRetry.setOnClickListener(clicked -> {
            wakeVisible = false;
            beginWake();
        });

        // A cold backend is shown as a loading screen before the first screen.
        if (ServerWakeManager.needsWake()) {
            beginWake();
        } else {
            setUpNavigation();
        }
    }

    /** Shows the wake overlay and blocks the UI until the backend answers. */
    private void beginWake() {
        if (binding == null || wakeVisible) {
            return;
        }
        wakeVisible = true;
        binding.wakeOverlay.setVisibility(View.VISIBLE);
        binding.wakeProgress.setVisibility(View.VISIBLE);
        binding.wakeRetry.setVisibility(View.GONE);
        binding.wakeMessage.setText(R.string.wake_message);

        ServerWakeManager.wake(new ServerWakeManager.Callback() {
            @Override
            public void onAwake() {
                if (binding == null) {
                    return;
                }
                wakeVisible = false;
                binding.wakeOverlay.setVisibility(View.GONE);
                setUpNavigation();
                refreshBadges();
            }

            @Override
            public void onFailed() {
                if (binding == null) {
                    return;
                }
                binding.wakeProgress.setVisibility(View.GONE);
                binding.wakeRetry.setVisibility(View.VISIBLE);
                binding.wakeMessage.setText(R.string.wake_failed);
            }
        });
    }

    /**
     * Consumes the first touch after an idle period: that gesture wakes the
     * backend and shows the loading screen instead of acting on a sleeping API.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                && !wakeVisible
                && ServerWakeManager.needsWake()) {
            beginWake();
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!navigationReady || wakeVisible) {
            return;
        }
        // Coming back to a long-idle app also needs the backend awake first.
        if (ServerWakeManager.needsWake()) {
            beginWake();
        } else {
            refreshBadges();
        }
    }

    /** Builds the navigation graph once, after the backend is reachable. */
    private void setUpNavigation() {
        if (navigationReady || binding == null) {
            return;
        }

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHost == null) {
            return;
        }
        navigationReady = true;

        navController = navHost.getNavController();
        NavGraph graph = navController.getNavInflater().inflate(R.navigation.nav_graph);
        boolean hasSession = AppContainer.get().tokenStorage().hasSession();
        graph.setStartDestination(hasSession ? R.id.homeFragment : R.id.loginFragment);
        navController.setGraph(graph);

        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (syncingSelection) {
                return true;
            }
            return onFooterItemSelected(item.getItemId());
        });

        binding.signOutButton.setOnClickListener(clicked -> signOut());

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isAuth = destination.getId() == R.id.loginFragment
                    || destination.getId() == R.id.registerFragment;
            binding.toolbar.setVisibility(isAuth ? View.GONE : View.VISIBLE);
            binding.bottomNav.setVisibility(isAuth ? View.GONE : View.VISIBLE);
            syncFooterSelection(destination.getId());
            if (!isAuth) {
                // Completion changes while navigating, so refresh the dots here too.
                refreshBadges();
            }
        });
    }

    private boolean onFooterItemSelected(int menuId) {
        if (navController == null) {
            return false;
        }

        if (menuId == R.id.nav_home) {
            navController.popBackStack(R.id.homeFragment, false);
            return true;
        }

        int destination = destinationFor(menuId);
        if (destination == 0) {
            return false;
        }
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == destination) {
            return true;
        }

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.homeFragment, false)
                .setLaunchSingleTop(true)
                .build();
        navController.navigate(destination, null, options);
        return true;
    }

    /** Refreshes the footer dots for today's incomplete challenge and insight. */
    private void refreshBadges() {
        if (badgesViewModel == null) {
            return;
        }
        if (AppContainer.get().tokenStorage().hasSession()) {
            badgesViewModel.refresh();
        } else {
            badgesViewModel.clear();
        }
    }

    private void setNavBadge(int menuItemId, boolean visible) {
        if (binding == null) {
            return;
        }
        if (!visible) {
            binding.bottomNav.removeBadge(menuItemId);
            return;
        }
        BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(menuItemId);
        badge.setVisible(true);
    }

    /** Signs out from any screen; the toolbar action is hidden on auth screens. */
    private void signOut() {
        AppContainer.get().authRepository().logout(result -> {
            if (badgesViewModel != null) {
                badgesViewModel.clear();
            }
            if (navController == null) {
                return;
            }
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build();
            navController.navigate(R.id.loginFragment, null, options);
        });
    }

    private int destinationFor(int menuId) {
        if (menuId == R.id.nav_challenges) {
            return R.id.challengeListFragment;
        }
        if (menuId == R.id.nav_insights) {
            return R.id.insightListFragment;
        }
        if (menuId == R.id.nav_attempts) {
            return R.id.attemptHistoryFragment;
        }
        if (menuId == R.id.nav_profile) {
            return R.id.profileFragment;
        }
        return 0;
    }

    private void syncFooterSelection(int destinationId) {
        int menuId;
        if (destinationId == R.id.homeFragment) {
            menuId = R.id.nav_home;
        } else if (destinationId == R.id.challengeListFragment
                || destinationId == R.id.challengeDetailFragment) {
            menuId = R.id.nav_challenges;
        } else if (destinationId == R.id.insightListFragment
                || destinationId == R.id.insightDetailFragment
                || destinationId == R.id.bookmarkListFragment) {
            menuId = R.id.nav_insights;
        } else if (destinationId == R.id.attemptHistoryFragment) {
            menuId = R.id.nav_attempts;
        } else if (destinationId == R.id.profileFragment) {
            menuId = R.id.nav_profile;
        } else {
            return;
        }

        if (binding == null || binding.bottomNav.getSelectedItemId() == menuId) {
            return;
        }
        syncingSelection = true;
        binding.bottomNav.setSelectedItemId(menuId);
        syncingSelection = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
        navController = null;
    }
}
