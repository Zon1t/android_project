package com.example.minigames.core.permission;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.minigames.R;
import com.example.minigames.core.beacon.BeaconError;
import com.example.minigames.core.beacon.BeaconScanner;

/**
 * 비콘 스캔이 안 되는 이유를 안내하고, 권한 요청이나 설정 화면으로 연결한다.
 *
 * <p>사용법:
 * <pre>
 * // onCreate (권한 요청을 등록하므로 반드시 onCreate에서 만든다)
 * scanner = new BeaconScanner(this, this);
 * guide = new BeaconAccessGuide(this, scanner::start);
 * // onResume
 * scanner.start();
 * // onScanError(error)
 * guide.show(error);
 * </pre>
 *
 * <p>권한 창이나 설정 화면에서 돌아오면 onResume이 다시 불리므로 스캔도 자동으로 다시 시도된다.
 */
public final class BeaconAccessGuide {

    private final AppCompatActivity activity;
    private final Runnable retry;
    private final ActivityResultLauncher<String[]> permissionLauncher;

    /** 권한 창을 더 띄울 수 없어 앱 설정에서 직접 허용해야 하는 상태. */
    private boolean mustUseSettings;
    private AlertDialog dialog;

    /** @param retry "다시 시도"를 눌렀을 때 할 일. 보통 {@code scanner::start}를 넣는다. */
    public BeaconAccessGuide(@NonNull AppCompatActivity activity, @NonNull Runnable retry) {
        this.activity = activity;
        this.retry = retry;
        this.permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> mustUseSettings =
                        !BeaconScanner.hasPermissions(activity) && !canAskAgain());

        // 화면이 사라질 때 열린 안내 창도 닫는다.
        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                dismiss();
            }
        });
    }

    /** 오류에 맞는 안내 창을 띄운다. 이미 떠 있으면 새 안내로 바꾼다. */
    public void show(@NonNull BeaconError error) {
        dismiss();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(R.string.permission_guide_title);
        switch (error) {
            case PERMISSION_DENIED:
                buildPermissionGuide(builder);
                break;
            case BLUETOOTH_OFF:
                buildSettingsGuide(builder, R.string.permission_guide_bluetooth_off,
                        Settings.ACTION_BLUETOOTH_SETTINGS);
                break;
            case LOCATION_OFF:
                buildSettingsGuide(builder, R.string.permission_guide_location_off,
                        Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                break;
            case UNSUPPORTED:
                builder.setMessage(R.string.permission_guide_unsupported)
                        .setPositiveButton(R.string.permission_guide_ok, null);
                break;
            case SCAN_FAILED:
                builder.setMessage(R.string.permission_guide_scan_failed)
                        .setPositiveButton(R.string.permission_guide_retry, (d, which) -> retry.run())
                        .setNegativeButton(R.string.permission_guide_close, null);
                break;
        }
        dialog = builder.show();
    }

    private void buildPermissionGuide(AlertDialog.Builder builder) {
        builder.setNegativeButton(R.string.permission_guide_close, null);
        if (mustUseSettings) {
            builder.setMessage(R.string.permission_guide_denied)
                    .setPositiveButton(R.string.permission_guide_open_settings, (d, which) ->
                            openSettings(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", activity.getPackageName(), null))));
        } else {
            builder.setMessage(R.string.permission_guide_request)
                    .setPositiveButton(R.string.permission_guide_allow, (d, which) ->
                            permissionLauncher.launch(BeaconScanner.requiredPermissions()));
        }
    }

    /** 빠른 설정 창에서 켜면 onResume이 불리지 않을 수 있어 "다시 시도"를 함께 둔다. */
    private void buildSettingsGuide(AlertDialog.Builder builder, @StringRes int message,
                                    String settingsAction) {
        builder.setMessage(message)
                .setPositiveButton(R.string.permission_guide_open_settings,
                        (d, which) -> openSettings(new Intent(settingsAction)))
                .setNeutralButton(R.string.permission_guide_retry, (d, which) -> retry.run())
                .setNegativeButton(R.string.permission_guide_close, null);
    }

    private void openSettings(Intent intent) {
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            // 해당 설정 화면이 없는 기기에서는 설정 첫 화면을 연다.
            activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    /** 거부한 적은 있지만 권한 창을 다시 띄울 수 있으면 true. */
    private boolean canAskAgain() {
        for (String permission : BeaconScanner.requiredPermissions()) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                return true;
            }
        }
        return false;
    }

    private void dismiss() {
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
    }
}
