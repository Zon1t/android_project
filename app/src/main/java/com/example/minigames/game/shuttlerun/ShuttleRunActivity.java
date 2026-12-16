package com.example.minigames.game.shuttlerun;

import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.OverallResultActivity;
import com.example.minigames.R;
import com.example.minigames.core.help.GameHelp;
import com.example.minigames.core.nfc.NfcReader;
import com.example.minigames.core.nfc.NfcStatus;
import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.ranking.GameRound;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.ranking.ReplayConfirm;
import com.example.minigames.core.ranking.ScoreOrder;
import com.example.minigames.core.ranking.ScoreRecord;
import com.example.minigames.databinding.ActivityShuttlerunBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * 왕복 달리기 화면. 폰을 들고 뛰며 양 끝 기둥의 NFC 태그를 번갈아 찍는다.
 *
 * <p>진행: 준비(READY) → 출발 태그를 찍으면 RUNNING → 마지막 태그를 찍으면 RESULT → 다음 사람은 READY
 * 판정은 {@link ShuttleRunJudge}가 하고, 이 화면은 보여주기만 한다.
 */
public class ShuttleRunActivity extends AppCompatActivity {

    private enum Phase { READY, RUNNING, RESULT }

    private static final int NO_PLAYER = -1;
    private static final int BEEP_VOLUME = 100;
    private static final int BEEP_MS = 600;

    private ActivityShuttlerunBinding binding;
    private NfcReader reader;
    private RankingStore rankingStore;
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    // 그만두기 창. 떠 있는 동안에는 태그를 받지 않아서, 창을 띄운 채 마지막 태그를 찍어도 기록되지 않는다.
    private AlertDialog quitDialog;
    // 게임 방법 창. 떠 있는 동안 태그를 찍어도 달리기가 시작되지 않게 한다.
    private AlertDialog helpDialog;
    // 이미 한 사람에게 다시 할지 묻는 창과, 다시 하겠다고 한 사람의 번호.
    private AlertDialog replayDialog;
    private int replayPlayerId = NO_PLAYER;
    private OnBackPressedCallback quitGuard;

    private final List<Player> players = new ArrayList<>();
    private Phase phase = Phase.READY;
    private ShuttleRunJudge judge;
    private Player runner;

    // 달리는 동안 시간 표시를 주기적으로 고친다.
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showTime();
            binding.getRoot().postDelayed(this, ShuttleRunConfig.TIMER_TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityShuttlerunBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        reader = new NfcReader(this, this::onTag);
        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, ShuttleRunConfig.GAME_ID);

        binding.shuttlerunTextRule.setText(
                getString(R.string.shuttlerun_rule, ShuttleRunConfig.TOTAL_TAPS));
        binding.shuttlerunBtnHelp.setOnClickListener(v -> showHelp());
        binding.shuttlerunBtnRegisterPlayers.setOnClickListener(
                v -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.shuttlerunBtnNext.setOnClickListener(v -> nextRunner());
        binding.shuttlerunBtnOverall.setOnClickListener(
                v -> OverallResultActivity.open(this, runner.getId()));
        binding.shuttlerunBtnMain.setOnClickListener(v -> finish());

        // 달리는 중에 뒤로 가기가 눌려도 바로 끝나지 않게 한다.
        quitGuard = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                confirmQuit();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, quitGuard);

