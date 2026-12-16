package com.example.minigames.game.curling;

import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.TextView;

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
import com.example.minigames.core.ranking.Ranking;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.ranking.ReplayConfirm;
import com.example.minigames.databinding.ActivityCurlingBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 컬링 화면. 휴대폰을 스톤으로 던지고 과녁(비콘) 신호가 가장 센 사람이 이긴다.
 *
 * <p>진행: 준비(SETUP) → 차례마다 READY → THROWING → MEASURING → MEASURED → 순위(RESULT)
 * 준비 화면에서 드롭다운으로 참가자를 고르면 고른 순서가 던지는 순서가 된다.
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

    /** 등록된 플레이어 전체. */
    private List<Player> players = Collections.emptyList();
    /** 이번에 참가할 사람. 고른 순서가 던지는 순서다. */
    private final List<Player> selected = new ArrayList<>();
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    private RankingStore rankingStore;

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

        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, CurlingConfig.GAME_ID);
        scanner = new BeaconScanner(this, this);
        guide = new BeaconAccessGuide(this, scanner::start);

        binding.curlingBtnHelp.setOnClickListener(view -> showHelp());
        binding.curlingBtnStart.setOnClickListener(view -> startOrAskReplay());
        binding.curlingBtnThrow.setOnClickListener(view -> startThrow());
        binding.curlingBtnRegister.setOnClickListener(view -> registerRecord());
        binding.curlingBtnAgain.setOnClickListener(view -> startOrAskReplay());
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

    private void showHelp() {
        GameHelp.show(this, R.string.curling_title, getString(R.string.curling_help,
                CurlingConfig.MIN_PLAYERS, CurlingConfig.THROW_TIME_MS / 1000));
    }

    private void showSetup() {
        game = null;
        setPhase(Phase.SETUP);
        loadPlayers();
    }

    private void loadPlayers() {
        players = new PlayerStore(this).load().getPlayers();
        selected.retainAll(players); // 명단에서 지운 사람은 참가자에서도 뺀다.
        showPlayerChoices();
    }

    // 드롭다운에는 아직 안 고른 사람만 넣고, 고른 사람은 아래 목록에 순서대로 보여준다.
    private void showPlayerChoices() {
        List<Player> candidates = new ArrayList<>();
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.curling_player_pick)); // 0번은 안내 문구
        for (Player player : players) {
            if (!selected.contains(player)) {
                candidates.add(player);
                names.add(player.getName());
            }
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.curlingSpinnerPlayer.setOnItemSelectedListener(null);
        binding.curlingSpinnerPlayer.setAdapter(adapter);
        binding.curlingSpinnerPlayer.setSelection(0, false);
        binding.curlingSpinnerPlayer.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) { // 안내 문구가 아닌 사람을 골랐을 때만 추가한다.
                    selected.add(candidates.get(position - 1));
                    showPlayerChoices();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        show(binding.curlingSpinnerPlayer, !candidates.isEmpty());

        binding.curlingListPlayers.removeAllViews();
        int minHeight = Math.round(48 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < selected.size(); i++) {
            Player player = selected.get(i);
            TextView row = new TextView(this);
            row.setText(getString(R.string.curling_player_order, i + 1, player.getName()));
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            row.setMinHeight(minHeight);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setOnClickListener(view -> {
                selected.remove(player); // 빠지면 뒤 사람들 번호가 하나씩 당겨진다.
                showPlayerChoices();
            });
            binding.curlingListPlayers.addView(row);
        }

        boolean enough = selected.size() >= CurlingConfig.MIN_PLAYERS;
        if (players.size() < CurlingConfig.MIN_PLAYERS) {
            // 등록은 메인 화면에서만 한다.
            binding.curlingTextPlayers.setText(
                    getString(R.string.curling_no_players, CurlingConfig.MIN_PLAYERS));
        } else if (!enough) {
            binding.curlingTextPlayers.setText(
                    getString(R.string.curling_need_players, CurlingConfig.MIN_PLAYERS));
        } else {
            binding.curlingTextPlayers.setText(getString(R.string.curling_players_selected,
                    selected.size()) + "\n" + getString(R.string.curling_player_remove_hint));
        }
        binding.curlingBtnStart.setEnabled(enough);
    }

    /** 던지기 전에 과녁 비콘이 켜져 있는지 확인할 수 있게 한다. */
    private void showTarget(boolean found) {
        binding.curlingTextTarget.setText(
                found ? R.string.curling_target_found : R.string.curling_target_searching);
    }

    // ---------- 게임 ----------

    /** 이미 기록이 있는 사람이 섞여 있으면 다시 할지 먼저 묻는다. */
    private void startOrAskReplay() {
        Ranking ranking = rankingStore.load(CurlingConfig.GAME_ID);
        List<String> names = new ArrayList<>();
        for (Player player : selected) {
            if (ranking.hasRecord(player.getId())) {
                names.add(player.getName());
            }
        }
        if (names.isEmpty()) {
            startGame();
        } else {
            ReplayConfirm.show(this, TextUtils.join(", ", names), this::startGame);
        }
    }

    private void startGame() {
        game = new CurlingGame(selected);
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
                    getString(R.string.curling_measured,
                            CurlingJudge.toPoints(measurement.getAverage())));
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

    /** 한 판이 끝났을 때만 저장한다. 건너뛴 사람은 기록이 없다. */
    private void saveRecords() {
        for (CurlingRecord record : game.getRanking()) {
            round.record(record.getPlayer(), record.toScore());
        }
    }

    private void showResult() {
        StringBuilder text = new StringBuilder();
        int rank = 1;
        for (CurlingRecord record : game.getRanking()) {
            text.append(getString(R.string.curling_result_row, rank++,
                    record.getPlayer().getName(),
                    CurlingJudge.toPoints(record.getAverageRssi())));
            text.append('\n');
        }
        binding.curlingTextResult.setText(text.toString().trim());
        setPhase(Phase.RESULT);
    }

    private void confirmQuit() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.curling_quit_message)
                .setPositiveButton(R.string.curling_quit, (dialog, which) -> {
                    // 다른 게임과 같다: 지금 차례인 사람만 기록 없이(0점) 끝내고 다음 사람이 이어서 던진다.
                    cancelThrow();
                    if (game == null || game.isFinished()) {
                        return;
                    }
                    game.skip();
                    if (game.isFinished()) {
                        saveRecords();
                        showResult();
                    } else {
                        showTurn();
                    }
                })
                .setNeutralButton(R.string.curling_quit_round, (dialog, which) -> {
                    cancelThrow();
                    // 지금 판은 저장하지 않고, 이번 라운드에 저장한 기록도 이전 기록으로 되돌린다.
                    round.cancel();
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
        show(binding.curlingBtnHelp, next == Phase.SETUP);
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
