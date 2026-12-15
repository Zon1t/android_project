package com.example.minigames.game.curling;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.beacon.BeaconError;
import com.example.minigames.core.beacon.BeaconScanner;
import com.example.minigames.core.beacon.BeaconSignal;
import com.example.minigames.core.permission.BeaconAccessGuide;
import com.example.minigames.databinding.ActivityCurlingBinding;
import com.google.android.material.chip.Chip;

/**
 * 컬링 화면. 휴대폰을 스톤으로 던지고 과녁(비콘) 신호가 가장 센 사람이 이긴다.
 *
 * <p>진행: 준비(SETUP) → 차례마다 READY → THROWING → MEASURING → MEASURED → 순위(RESULT)
 */
public class CurlingActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private enum Phase {
        /** 참가자 이름을 등록하는 중 */
        SETUP,
        /** 던지기 버튼을 기다리는 중 */
        READY,
        /** 스톤을 던지고 멈추기를 기다리는 중 */
        THROWING,
        /** 멈춘 스톤에서 신호를 재는 중 */
        MEASURING,
        /** 측정이 끝나 기록 등록을 기다리는 중 */
        MEASURED,
        /** 순위 발표 */
        RESULT
    }

    private static final String TAG = "Curling";
    private static final long TICK_MS = 200;
    private static final int BEEP_VOLUME = 100;
    private static final int BEEP_MS = 500;

    private ActivityCurlingBinding binding;
    private BeaconScanner scanner;
    private BeaconAccessGuide guide;
    private OnBackPressedCallback quitGuard;

    private final PlayerNames players = new PlayerNames();

    private Phase phase = Phase.SETUP;
    private CurlingGame game;
    private ThrowMeasurement measurement;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCurlingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        scanner = new BeaconScanner(this, this);
        guide = new BeaconAccessGuide(this, scanner::start);

        binding.curlingBtnAddPlayer.setOnClickListener(view -> addPlayer());
        binding.curlingInputName.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            addPlayer();
            return true; // 키보드를 열어 둬서 이름을 이어서 입력할 수 있게 한다.
        });
        binding.curlingBtnStart.setOnClickListener(view -> startGame());
        binding.curlingBtnThrow.setOnClickListener(view -> startThrow());
        binding.curlingBtnRegister.setOnClickListener(view -> registerRecord());
        binding.curlingBtnAgain.setOnClickListener(view -> startGame());
        binding.curlingBtnSetup.setOnClickListener(view -> showSetup());

        // 게임 중에 스톤을 만지다 뒤로 가기가 눌려도 기록이 사라지지 않게 한다.
        quitGuard = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                confirmQuit();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, quitGuard);

        showSetup();
        showTarget(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        scanner.start();
    }

    @Override
    protected void onPause() {
        scanner.stop();
        showTarget(false);
        cancelThrow();
        super.onPause();
    }

    // ---------- 비콘 ----------

    @Override
    public void onBeaconChanged(@NonNull BeaconSignal signal) {
        if (!signal.getAddress().equals(CurlingConfig.TARGET_ADDRESS)) {
            return; // 과녁이 아닌 비콘은 무시한다.
        }
        showTarget(signal.hasSignal());
        if (phase == Phase.MEASURING && signal.hasSignal()) {
            // 던지는 동안의 값이 섞이지 않도록, 이동 평균 대신 측정 시간에 받은 값만 모아 평균을 낸다.
            measurement.add(signal.getLastRssi());
        }
    }

    @Override
    public void onScanError(@NonNull BeaconError error) {
        cancelThrow();
        guide.show(error);
    }

    // ---------- 준비 ----------

    private void showSetup() {
        game = null;
        binding.curlingTextSetupMessage.setText("");
        setPhase(Phase.SETUP);
        showPlayers();
    }

    private void addPlayer() {
        PlayerNames.AddResult result =
                players.add(String.valueOf(binding.curlingInputName.getText()));
        switch (result) {
            case ADDED:
                binding.curlingInputName.setText("");
                binding.curlingTextSetupMessage.setText("");
                showPlayers();
                break;
            case EMPTY:
                binding.curlingTextSetupMessage.setText(R.string.curling_error_name_empty);
                break;
            case DUPLICATE:
                binding.curlingTextSetupMessage.setText(R.string.curling_error_name_duplicate);
                break;
            case FULL:
                binding.curlingTextSetupMessage.setText(
                        getString(R.string.curling_error_full, CurlingConfig.MAX_PLAYERS));
                break;
        }
    }

    private void showPlayers() {
        binding.curlingGroupPlayers.removeAllViews();
        int order = 1;
        for (String name : players.asList()) {
            Chip chip = new Chip(this);
            chip.setText(getString(R.string.curling_player_chip, order++, name));
            chip.setCloseIconVisible(true);
            chip.setCloseIconContentDescription(getString(R.string.curling_remove_player, name));
            chip.setOnCloseIconClickListener(view -> {
                players.remove(name);
                showPlayers();
            });
            binding.curlingGroupPlayers.addView(chip);
        }
        updateStartButton();
    }

    /** 던지기 전에 과녁 비콘이 켜져 있는지 확인할 수 있게 한다. */
    private void showTarget(boolean found) {
        binding.curlingTextTarget.setText(
                found ? R.string.curling_target_found : R.string.curling_target_searching);
    }

    private void updateStartButton() {
        binding.curlingBtnStart.setEnabled(players.canStart());
    }

    // ---------- 게임 ----------

    private void startGame() {
        game = new CurlingGame(players.asList());
        showTurn();
    }

    private void showTurn() {
        binding.curlingTextTurn.setText(getString(R.string.curling_turn,
                game.getTurnNumber(), game.getPlayerCount(), game.getCurrentPlayer()));
        showReady(getString(R.string.curling_ready));
    }

    private void showReady(String message) {
        binding.curlingTextStatus.setText(message);
        setPhase(Phase.READY);
    }

    private void startThrow() {
        scanner.start(); // 이미 스캔 중이면 아무 일도 하지 않는다.
        if (!scanner.isScanning()) {
            return;
        }
        setPhase(Phase.THROWING);
        timer = new CountDownTimer(CurlingConfig.THROW_TIME_MS, TICK_MS) {
            @Override
            public void onTick(long remainingMs) {
                long seconds = (remainingMs + 999) / 1000; // 올림
                binding.curlingTextStatus.setText(getString(R.string.curling_throwing, seconds));
            }

            @Override
            public void onFinish() {
                startMeasuring();
            }
        }.start();
    }

    private void startMeasuring() {
        measurement = new ThrowMeasurement();
        setPhase(Phase.MEASURING);
        // 기본 시간이 지나고 신호도 충분하면 끝낸다. 모자라면 최대 시간까지 기다린다.
        timer = new CountDownTimer(CurlingConfig.MAX_MEASURE_TIME_MS, TICK_MS) {
            @Override
            public void onTick(long remainingMs) {
                binding.curlingTextStatus.setText(
                        getString(R.string.curling_measuring, measurement.getCount()));
                long elapsedMs = CurlingConfig.MAX_MEASURE_TIME_MS - remainingMs;
                if (elapsedMs >= CurlingConfig.MEASURE_TIME_MS && measurement.isValid()) {
                    cancel();
                    finishMeasuring();
                }
            }

            @Override
            public void onFinish() {
                finishMeasuring();
            }
        }.start();
    }

    private void finishMeasuring() {
        Log.d(TAG, "받은 신호 " + measurement.getCount() + "개");
        beep();
        if (measurement.isValid()) {
            binding.curlingTextStatus.setText(
                    getString(R.string.curling_measured, measurement.getAverage()));
            setPhase(Phase.MEASURED);
            return;
        }
        showReady(measurement.getCount() == 0
                ? getString(R.string.curling_measure_none)
                : getString(R.string.curling_measure_few, measurement.getCount()));
        // 블루투스가 꺼졌을 수 있으니 스캔을 다시 시작해 본다. 꺼져 있으면 안내 창이 뜬다.
        scanner.stop();
        showTarget(false);
        scanner.start();
    }

    private void registerRecord() {
        game.register(measurement.getAverage());
        if (game.isFinished()) {
            showResult();
        } else {
            showTurn();
        }
    }

    /** 던지거나 재는 중이었다면 멈추고 같은 사람이 다시 던지게 한다. */
    private void cancelThrow() {
        if (phase != Phase.THROWING && phase != Phase.MEASURING) {
            return;
        }
        timer.cancel();
        showReady(getString(R.string.curling_canceled));
    }

    private void showResult() {
        StringBuilder text = new StringBuilder();
        int rank = 1;
        for (CurlingRecord record : game.getRanking()) {
            text.append(getString(R.string.curling_result_row, rank++,
                    record.getPlayerName(), record.getAverageRssi()));
            text.append('\n');
        }
        binding.curlingTextResult.setText(text.toString().trim());
        setPhase(Phase.RESULT);
    }

    private void confirmQuit() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.curling_quit_message)
                .setPositiveButton(R.string.curling_quit, (dialog, which) -> {
                    cancelThrow();
                    showSetup();
                })
                .setNegativeButton(R.string.curling_quit_cancel, null)
                .show();
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        boolean playing = next != Phase.SETUP && next != Phase.RESULT;
        show(binding.curlingLayoutSetup, next == Phase.SETUP);
        show(binding.curlingLayoutTurn, playing);
        show(binding.curlingLayoutResult, next == Phase.RESULT);
        // 던지는 동안에는 잘못 눌리지 않도록 버튼을 숨긴다.
        show(binding.curlingBtnThrow, next == Phase.READY);
        show(binding.curlingBtnRegister, next == Phase.MEASURED);
        quitGuard.setEnabled(playing);
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 측정이 끝났음을 멀리서도 알 수 있게 소리를 낸다. */
    private void beep() {
        try {
            ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_MUSIC, BEEP_VOLUME);
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, BEEP_MS);
            binding.getRoot().postDelayed(tone::release, BEEP_MS * 2L);
        } catch (RuntimeException e) {
            // 소리를 낼 수 없는 상태여도 게임은 계속한다.
        }
    }
}
