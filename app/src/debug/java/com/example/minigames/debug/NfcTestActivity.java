package com.example.minigames.debug;

import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.view.WindowManager;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.nfc.ColorBlock;
import com.example.minigames.core.nfc.NfcReader;
import com.example.minigames.core.nfc.NfcStatus;
import com.example.minigames.databinding.ActivityNfcTestBinding;

import java.util.ArrayDeque;

/**
 * NfcReader 실기기 확인용 화면. debug 빌드에만 들어간다.
 *
 * <p>확인할 것: 태그 ID가 뜨는지, 같은 태그를 떼었다 1.5초 안에 다시 찍으면 무시하는지,
 * NFC를 끄고 돌아오면 안내 창이 뜨는지.
 */
public class NfcTestActivity extends AppCompatActivity {

    private static final int MAX_LOG_LINES = 10;
    // PC의 Android Studio Logcat에서 "NfcTest"로 걸러 보면 찍은 태그 ID를 복사할 수 있다.
    private static final String LOG_TAG = "NfcTest";

    private ActivityNfcTestBinding binding;
    private NfcReader reader;
    private final ArrayDeque<String> logLines = new ArrayDeque<>();
    private int readCount = 0;
    private long startedAt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityNfcTestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // NFC는 화면이 켜져 있어야 읽힌다.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        startedAt = SystemClock.elapsedRealtime();
        reader = new NfcReader(this, this::onTagRead);

        binding.nfcTestBtnReset.setOnClickListener(v -> reader.resetDuplicateFilter());
        binding.nfcTestBtnClear.setOnClickListener(v -> clearLog());
        clearLog();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 설정에서 NFC를 켜고 돌아왔을 수 있으니 매번 상태를 다시 확인한다.
        NfcStatus status = reader.getStatus();
        binding.nfcTestStatus.setText(statusText(status));
        if (status == NfcStatus.READY) {
            reader.start(false);
        } else {
            reader.showNfcGuide();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        reader.stop();
    }

    // NfcReader가 UI 스레드에서 불러주므로 바로 화면을 바꾼다.
    private void onTagRead(String tagId) {
        readCount++;
        // 색깔 블록이면 색 이름을 같이 보여준다. 스티커가 맞는 블록에 붙었는지 확인할 수 있다.
        ColorBlock block = ColorBlock.fromTagId(tagId);
        String label = block == null ? tagId : tagId + " " + getString(block.getNameRes());
        Log.i(LOG_TAG, "tag " + label);
        double seconds = (SystemClock.elapsedRealtime() - startedAt) / 1000.0;
        logLines.addFirst(getString(R.string.nfc_test_log_line, seconds, label));
        if (logLines.size() > MAX_LOG_LINES) {
            logLines.removeLast();
        }
        binding.nfcTestLastTag.setText(label);
        showCountAndLog();
    }

    private void clearLog() {
        readCount = 0;
        logLines.clear();
        binding.nfcTestLastTag.setText(R.string.nfc_test_last_tag_empty);
        showCountAndLog();
    }

    private void showCountAndLog() {
        binding.nfcTestCount.setText(getString(R.string.nfc_test_count, readCount));
        binding.nfcTestLog.setText(TextUtils.join("\n", logLines));
    }

    private int statusText(NfcStatus status) {
        switch (status) {
            case READY:
                return R.string.nfc_test_status_ready;
            case DISABLED:
                return R.string.nfc_test_status_disabled;
            default:
                return R.string.nfc_test_status_not_supported;
        }
    }
}
