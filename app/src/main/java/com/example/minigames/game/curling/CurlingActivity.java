package com.example.minigames.game.curling;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;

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
import com.example.minigames.core.help.GameHelp;
import com.example.minigames.core.permission.BeaconAccessGuide;
import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.ranking.GameRound;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.ranking.ReplayConfirm;
import com.example.minigames.core.ranking.ScoreOrder;
import com.example.minigames.core.ranking.ScoreRecord;
import com.example.minigames.databinding.ActivityCurlingBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * 컬링 화면. 휴대폰을 스톤으로 던지고 과녁(비콘) 신호가 가장 센 사람이 이긴다.
 *
 * <p>진행: 준비(SETUP) → READY → THROWING → MEASURING → 결과(RESULT)
 * 다른 게임처럼 한 사람을 골라 한 판을 하고, 재는 것이 끝나면 바로 기록한다.
 */
public class CurlingActivity extends AppCompatActivity implements BeaconScanner.Listener {

    private enum Phase {
        /** 도전할 사람을 고르고 과녁을 확인하는 중 */
        SETUP,
        /** 던지기 버튼을 기다리는 중 */
        READY,
        /** 스톤을 던지고 멈추기를 기다리는 중 */
        THROWING,
        /** 멈춘 스톤에서 신호를 재는 중 */
        MEASURING,
        /** 기록과 랭킹을 보여주는 중 */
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
    // 그만두기 창. 떠 있는 동안 측정이 끝나도 기록하지 않고, "계속하기"를 누르면 기록한다.
    private AlertDialog quitDialog;

    /** 등록된 플레이어 전체. 드롭다운의 순서와 같다. */
    private final List<Player> players = new ArrayList<>();
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    private RankingStore rankingStore;

    private Phase phase = Phase.SETUP;
    private Player player;
    private ThrowMeasurement measurement;
    /** 그만두기 창이 떠 있을 때 측정이 끝나서, 기록을 미뤄 둔 상태인지. */
    private boolean finishPending;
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

        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, CurlingConfig.GAME_ID);
        scanner = new BeaconScanner(this, this);
        guide = new BeaconAccessGuide(this, scanner::start);

        binding.curlingBtnHelp.setOnClickListener(view -> showHelp());
        binding.curlingBtnStart.setOnClickListener(view -> startGame());
        binding.curlingBtnThrow.setOnClickListener(view -> startThrow());
        binding.curlingBtnNext.setOnClickListener(view -> nextPlayer());
        binding.curlingBtnOverall.setOnClickListener(
                view -> OverallResultActivity.open(this, player.getId()));
        binding.curlingBtnMain.setOnClickListener(view -> finish());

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
            loadPlayers();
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
        if (phase == Phase.MEASURING && !finishPending && signal.hasSignal()) {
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

    private void showHelp() {
        GameHelp.show(this, R.string.curling_title, getString(R.string.curling_help,
                CurlingConfig.THROW_TIME_MS / 1000));
    }

    private void showSetup() {
        setPhase(Phase.SETUP);
        loadPlayers();
    }

    private void loadPlayers() {
        int keep = binding.curlingSpinnerPlayer.getSelectedItemPosition();
        players.clear();
        players.addAll(new PlayerStore(this).load().getPlayers());
        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.getName());
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.curlingSpinnerPlayer.setAdapter(adapter);
        if (keep >= 0 && keep < players.size()) {
            binding.curlingSpinnerPlayer.setSelection(keep);
        }

        boolean hasPlayers = !players.isEmpty();
        show(binding.curlingSpinnerPlayer, hasPlayers);
        show(binding.curlingTextNoPlayers, !hasPlayers); // 등록은 메인 화면에서만 한다.
        binding.curlingBtnStart.setEnabled(hasPlayers);
    }

    /** 결과를 본 뒤 명단의 다음 사람을 골라 둔다. 마지막 사람이면 처음으로 돌아간다. */
    private void nextPlayer() {
        showSetup();
        int index = players.indexOf(player);
        if (index >= 0) {
            binding.curlingSpinnerPlayer.setSelection((index + 1) % players.size());
        }
    }

    /** 던지기 전에 과녁 비콘이 켜져 있는지 확인할 수 있게 한다. */
    private void showTarget(boolean found) {
        binding.curlingTextTarget.setText(
                found ? R.string.curling_target_found : R.string.curling_target_searching);
    }

    // ---------- 게임 ----------

