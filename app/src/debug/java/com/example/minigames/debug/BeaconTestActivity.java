package com.example.minigames.debug;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.beacon.BeaconError;
import com.example.minigames.core.beacon.BeaconId;
import com.example.minigames.core.beacon.BeaconScanner;
import com.example.minigames.core.beacon.BeaconSignal;
import com.example.minigames.core.beacon.Proximity;
import com.example.minigames.core.permission.BeaconAccessGuide;
import com.example.minigames.databinding.ActivityBeaconTestBinding;

import java.util.LinkedHashMap;
import java.util.Map;

/** 비콘 신호를 실측하고 BeaconConfig 기준값을 정하기 위한 개발용 화면. */
public class BeaconTestActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private ActivityBeaconTestBinding binding;
    private BeaconScanner scanner;
    private BeaconAccessGuide guide;
    /** MAC 주소별 신호. 찾은 순서대로 보여준다. */
    private final Map<String, BeaconSignal> signals = new LinkedHashMap<>();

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
        guide = new BeaconAccessGuide(this, this::startScan);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startScan();
    }

    private void startScan() {
        signals.clear();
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
        binding.beaconTestStatus.setText(getString(R.string.beacon_test_error, error.name()));
        guide.show(error);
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
}
