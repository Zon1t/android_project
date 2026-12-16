package com.example.minigames.game.curling;

import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.OverallResultActivity;
import com.example.minigames.R;
import com.example.minigames.core.beacon.BeaconError;
import com.example.minigames.core.beacon.BeaconScanner;
import com.example.minigames.core.beacon.BeaconSignal;
import com.example.minigames.core.permission.BeaconAccessGuide;
import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.databinding.ActivityCurlingBinding;

import java.util.Collections;
import java.util.List;

/**
 * 컬링 화면. 휴대폰을 스톤으로 던지고 과녁(비콘) 신호가 가장 센 사람이 이긴다.
 *
 * <p>진행: 준비(SETUP) → 차례마다 READY → THROWING → MEASURING → MEASURED → 순위(RESULT)
 */
public class CurlingActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private enum Phase {
        /** 참가자와 과녁을 확인하는 중 */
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

    /** 등록된 플레이어. 등록한 순서가 던지는 순서다. */
    private List<Player> players = Collections.emptyList();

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
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        scanner = new BeaconScanner(this, this);
        guide = new BeaconAccessGuide(this, scanner::start);

        binding.curlingBtnPlayers.setOnClickListener(
                view -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.curlingBtnStart.setOnClickListener(view -> startGame());
        binding.curlingBtnThrow.setOnClickListener(view -> startThrow());
        binding.curlingBtnRegister.setOnClickListener(view -> registerRecord());
        binding.curlingBtnAgain.setOnClickListener(view -> startGame());
        // 여러 명이 함께 하는 게임이라 한 사람만 강조하지 않는다.
        binding.curlingBtnOverall.setOnClickListener(view -> OverallResultActivity.open(this));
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
        if (phase == Phase.SETUP) {
            loadPlayers(); // 플레이어 등록 화면에서 돌아왔을 수 있다.
        }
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
        setPhase(Phase.SETUP);
        loadPlayers();
    }

    private void loadPlayers() {
        players = new PlayerStore(this).load().getPlayers();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            text.append(getString(R.string.curling_player_row, i + 1, players.get(i).getName()));
            text.append('\n');
        }
        boolean enough = players.size() >= CurlingConfig.MIN_PLAYERS;
        if (!enough) {
            text.append(getString(R.string.curling_need_players, CurlingConfig.MIN_PLAYERS));
        }
        binding.curlingTextPlayers.setText(text.toString().trim());
        binding.curlingBtnStart.setEnabled(enough);
    }

    /** 던지기 전에 과녁 비콘이 켜져 있는지 확인할 수 있게 한다. */
    private void showTarget(boolean found) {
        binding.curlingTextTarget.setText(
                found ? R.string.curling_target_found : R.string.curling_target_searching);
    }

    // ---------- 게임 ----------

    private void startGame() {
        game = new CurlingGame(players);
        showTurn();
    }

    private void showTurn() {
        binding.curlingTextTurn.setText(getString(R.string.curling_turn,
                game.getTurnNumber(), game.getPlayerCount(), game.getCurrentPlayer().getName()));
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
            saveRecords();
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

    /** 한 판이 끝났을 때만 저장한다. 중간에 그만두면 기록을 남기지 않는다. */
    private void saveRecords() {
        RankingStore store = new RankingStore(this);
        for (CurlingRecord record : game.getRanking()) {
            store.addRecord(CurlingConfig.GAME_ID, record.getPlayer(), record.toScore());
        }
    }

    private void showResult() {
        StringBuilder text = new StringBuilder();
        int rank = 1;
        for (CurlingRecord record : game.getRanking()) {
            text.append(getString(R.string.curling_result_row, rank++,
                    record.getPlayer().getName(), record.getAverageRssi()));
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
