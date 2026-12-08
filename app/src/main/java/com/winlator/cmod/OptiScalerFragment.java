package com.winlator.cmod;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.winlator.cmod.ui.UiStrings;

public class OptiScalerFragment extends Fragment {
    private TextView tvPackage;
    private final ActivityResultLauncher<String[]> pickArchive = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), this::onArchivePicked);

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() instanceof AppCompatActivity && ((AppCompatActivity) getActivity()).getSupportActionBar() != null) {
            ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(R.string.l_os_title);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.optiscaler_fragment, container, false);
        applyLandscapeRailInset(v);
        tvPackage = v.findViewById(R.id.TVOptiPackage);
        Button btDownload = v.findViewById(R.id.BTOptiDownload);
        Button btPick = v.findViewById(R.id.BTPickOptiPackage);
        TextView tvHowto = v.findViewById(R.id.TVOptiHowto);

        btDownload.setOnClickListener(view -> {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(OptiScalerManager.RELEASE_URL));
            startActivity(i);
        });
        btPick.setOnClickListener(view -> pickArchive.launch(new String[]{"application/zip", "application/x-7z-compressed", "application/octet-stream", "*/*"}));
        tvHowto.setText(UiStrings.get(R.string.l_os_howto));
        refreshPackage();
        return v;
    }

    /** Landscape with Liquid Glass: the rail floats over the screen, keep the cards clear of it. */
    private void applyLandscapeRailInset(View root) {
        if (getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE) return;
        if (!com.winlator.cmod.ui.glass.GlassPrefs.INSTANCE.isEnabled(requireContext())) return;
        View content = root.findViewById(R.id.OptiScrollContent);
        if (content == null) return;
        int rail = getResources().getDimensionPixelSize(R.dimen.landscape_navigation_width);
        int extra = rail + Math.round(8 * getResources().getDisplayMetrics().density);
        content.setPaddingRelative(content.getPaddingStart(), content.getPaddingTop(),
                content.getPaddingEnd() + extra, content.getPaddingBottom());
    }

    private void refreshPackage() {
        if (tvPackage == null) return;
        String name = OptiScalerManager.getPackageName(requireContext());
        if (name != null && !name.isEmpty()) {
            tvPackage.setText(getString(R.string.l_os_package, name));
        } else {
            tvPackage.setText(R.string.l_os_no_package);
        }
    }

    private void onArchivePicked(Uri uri) {
        if (uri == null) return;
        String name = queryName(uri);
        if (name == null || name.isEmpty()) name = uri.getLastPathSegment();
        if (name == null) name = "OptiScaler.zip";
        OptiScalerManager.savePackage(requireContext(), uri, name);
        refreshPackage();
        Toast.makeText(getContext(), getString(R.string.l_os_package, name), Toast.LENGTH_SHORT).show();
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