        setPhase(Phase.READY);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 플레이어 등록 화면에서 돌아왔을 수 있으니 명단을 다시 읽는다.
        if (phase == Phase.READY) {
            loadPlayers();
        }
        if (reader.getStatus() == NfcStatus.READY) {
            reader.start(false); // 찍을 때 나는 시스템 소리가 "찍혔다"는 신호가 된다.
        } else {
            reader.showNfcGuide();
        }
    }

    @Override
    protected void onPause() {
        reader.stop();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        binding.getRoot().removeCallbacks(tick);
        super.onDestroy();
    }

    // ---------- 태그 ----------

    // NfcReader가 UI 스레드에서 불러준다.
    private void onTag(String tagId) {
        if (isShowing(quitDialog) || isShowing(helpDialog) || isShowing(replayDialog)) {
            return; // 창이 떠 있는 동안 찍은 태그는 세지 않는다.
        }
        long now = SystemClock.elapsedRealtime();
        if (phase == Phase.READY) {
            Player selected = selectedPlayer();
            if (selected == null) {
                return; // 플레이어가 없으면 시작하지 않는다.
            }
            if (selected.getId() != replayPlayerId
                    && rankingStore.load(ShuttleRunConfig.GAME_ID).hasRecord(selected.getId())) {
                // 이미 기록이 있는 사람이면 다시 할지 먼저 묻는다. 시간은 다시 찍을 때 시작한다.
                replayDialog = ReplayConfirm.show(this, selected.getName(), () -> {
                    replayPlayerId = selected.getId();
                    reader.resetDuplicateFilter();
                    binding.shuttlerunTextReady.setText(R.string.shuttlerun_ready_again);
                });
                return;
            }
            replayPlayerId = NO_PLAYER;
            runner = selected;
            judge = new ShuttleRunJudge();
            judge.onTag(tagId, now);
            setPhase(Phase.RUNNING);
            return;
        }
        if (phase != Phase.RUNNING) {
            return; // 결과 화면에서는 태그를 무시한다.
        }
        switch (judge.onTag(tagId, now)) {
            case COUNTED:
                binding.shuttlerunTextWarning.setText("");
                showProgress();
                break;
            case FINISHED:
                finishRun();
                break;
            case SAME_POLE:
                binding.shuttlerunTextWarning.setText(R.string.shuttlerun_warn_same_pole);
                break;
            case UNKNOWN_TAG:
                binding.shuttlerunTextWarning.setText(R.string.shuttlerun_warn_unknown_tag);
                break;
            default:
                break;
        }
    }

    // ---------- 준비 ----------

    private void showHelp() {
        helpDialog = GameHelp.show(this, R.string.shuttlerun_title, getString(R.string.shuttlerun_help,
                ShuttleRunConfig.TOTAL_TAPS));
    }

    private void loadPlayers() {
        int keep = binding.shuttlerunSpinnerPlayer.getSelectedItemPosition();
        players.clear();
        players.addAll(new PlayerStore(this).load().getPlayers());

        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.getName());
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.shuttlerunSpinnerPlayer.setAdapter(adapter);
        if (keep >= 0 && keep < players.size()) {
            binding.shuttlerunSpinnerPlayer.setSelection(keep);
        }

        boolean hasPlayers = !players.isEmpty();
        show(binding.shuttlerunSpinnerPlayer, hasPlayers);
        show(binding.shuttlerunBtnRegisterPlayers, !hasPlayers);
        binding.shuttlerunTextReady.setText(
                hasPlayers ? R.string.shuttlerun_ready : R.string.shuttlerun_no_players);
    }

    private Player selectedPlayer() {
        int index = binding.shuttlerunSpinnerPlayer.getSelectedItemPosition();
        if (index < 0 || index >= players.size()) {
            return null;
        }
        return players.get(index);
    }

    /** 결과를 본 뒤 명단의 다음 사람을 골라 둔다. 마지막 사람이면 처음으로 돌아간다. */
    private void nextRunner() {
        setPhase(Phase.READY);
        loadPlayers();
        int index = players.indexOf(runner);
        if (index >= 0 && !players.isEmpty()) {
            binding.shuttlerunSpinnerPlayer.setSelection((index + 1) % players.size());
        }
    }

    // ---------- 달리기 ----------

    private void showProgress() {
        binding.shuttlerunTextCount.setText(getString(R.string.shuttlerun_count,
                judge.getTapCount(), judge.getTotalTaps()));
        binding.shuttlerunTextNext.setText(judge.isNextStartPole()
                ? R.string.shuttlerun_next_start : R.string.shuttlerun_next_other);
    }

    private void showTime() {
        long elapsed = judge.getElapsedMs(SystemClock.elapsedRealtime());
        binding.shuttlerunTextTime.setText(
                getString(R.string.shuttlerun_time, TimeFormat.seconds(elapsed)));
    }

    private void finishRun() {
        long elapsed = judge.getElapsedMs(SystemClock.elapsedRealtime());
        beep();

        // 저장하면 이전 기록이 사라지므로 먼저 읽어 둔다.
        ScoreRecord prevBest = rankingStore.load(ShuttleRunConfig.GAME_ID)
                .getPersonalBest(runner.getId(), ScoreOrder.LOWER_IS_BETTER);
        round.record(runner, elapsed);

        binding.shuttlerunTextResultPlayer.setText(
                getString(R.string.shuttlerun_result, runner.getName()));
        binding.shuttlerunTextResultTime.setText(
                getString(R.string.shuttlerun_time, TimeFormat.seconds(elapsed)));
        if (prevBest == null) {
            binding.shuttlerunTextBest.setText(R.string.shuttlerun_first_record);
        } else if (elapsed < prevBest.getValue()) {
            binding.shuttlerunTextBest.setText(R.string.shuttlerun_new_best);
        } else {
            binding.shuttlerunTextBest.setText(getString(R.string.shuttlerun_prev_best,
                    TimeFormat.seconds(prevBest.getValue())));
        }
        showLeaderboard();
        setPhase(Phase.RESULT);
    }

    private void showLeaderboard() {
        List<ScoreRecord> board = rankingStore.getLeaderboard(
                ShuttleRunConfig.GAME_ID, ScoreOrder.LOWER_IS_BETTER);
        StringBuilder text = new StringBuilder();
        int count = Math.min(board.size(), ShuttleRunConfig.LEADERBOARD_SIZE);
        for (int i = 0; i < count; i++) {
            ScoreRecord r = board.get(i);
            if (i > 0) {
                text.append('\n');
            }
            text.append(getString(R.string.shuttlerun_leaderboard_row,
                    i + 1, r.getPlayerName(), TimeFormat.seconds(r.getValue())));
        }
        binding.shuttlerunTextLeaderboard.setText(text.toString());
    }

    // 지금까지만 기록하고 멈추거나, 이번 라운드(이 화면에 들어온 뒤)의 기록을 모두 취소한다.
    private void confirmQuit() {
        quitDialog = new AlertDialog.Builder(this)
                .setMessage(R.string.shuttlerun_quit_message)
                .setPositiveButton(R.string.shuttlerun_quit, (dialog, which) -> {
                    setPhase(Phase.READY);
                    loadPlayers();
                })
                .setNeutralButton(R.string.shuttlerun_quit_round, (dialog, which) -> {
                    round.cancel();
                    setPhase(Phase.READY);
                    loadPlayers();
                })
                .setNegativeButton(R.string.shuttlerun_quit_cancel, null)
                .show();
    }

    private static boolean isShowing(AlertDialog dialog) {
        return dialog != null && dialog.isShowing();
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        show(binding.shuttlerunLayoutReady, next == Phase.READY);
        show(binding.shuttlerunBtnHelp, next == Phase.READY);
        show(binding.shuttlerunLayoutRunning, next == Phase.RUNNING);
        show(binding.shuttlerunLayoutResult, next == Phase.RESULT);
        quitGuard.setEnabled(next == Phase.RUNNING);

        binding.getRoot().removeCallbacks(tick);
        if (next == Phase.RUNNING) {
            binding.shuttlerunTextRunningPlayer.setText(
                    getString(R.string.shuttlerun_running_player, runner.getName()));
            binding.shuttlerunTextWarning.setText("");
            showProgress();
            binding.getRoot().post(tick);
        }
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 끝났다는 걸 뛰는 중에도 알 수 있게 긴 소리를 낸다. */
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