    private void startGame() {
        int index = binding.curlingSpinnerPlayer.getSelectedItemPosition();
        if (index < 0 || index >= players.size()) {
            return;
        }
        Player selected = players.get(index);
        if (rankingStore.load(CurlingConfig.GAME_ID).hasRecord(selected.getId())) {
            // 이미 기록이 있는 사람이면 다시 할지 먼저 묻는다.
            ReplayConfirm.show(this, selected.getName(), () -> begin(selected));
        } else {
            begin(selected);
        }
    }

    private void begin(Player selected) {
        player = selected;
        binding.curlingTextPlayer.setText(player.getName());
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
        finishPending = false;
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
        if (quitDialog != null && quitDialog.isShowing()) {
            finishPending = true; // 창을 닫으면 이어서 처리한다.
            return;
        }
        Log.d(TAG, "받은 신호 " + measurement.getCount() + "개");
        beep();
        if (measurement.isValid()) {
            finishGame(CurlingJudge.toScore(measurement.getAverage()));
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

    /** 던지거나 재는 중이었다면 멈추고 같은 사람이 다시 던지게 한다. */
    private void cancelThrow() {
        if (phase != Phase.THROWING && phase != Phase.MEASURING) {
            return;
        }
        timer.cancel();
        showReady(getString(R.string.curling_canceled));
    }

    // ---------- 결과 ----------

    private void finishGame(long score) {
        // 저장하면 이전 기록이 사라지므로 먼저 읽어 둔다.
        ScoreRecord previous = rankingStore.load(CurlingConfig.GAME_ID)
                .getPersonalBest(player.getId(), ScoreOrder.HIGHER_IS_BETTER);
        round.record(player, score);

        binding.curlingTextResultPlayer.setText(
                getString(R.string.curling_result, player.getName()));
        binding.curlingTextResultPoints.setText(
                getString(R.string.curling_points, CurlingJudge.toPoints(score)));
        if (previous == null) {
            binding.curlingTextBest.setText(R.string.curling_first_record);
        } else if (score > previous.getValue()) {
            binding.curlingTextBest.setText(R.string.curling_new_best);
        } else {
            binding.curlingTextBest.setText(getString(R.string.curling_prev_best,
                    CurlingJudge.toPoints(previous.getValue())));
        }
        showLeaderboard();
        setPhase(Phase.RESULT);
    }

    private void showLeaderboard() {
        List<ScoreRecord> board = rankingStore.getLeaderboard(
                CurlingConfig.GAME_ID, ScoreOrder.HIGHER_IS_BETTER);
        StringBuilder text = new StringBuilder();
        int count = Math.min(board.size(), CurlingConfig.LEADERBOARD_SIZE);
        for (int i = 0; i < count; i++) {
            ScoreRecord record = board.get(i);
            text.append(getString(R.string.curling_leaderboard_row, i + 1,
                    record.getPlayerName(), CurlingJudge.toPoints(record.getValue())));
            text.append('\n');
        }
        binding.curlingTextLeaderboard.setText(text.toString().trim());
    }

    private void confirmQuit() {
        quitDialog = new AlertDialog.Builder(this)
                .setMessage(R.string.curling_quit_message)
                .setPositiveButton(R.string.curling_quit, (dialog, which) -> {
                    cancelThrow();
                    showSetup();
                })
                .setNeutralButton(R.string.curling_quit_round, (dialog, which) -> {
                    cancelThrow();
                    // 이번 라운드의 기록을 이전 기록으로 되돌리고 처음 화면으로 돌아간다.
                    round.cancel();
                    showSetup();
                })
                .setNegativeButton(R.string.curling_quit_cancel, null)
                .setOnDismissListener(dialog -> {
                    // 계속하기: 창이 떠 있는 동안 끝난 측정을 이제 기록한다.
                    if (phase == Phase.MEASURING && finishPending) {
                        finishMeasuring();
                    }
                })
                .show();
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        boolean playing = next != Phase.SETUP && next != Phase.RESULT;
        show(binding.curlingLayoutSetup, next == Phase.SETUP);
        show(binding.curlingBtnHelp, next == Phase.SETUP);
        show(binding.curlingLayoutTurn, playing);
        show(binding.curlingLayoutResult, next == Phase.RESULT);
        // 던지는 동안에는 잘못 눌리지 않도록 버튼을 숨긴다.
        show(binding.curlingBtnThrow, next == Phase.READY);
        quitGuard.setEnabled(playing);
        binding.getRoot().scrollTo(0, 0);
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
