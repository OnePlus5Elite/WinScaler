package com.winlator.cmod;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.PreloaderDialog;
import com.winlator.cmod.ui.UiStrings;

import java.io.File;
import java.util.concurrent.Executors;

public class OptiScalerUi {

    public static void showInstallDialog(Fragment fragment, Shortcut shortcut) {
        Context context = fragment.getContext();
        if (context == null) return;

        OptiScalerManager.GameTarget target = OptiScalerManager.resolveTarget(shortcut);
        if (target == null) {
            Toast.makeText(context, R.string.l_os_no_exe, Toast.LENGTH_LONG).show();
            return;
        }
        File folder = target.getFolder();
        if (folder == null || !folder.isDirectory()) {
            Toast.makeText(context, R.string.l_os_no_folder, Toast.LENGTH_LONG).show();
            return;
        }

        if (OptiScalerManager.isInstalled(folder)) {
            new AlertDialog.Builder(context)
                    .setTitle(R.string.l_os_install_title)
                    .setMessage(R.string.l_os_already_installed)
                    .setPositiveButton(R.string.l_os_reinstall, (d, w) -> showModeDialog(fragment, shortcut, folder, true))
                    .setNegativeButton(R.string.l_os_remove, (d, w) -> doRemove(context, folder))
                    .setNeutralButton(R.string.l_qm_cancel, null)
                    .show();
        } else {
            showModeDialog(fragment, shortcut, folder, false);
        }
    }

    private static void showModeDialog(Fragment fragment, Shortcut shortcut, File folder, boolean reinstall) {
        Context context = fragment.getContext();
        if (context == null) return;
        String msg = context.getString(R.string.l_os_install_mode, shortcut.name);
        new AlertDialog.Builder(context)
                .setTitle(R.string.l_os_install_title)
                .setMessage(msg)
                .setPositiveButton(R.string.l_os_mode_auto, (d, w) -> doAutoInstall(fragment, folder, reinstall))
                .setNegativeButton(R.string.l_os_mode_manual, (d, w) -> showManualDialog(fragment, folder))
                .setNeutralButton(R.string.l_qm_cancel, null)
                .show();
    }

    private static void doRemove(Context context, File folder) {
        boolean ok = OptiScalerManager.remove(folder);
        Toast.makeText(context, ok ? R.string.l_os_remove_done : R.string.l_os_remove_failed, Toast.LENGTH_SHORT).show();
    }

    private static void doAutoInstall(Fragment fragment, File folder, boolean reinstall) {
        Context context = fragment.getContext();
        if (context == null) return;
        Uri pkg = OptiScalerManager.getPackageUri(context);
        if (pkg == null) {
            Toast.makeText(context, R.string.l_os_no_archive, Toast.LENGTH_LONG).show();
            return;
        }
        PreloaderDialog preloader = new PreloaderDialog(fragment.requireActivity());
        preloader.show(R.string.l_os_installing);
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (reinstall) OptiScalerManager.remove(folder);
                OptiScalerManager.installAuto(context, folder);
                if (!fragment.isAdded()) return;
                fragment.requireActivity().runOnUiThread(() -> {
                    preloader.close();
                    String shown = OptiScalerManager.displayFolder(context, folder);
                    String loader = OptiScalerManager.getInstalledLoader(folder);
                    String message = context.getString(R.string.l_os_installed, shown);
                    if (loader != null) {
                        message += "\n" + context.getString(R.string.l_os_loader, loader);
                    }
                    new AlertDialog.Builder(context)
                            .setTitle(R.string.l_os_install_title)
                            .setMessage(message)
                            .setPositiveButton(R.string.l_os_done, null)
                            .show();
                });
            } catch (Throwable e) {
                if (!fragment.isAdded()) return;
                fragment.requireActivity().runOnUiThread(() -> {
                    preloader.close();
                    String msg;
                    if (e instanceof IllegalStateException && "NO_PACKAGE".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_no_archive);
                    } else if (e instanceof IllegalArgumentException && "BAD_ARCHIVE".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_bad_archive);
                    } else if (e instanceof IllegalStateException && "NO_7Z".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_bad_archive);
                    } else if (e instanceof IllegalStateException && "MISSING_DLL".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_missing_dll);
                    } else if (e instanceof IllegalStateException && "NO_FREE_DLL".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_no_free_dll);
                    } else if (e instanceof IllegalStateException && "RENAME_FAILED".equals(e.getMessage())) {
                        msg = context.getString(R.string.l_os_rename_failed);
                    } else {
                        msg = context.getString(R.string.l_os_install_failed, e != null ? String.valueOf(e.getMessage()) : "");
                    }
                    new AlertDialog.Builder(context)
                            .setTitle(R.string.l_os_install_title)
                            .setMessage(msg)
                            .setPositiveButton(R.string.l_qm_cancel, null)
                            .show();
                });
            }
        });
    }

    private static void showManualDialog(Fragment fragment, File folder) {
        Context context = fragment.getContext();
        if (context == null) return;
        String shown = OptiScalerManager.displayFolder(context, folder);
        new AlertDialog.Builder(context)
                .setTitle(R.string.l_os_manual_title)
                .setMessage(context.getString(R.string.l_os_manual_msg, shown))
                .setPositiveButton(R.string.l_os_open_folder, (d, w) -> openFolder(fragment, folder))
                .setNegativeButton(R.string.l_os_done, null)
                .show();
    }

    private static void openFolder(Fragment fragment, File folder) {
        if (!(fragment.getActivity() instanceof MainActivity)) return;
        MainActivity activity = (MainActivity) fragment.getActivity();
        // Open file manager at the game folder (best effort)
        try {
            FileManagerFragment fm = new FileManagerFragment();
            android.os.Bundle args = new android.os.Bundle();
            args.putString("start_path", folder.getAbsolutePath());
            // drive root: try to infer from path; for /storage/emulated/0 use it
            File ext = android.os.Environment.getExternalStorageDirectory();
            if (folder.getAbsolutePath().startsWith(ext.getAbsolutePath())) {
                args.putString("drive_root", ext.getAbsolutePath());
            } else {
                args.putString("drive_root", folder.getAbsolutePath());
            }
            fm.setArguments(args);
            activity.getSupportFragmentManager().beginTransaction()
                    .setCustomAnimations(R.anim.push_enter, R.anim.push_exit, R.anim.pop_enter, R.anim.pop_exit)
                    .addToBackStack(null)
                    .replace(R.id.FLFragmentContainer, fm)
                    .commit();
        } catch (Exception e) {
            Toast.makeText(activity, folder.getAbsolutePath(), Toast.LENGTH_LONG).show();
        }
    }
}
