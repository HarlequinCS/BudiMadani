package com.example.budimadani;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.budimadani.databinding.FragmentAboutBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AboutFragment extends Fragment {

    private static final String GITHUB_REPO = "https://github.com/HarlequinCS/BudiMadani";

    private FragmentAboutBinding binding;
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAboutBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView headerTitle = view.findViewById(R.id.header_title);
        TextView headerSubtitle = view.findViewById(R.id.header_subtitle);
        if (headerTitle != null) {
            headerTitle.setText(R.string.about_title);
        }
        if (headerSubtitle != null) {
            headerSubtitle.setText(R.string.about_page_subtitle);
        }

        bindAccountCard();

        View.OnClickListener openRepo = v -> openGitHubRepo();
        binding.githubLinkRow.setOnClickListener(openRepo);
        binding.textGithubUrl.setOnClickListener(openRepo);

        binding.btnSignOut.setOnClickListener(v -> confirmSignOut());
    }

    private void bindAccountCard() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            binding.accountCard.setVisibility(View.GONE);
            return;
        }

        binding.accountCard.setVisibility(View.VISIBLE);

        String displayName = user.getDisplayName();
        if (displayName == null || displayName.isBlank()) {
            displayName = user.getEmail() != null ? user.getEmail() : getString(R.string.app_name);
        }
        binding.textAccountName.setText(displayName);

        String email = user.getEmail();
        binding.textAccountEmail.setText(email != null ? email : "");

        Uri photoUri = user.getPhotoUrl();
        if (photoUri != null) {
            loadProfilePhoto(photoUri.toString());
        }
    }

    private void loadProfilePhoto(@NonNull String url) {
        imageExecutor.execute(() -> {
            try (InputStream stream = new URL(url).openStream()) {
                Bitmap bitmap = BitmapFactory.decodeStream(stream);
                if (bitmap != null && isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            binding.imageAccount.setImageBitmap(bitmap));
                }
            } catch (Exception ignored) {
                // Keep default avatar on failure.
            }
        });
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.account_sign_out_confirm)
                .setMessage(R.string.account_sign_out_message)
                .setNegativeButton(R.string.account_sign_out_negative, null)
                .setPositiveButton(R.string.account_sign_out_positive, (dialog, which) ->
                        AuthNavigation.signOutAndOpenLogin(requireContext()))
                .show();
    }

    private void openGitHubRepo() {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        imageExecutor.shutdownNow();
        super.onDestroy();
    }
}
