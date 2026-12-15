package com.example.minigames.debug;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.beacon.BeaconError;
import com.example.minigames.core.beacon.BeaconId;
import com.example.minigames.core.beacon.BeaconScanner;
import com.example.minigames.core.beacon.BeaconSignal;
import com.example.minigames.core.beacon.Proximity;
import com.example.minigames.databinding.ActivityBeaconTestBinding;

import java.util.LinkedHashMap;
import java.util.Map;

/** 비콘 신호를 실측하고 BeaconConfig 기준값을 정하기 위한 개발용 화면. */
public class BeaconTestActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private ActivityBeaconTestBinding binding;
    private BeaconScanner scanner;
    /** MAC 주소별 신호. 찾은 순서대로 보여준다. */
    private final Map<String, BeaconSignal> signals = new LinkedHashMap<>();

    // 결과 처리 뒤 onResume이 다시 불리면서 스캔을 시작한다.
    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (!BeaconScanner.hasPermissions(this) && !canAskAgain()) {
                    showSettingsButton();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBeaconTestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        scanner = new BeaconScanner(this, this);
        binding.beaconTestPermission.setOnClickListener(
                view -> permissionLauncher.launch(BeaconScanner.requiredPermissions()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        signals.clear();
        binding.beaconTestPermission.setVisibility(View.GONE);
        showSignals();
        scanner.start();
    }

    @Override
    protected void onPause() {
        scanner.stop();
        super.onPause();
    }

    @Override
    public void onBeaconChanged(@NonNull BeaconSignal signal) {
        signals.put(signal.getAddress(), signal);
        showSignals();
    }

    @Override
    public void onScanError(@NonNull BeaconError error) {
        binding.beaconTestStatus.setText(errorText(error));
        if (error == BeaconError.PERMISSION_DENIED) {
            binding.beaconTestPermission.setVisibility(View.VISIBLE);
        }
    }

    private void showSignals() {
        binding.beaconTestStatus.setText(
                getString(R.string.beacon_test_scanning, signals.size()));
        StringBuilder text = new StringBuilder();
        for (BeaconSignal signal : signals.values()) {
            BeaconId id = signal.getId();
            text.append(getString(R.string.beacon_test_item,
                    signal.getAddress(), id.getMajor(), id.getMinor(),
                    signal.getAverageRssi(), signal.getLastRssi(),
                    getString(proximityText(signal.getProximity()))));
            text.append("\n\n");
        }
        binding.beaconTestList.setText(text);
    }

    private boolean canAskAgain() {
        for (String permission : BeaconScanner.requiredPermissions()) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
                return true;
            }
        }
        return false;
    }

    /** 다시 물을 수 없게 거부된 경우, 앱 설정에서 직접 허용하게 한다. */
    private void showSettingsButton() {
        binding.beaconTestPermission.setText(R.string.beacon_test_settings);
        binding.beaconTestPermission.setOnClickListener(view -> startActivity(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null))));
    }

    private static int proximityText(Proximity proximity) {
        switch (proximity) {
            case VERY_NEAR:
                return R.string.beacon_test_very_near;
            case NEAR:
                return R.string.beacon_test_near;
            case FAR:
                return R.string.beacon_test_far;
            default:
                return R.string.beacon_test_no_signal;
        }
    }

    private static int errorText(BeaconError error) {
        switch (error) {
            case UNSUPPORTED:
                return R.string.beacon_test_error_unsupported;
            case PERMISSION_DENIED:
                return R.string.beacon_test_error_permission;
            case BLUETOOTH_OFF:
                return R.string.beacon_test_error_bluetooth;
            case LOCATION_OFF:
                return R.string.beacon_test_error_location;
            default:
                return R.string.beacon_test_error_scan;
        }
    }
}
