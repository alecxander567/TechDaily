package com.techdaily.app.ui.insights;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.techdaily.app.R;
import com.techdaily.app.databinding.FragmentBookmarkListBinding;
import com.techdaily.app.model.Bookmark;
import com.techdaily.app.viewmodel.BookmarksViewModel;

public class BookmarkListFragment extends Fragment {

    private static final String ARG_INSIGHT_ID = "insightId";

    @Nullable
    private FragmentBookmarkListBinding binding;
    private BookmarksViewModel viewModel;
    private BookmarkAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBookmarkListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(BookmarksViewModel.class);

        adapter = new BookmarkAdapter(new BookmarkAdapter.OnBookmarkActionListener() {
            @Override
            public void onBookmarkOpen(@NonNull Bookmark bookmark) {
                openInsight(bookmark);
            }

            @Override
            public void onBookmarkRemove(@NonNull Bookmark bookmark) {
                viewModel.removeBookmark(bookmark.getId());
            }
        });
        binding.bookmarkList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.bookmarkList.setAdapter(adapter);

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progress.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.errorText.setVisibility(message != null ? View.VISIBLE : View.GONE);
            binding.errorText.setText(message);
        });
        viewModel.getBookmarks().observe(getViewLifecycleOwner(), bookmarks -> {
            adapter.submitList(bookmarks);
            binding.emptyText.setVisibility(
                    bookmarks == null || bookmarks.isEmpty() ? View.VISIBLE : View.GONE);
        });

        viewModel.load();
    }

    private void openInsight(@NonNull Bookmark bookmark) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_INSIGHT_ID, bookmark.getInsight().getId());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_bookmarkListFragment_to_insightDetailFragment, arguments);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
