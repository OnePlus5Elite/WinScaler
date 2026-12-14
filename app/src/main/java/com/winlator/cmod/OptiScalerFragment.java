package com.winlator.cmod;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.winlator.cmod.ui.optiscaler.OptiScalerComposeHost;

public class OptiScalerFragment extends Fragment {
    private OptiScalerComposeHost host;
    private final ActivityResultLauncher<String[]> pickArchive = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::onArchivePicked);

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setTitle();
        refreshPackage();
    }

    @Override
    public void onResume() {
        super.onResume();
        setTitle();
        refreshPackage();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        host = new OptiScalerComposeHost(requireContext(), this::openRelease, this::pickArchiveFile);
        return host.createView();
    }

    @Override
    public void onDestroyView() {
        host = null;
        super.onDestroyView();
    }

    private void setTitle() {
        if (getActivity() instanceof AppCompatActivity) {
            androidx.appcompat.app.ActionBar actionBar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) actionBar.setTitle(R.string.l_os_title);
        }
    }

    private void openRelease() {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(OptiScalerManager.RELEASE_URL)));
    }

    private void pickArchiveFile() {
        pickArchive.launch(new String[]{"application/zip", "application/x-7z-compressed", "application/octet-stream", "*/*"});
    }

    private void refreshPackage() {
        if (host == null) return;
        host.submitPackage(OptiScalerManager.getPackageName(requireContext()));
    }

    private void onArchivePicked(Uri uri) {
        if (uri == null) return;
        String name = queryName(uri);
        if (name == null || name.isEmpty()) name = uri.getLastPathSegment();
        if (name == null) name = "OptiScaler.zip";
        final String displayName = name;
        Toast.makeText(getContext(), getString(R.string.l_os_installing), Toast.LENGTH_SHORT).show();
        final android.content.Context appContext = requireContext().getApplicationContext();
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            try (java.io.InputStream input = appContext.getContentResolver().openInputStream(uri)) {
                if (input == null) throw new java.io.IOException("BAD_ARCHIVE");
                OptiScalerVersions.INSTANCE.importArchive(appContext, displayName, input);
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (host != null) host.refresh();
                    Toast.makeText(getContext(), getString(R.string.l_os_package, displayName), Toast.LENGTH_SHORT).show();
                });
            } catch (Throwable e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> Toast.makeText(
                        getContext(), getString(R.string.l_os_bad_archive), Toast.LENGTH_LONG).show());
            }
        });
    }

    private String queryName(Uri uri) {
        try (android.database.Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return cursor.getString(idx);
            }
        } catch (Exception ignored) {}
        String last = uri.getLastPathSegment();
        return last != null ? last : "OptiScaler.zip";
    }
}
