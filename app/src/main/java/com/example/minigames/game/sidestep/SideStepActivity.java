package com.example.minigames.game.sidestep;

import android.content.Intent;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.DimenRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.OverallResultActivity;
import com.example.minigames.R;
import com.example.minigames.core.help.GameHelp;
import com.example.minigames.core.nfc.ColorBlock;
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
import com.example.minigames.databinding.ActivitySidestepBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * 카드 사이드 스텝 화면. 화면에 한꺼번에 나온 색을 순서대로 찍는 시간을 잰다.
 *
 * <p>진행: 준비(READY) → 3초 세기(COUNTDOWN) → PLAYING → RESULT → 다음 사람은 READY
 * 판정은 {@link SideStepJudge}가 하고, 이 화면은 보여주기만 한다.
 */
public class SideStepActivity extends AppCompatActivity {

    private enum Phase { READY, COUNTDOWN, PLAYING, RESULT }

    private static final long SECOND_MS = 1_000;
    /** 이미 찍은 색을 흐리게 보여줄 때의 진하기. */
    private static final float DONE_ALPHA = 0.15f;

    private static final int BEEP_VOLUME = 100;
    private static final int BEEP_MS = 400;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Player> players = new ArrayList<>();

    private ActivitySidestepBinding binding;
    private NfcReader reader;
    private RankingStore rankingStore;
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    private OnBackPressedCallback quitGuard;
    // 그만두기 창. 떠 있는 동안에는 태그를 받지 않아서, 그사이 게임이 끝나 기록되는 일이 없다.
    private AlertDialog quitDialog;

