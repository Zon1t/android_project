package com.example.minigames.debug;

import android.os.Bundle;
import android.os.SystemClock;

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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** 비콘 신호를 실측하고 BeaconConfig 기준값을 정하기 위한 개발용 화면. */
public class BeaconTestActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private ActivityBeaconTestBinding binding;
    private BeaconScanner scanner;
    private BeaconAccessGuide guide;
    /** MAC 주소별 신호. 찾은 순서대로 보여준다. */
    private final Map<String, BeaconSignal> signals = new LinkedHashMap<>();
    /** MAC 주소별 수신 기록. 신호를 얼마나 자주 받는지 확인한다. */
    private final Map<String, Reception> receptions = new HashMap<>();

    /** 신호를 받은 횟수와 간격. */
    private static final class Reception {
        int count;
        long firstMs;
        long lastMs;
        long longestGapMs;

        void add(long nowMs) {
            if (count == 0) {
                firstMs = nowMs;
            } else {
                longestGapMs = Math.max(longestGapMs, nowMs - lastMs);
            }
            lastMs = nowMs;
            count++;
        }

        /** 평균 간격(초). 두 번 이상 받아야 알 수 있으므로 그 전에는 0. */
        double averageGapSeconds() {
            return count < 2 ? 0 : (lastMs - firstMs) / 1000.0 / (count - 1);
        }
    }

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
        receptions.clear();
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
        if (signal.hasSignal()) { // 신호가 끊겼다는 알림은 받은 횟수에 넣지 않는다.
            Reception reception = receptions.get(signal.getAddress());
            if (reception == null) {
                reception = new Reception();
                receptions.put(signal.getAddress(), reception);
            }
            reception.add(SystemClock.elapsedRealtime());
        }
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
            Reception reception = receptions.get(signal.getAddress());
            if (reception != null) {
                text.append('\n');
                text.append(getString(R.string.beacon_test_reception, reception.count,
                        reception.averageGapSeconds(), reception.longestGapMs / 1000.0));
            }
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
