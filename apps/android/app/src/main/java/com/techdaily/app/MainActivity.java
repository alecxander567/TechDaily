package com.techdaily.app;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.techdaily.app.databinding.ActivityMainBinding;
import com.techdaily.app.di.AppContainer;
import com.techdaily.app.model.UserPreferences;
import com.techdaily.app.reminders.ReminderScheduler;

public class MainActivity extends AppCompatActivity {

    @Nullable
    private ActivityMainBinding binding;
    @Nullable
    private NavController navController;
    private boolean syncingSelection;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHost == null) {
            return;
        }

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
        });

        if (hasSession) {
            syncReminder();
        }
    }

    /** Keeps the local reminder chain in step with the account's saved preference. */
    private void syncReminder() {
        AppContainer.get().userRepository().getPreferences(result -> {
            if (!result.isSuccess() || result.getData() == null) {
                return;
            }
            UserPreferences preferences = result.getData();
            ReminderScheduler.sync(getApplicationContext(), preferences.isReminderEnabled(),
                    preferences.getReminderTime(), preferences.getTimezone());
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

    /** Signs out from any screen; the toolbar action is hidden on auth screens. */
    private void signOut() {
        AppContainer.get().authRepository().logout(result -> {
            ReminderScheduler.clear(getApplicationContext());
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