    private Phase phase = Phase.READY;
    private Player player;
    private SideStepJudge judge;
    /** 화면을 벗어나 게임을 취소했는지. 돌아왔을 때 취소 안내가 지워지지 않게 한다. */
    private boolean interrupted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySidestepBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        reader = new NfcReader(this, this::onTag);
        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, rankingId());

        binding.sidestepTextRule.setText(
                getString(R.string.sidestep_rule, SideStepConfig.COURSE.size()));
        showBlockLayout();
        binding.sidestepBtnHelp.setOnClickListener(view -> showHelp());
        binding.sidestepBtnPlayers.setOnClickListener(
                view -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.sidestepBtnStart.setOnClickListener(view -> startGame());
        binding.sidestepBtnNext.setOnClickListener(view -> nextPlayer());
        binding.sidestepBtnOverall.setOnClickListener(
                view -> OverallResultActivity.open(this, player.getId()));
        binding.sidestepBtnMain.setOnClickListener(view -> finish());

        // 게임 중에 뒤로 가기가 눌려도 바로 끝나지 않게 한다.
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
        if (phase == Phase.READY && !interrupted) {
            loadReady(); // 플레이어 등록 화면에서 돌아왔을 수 있다.
        }
        interrupted = false;
        if (reader.getStatus() == NfcStatus.READY) {
            reader.start(false); // 찍을 때 나는 시스템 소리가 "찍혔다"는 신호가 된다.
        } else if (needsNfc()) {
            reader.showNfcGuide();
        }
    }

    @Override
    protected void onPause() {
        reader.stop();
        if (isPlaying()) {
            // 화면을 벗어나면 태그를 읽을 수 없으므로 이번 판은 취소한다. 기록도 남기지 않는다.
            cancelGame();
            if (quitDialog != null) {
                quitDialog.dismiss();
            }
            binding.sidestepTextNotice.setText(R.string.sidestep_stopped);
            interrupted = true;
        }
        super.onPause();
    }

    // ---------- 개발용 화면에서 바꾸는 부분 ----------

    /** NFC가 켜져 있어야 시작할 수 있는지. 버튼으로 해 보는 개발용 화면만 false로 바꾼다. */
    boolean needsNfc() {
        return true;
    }

    /** 기록을 저장할 이름. 개발용 화면의 기록이 실제 랭킹에 섞이지 않게 나눈다. */
    String rankingId() {
        return SideStepConfig.GAME_ID;
    }

    // ---------- 준비 ----------

    private void showHelp() {
        GameHelp.show(this, R.string.sidestep_title, getString(R.string.sidestep_help,
                SideStepConfig.COUNTDOWN_SECONDS, SideStepConfig.COURSE.size()));
    }

    private void loadReady() {
        int keep = binding.sidestepSpinnerPlayer.getSelectedItemPosition();
        players.clear();
        players.addAll(new PlayerStore(this).load().getPlayers());
        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.getName());
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.sidestepSpinnerPlayer.setAdapter(adapter);
        if (keep >= 0 && keep < players.size()) {
            binding.sidestepSpinnerPlayer.setSelection(keep);
        }

        boolean hasPlayers = !players.isEmpty();
        show(binding.sidestepSpinnerPlayer, hasPlayers);
        show(binding.sidestepBtnPlayers, !hasPlayers);
        binding.sidestepBtnStart.setEnabled(hasPlayers);
        binding.sidestepTextNotice.setText(
                hasPlayers ? "" : getString(R.string.sidestep_no_players));
    }

    /** 결과를 본 뒤 명단의 다음 사람을 골라 둔다. 마지막 사람이면 처음으로 돌아간다. */
    private void nextPlayer() {
        setPhase(Phase.READY);
        loadReady();
        int index = players.indexOf(player);
        if (index >= 0) {
            binding.sidestepSpinnerPlayer.setSelection((index + 1) % players.size());
        }
    }

    // ---------- 게임 ----------

    private void startGame() {
        int index = binding.sidestepSpinnerPlayer.getSelectedItemPosition();
        if (index < 0 || index >= players.size()) {
            return;
        }
        if (needsNfc() && reader.getStatus() != NfcStatus.READY) {
            reader.showNfcGuide();
            return;
        }
        Player selected = players.get(index);
        if (rankingStore.load(rankingId()).hasRecord(selected.getId())) {
            // 이미 기록이 있는 사람이면 다시 할지 먼저 묻는다.
            ReplayConfirm.show(this, selected.getName(), () -> begin(selected));
        } else {
            begin(selected);
        }
    }

    private void begin(Player selected) {
        player = selected;
        binding.sidestepTextPlayer.setText(player.getName());
        binding.sidestepTextWarning.setText("");
        binding.sidestepGridCourse.removeAllViews();
        setPhase(Phase.COUNTDOWN);
        countDown(SideStepConfig.COUNTDOWN_SECONDS);
    }

    /** 폰을 들고 출발 자리에 설 시간을 준다. 색은 다 센 뒤에 한꺼번에 보여준다. */
    private void countDown(int seconds) {
        if (seconds == 0) {
            play();
            return;
        }
        binding.sidestepTextTime.setText(String.valueOf(seconds));
        beep(ToneGenerator.TONE_PROP_BEEP);
        handler.postDelayed(() -> countDown(seconds - 1), SECOND_MS);
    }

    private void play() {
        setPhase(Phase.PLAYING);
        reader.resetDuplicateFilter();
        judge = new SideStepJudge(SideStepConfig.COURSE, SystemClock.elapsedRealtime());
        showCourse();
        updateTimer();
    }

    // NfcReader가 UI 스레드에서 불러준다.
    private void onTag(String tagId) {
        if (phase != Phase.PLAYING || isQuitDialogShowing()) {
            return;
        }
        ColorBlock block = ColorBlock.fromTagId(tagId);
        if (block == null) {
            binding.sidestepTextWarning.setText(R.string.sidestep_unknown_tag);
            return;
        }
        onBlock(block);
    }

    void onBlock(ColorBlock block) {
        if (phase != Phase.PLAYING) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        switch (judge.onBlock(block, now)) {
            case CORRECT:
                binding.sidestepTextWarning.setText("");
                showCourse();
                break;
            case WRONG:
                binding.sidestepTextWarning.setText(
                        getString(R.string.sidestep_wrong, getString(block.getNameRes())));
                beep(ToneGenerator.TONE_PROP_NACK);
                break;
            case FINISHED:
                finishGame(judge.getElapsedMs(now));
                break;
            default:
                break;
        }
    }

    private void updateTimer() {
        binding.sidestepTextTime.setText(getString(R.string.sidestep_time,
                toSeconds(judge.getElapsedMs(SystemClock.elapsedRealtime()))));
        handler.postDelayed(this::updateTimer, SideStepConfig.TIMER_TICK_MS);
    }

    /** 찍어야 할 색을 한꺼번에 보여준다. 이미 찍은 색은 흐리게 한다. */
    private void showCourse() {
        binding.sidestepGridCourse.removeAllViews();
        for (int i = 0; i < SideStepConfig.COURSE.size(); i++) {
            ColorBlock block = SideStepConfig.COURSE.get(i);
            TextView cell = addCell(binding.sidestepGridCourse, block,
                    R.dimen.sidestep_course_cell_height);
            cell.setText(getString(R.string.sidestep_course_cell,
                    i + 1, getString(block.getNameRes())));
            cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
            cell.setAlpha(i < judge.getDoneCount() ? DONE_ALPHA : 1f);
        }
    }

    /** 블록을 바닥에 놓는 자리를 그림으로 안내한다. */
    private void showBlockLayout() {
        for (ColorBlock block : SideStepConfig.BLOCK_LAYOUT) {
            TextView cell = addCell(binding.sidestepGridLayout, block,
                    R.dimen.sidestep_layout_cell_height);
            cell.setText(block.getNameRes());
            cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        }
    }

    private TextView addCell(GridLayout grid, ColorBlock block, @DimenRes int height) {
        TextView cell = new TextView(this);
        cell.setGravity(Gravity.CENTER);
        cell.setBackgroundColor(block.getColor());
        cell.setTextColor(textColorOn(block));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        params.width = 0; // 가로는 칸 수대로 똑같이 나눈다.
        params.height = getResources().getDimensionPixelSize(height);
        int margin = getResources().getDimensionPixelSize(R.dimen.sidestep_cell_margin);
        params.setMargins(margin, margin, margin, margin);
        grid.addView(cell, params);
        return cell;
    }

    // ---------- 결과 ----------

    private void finishGame(long elapsedMs) {
        handler.removeCallbacksAndMessages(null);
        beep(ToneGenerator.TONE_PROP_BEEP2);

        // 저장하면 이전 기록이 사라지므로 먼저 읽어 둔다.
        ScoreRecord best = rankingStore.load(rankingId())
                .getPersonalBest(player.getId(), ScoreOrder.LOWER_IS_BETTER);
        round.record(player, elapsedMs);

        binding.sidestepTextResultPlayer.setText(
                getString(R.string.sidestep_result, player.getName()));
        binding.sidestepTextResultTime.setText(
                getString(R.string.sidestep_time, toSeconds(elapsedMs)));
        if (best == null) {
            binding.sidestepTextBest.setText(R.string.sidestep_first_record);
        } else if (elapsedMs < best.getValue()) {
            binding.sidestepTextBest.setText(R.string.sidestep_new_best);
        } else {
            binding.sidestepTextBest.setText(
                    getString(R.string.sidestep_prev_best, toSeconds(best.getValue())));
        }
        binding.sidestepTextWrongCount.setText(
                getString(R.string.sidestep_wrong_count, judge.getWrongCount()));
        showLeaderboard();
        setPhase(Phase.RESULT);
    }

    /** 소수점 둘째 자리까지 남기고 버린다. 예: 12345ms → 12.34 */
    private static double toSeconds(long ms) {
        return ms / 10 / 100.0;
    }

    private void showLeaderboard() {
        List<ScoreRecord> board = rankingStore.getLeaderboard(rankingId(), ScoreOrder.LOWER_IS_BETTER);
        StringBuilder text = new StringBuilder();
        int count = Math.min(board.size(), SideStepConfig.LEADERBOARD_SIZE);
        for (int i = 0; i < count; i++) {
            ScoreRecord record = board.get(i);
            text.append(getString(R.string.sidestep_leaderboard_row,
                    i + 1, record.getPlayerName(), toSeconds(record.getValue())));
            text.append('\n');
        }
        binding.sidestepTextLeaderboard.setText(text.toString().trim());
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        show(binding.sidestepLayoutReady, next == Phase.READY);
        show(binding.sidestepBtnHelp, next == Phase.READY);
        show(binding.sidestepLayoutPlay, isPlaying());
        show(binding.sidestepLayoutResult, next == Phase.RESULT);
        quitGuard.setEnabled(isPlaying());
        binding.getRoot().scrollTo(0, 0);
    }

    private boolean isPlaying() {
        return phase == Phase.COUNTDOWN || phase == Phase.PLAYING;
    }

    private void cancelGame() {
        handler.removeCallbacksAndMessages(null);
        setPhase(Phase.READY);
        loadReady();
    }

    private void confirmQuit() {
        quitDialog = new AlertDialog.Builder(this)
                .setMessage(R.string.sidestep_quit_message)
                .setPositiveButton(R.string.sidestep_quit, (dialog, which) -> {
                    if (isPlaying()) { // 화면을 벗어나면서 이미 취소됐을 수 있다.
                        cancelGame();
                    }
                })
                .setNeutralButton(R.string.sidestep_quit_round, (dialog, which) -> {
                    // 이번 라운드의 기록을 이전 기록으로 되돌리고 처음 화면으로 돌아간다.
                    round.cancel();
                    cancelGame();
                })
                .setNegativeButton(R.string.sidestep_quit_cancel, null)
                .show();
    }

    private boolean isQuitDialogShowing() {
        return quitDialog != null && quitDialog.isShowing();
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 밝은 색 위에는 검은 글자, 어두운 색 위에는 흰 글자. */
    private static int textColorOn(ColorBlock block) {
        return ColorUtils.calculateLuminance(block.getColor()) > 0.4 ? Color.BLACK : Color.WHITE;
    }

    private void beep(int toneType) {
        try {
            ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_MUSIC, BEEP_VOLUME);
            tone.startTone(toneType, BEEP_MS);
            // 게임을 취소해도 소리 장치는 꼭 돌려줘야 하므로 handler 대신 화면에 맡긴다.
            binding.getRoot().postDelayed(tone::release, BEEP_MS * 2L);
        } catch (RuntimeException e) {
            // 소리를 낼 수 없는 상태여도 게임은 계속한다.
        }
    }
}
