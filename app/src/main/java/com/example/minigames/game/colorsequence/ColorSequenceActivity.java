package com.example.minigames.game.colorsequence;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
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
import com.example.minigames.core.ranking.RoundExit;
import com.example.minigames.core.room.RoomDialogs;
import com.example.minigames.core.ranking.RoundRank;
import com.example.minigames.core.ranking.ScoreOrder;
import com.example.minigames.core.ranking.ScoreRecord;
import com.example.minigames.core.ui.BigText;
import com.example.minigames.core.ui.ScreenBars;
import com.example.minigames.databinding.ActivityColorsequenceBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 색깔 순서 기억하기 화면. 하나씩 보여주는 색을 외웠다가 같은 순서로 블록을 찍는다.
 *
 * <p>진행: 준비(READY) → 보여주기(SHOWING) ↔ 찍기(INPUT) → 틀리면 RESULT → 다음 사람은 READY
 * 게임 중에 화면을 벗어났다 돌아오면 이어서 한다. 보여주던 중이면 멈춘 색부터, 찍던 중이면 처음부터 다시 찍는다.
 * 문제 출제와 판정은 {@link ColorSequenceJudge}가 하고, 이 화면은 보여주기만 한다.
 */
public class ColorSequenceActivity extends AppCompatActivity {

    private enum Phase { READY, SHOWING, INPUT, RESULT }

    private static final int BEEP_VOLUME = 100;
    private static final int BEEP_MS = 400;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Player> players = new ArrayList<>();

    private ActivityColorsequenceBinding binding;
    private NfcReader reader;
    private RankingStore rankingStore;
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    // "메인으로": 라운드를 끝낼지 묻고 이번 라운드 결과를 보여준 뒤 나간다.
    private RoundExit roundExit;
    private OnBackPressedCallback quitGuard;
    // 그만두기 창. 떠 있는 동안에는 태그를 받지 않아서, 그사이 게임이 끝나 기록되는 일이 없다.
    private AlertDialog quitDialog;

    private Phase phase = Phase.READY;
    private Player player;
    private ColorSequenceJudge judge;
    /** 다음에 보여줄 색의 번호. 멈췄다가 이어서 보여줄 때 쓴다. */
    private int showIndex;
    /** 게임 중에 화면을 벗어나 멈췄는지. 돌아오면 이어서 한다. */
    private boolean paused;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenBars.onWhite(this);
        binding = ActivityColorsequenceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        reader = new NfcReader(this, this::onTag);
        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, rankingId());
        // 게임 중 그만두기(quitGuard)보다 먼저 만들어야 게임 중에는 quitGuard가 뒤로 가기를 받는다.
        roundExit = new RoundExit(this, round, ScoreOrder.HIGHER_IS_BETTER,
                value -> getString(R.string.colorsequence_score, (int) value));

        binding.colorsequenceBtnHelp.setOnClickListener(view -> showHelp());
        binding.colorsequenceBtnPlayers.setOnClickListener(
                view -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.colorsequenceBtnStart.setOnClickListener(view -> startGame());
        binding.colorsequenceBtnNext.setOnClickListener(view -> nextPlayer());
        binding.colorsequenceBtnOverall.setOnClickListener(
                view -> OverallResultActivity.open(this, player.getId()));
        binding.colorsequenceBtnMain.setOnClickListener(view -> roundExit.start());
        binding.colorsequenceBtnExit.setOnClickListener(view -> roundExit.start());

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
        if (phase == Phase.READY) {
            loadReady(); // 플레이어 등록 화면에서 돌아왔을 수 있다.
        }
        if (reader.getStatus() == NfcStatus.READY) {
            reader.start(false); // 찍을 때 나는 시스템 소리가 "찍혔다"는 신호가 된다.
        } else if (needsNfc()) {
            reader.showNfcGuide();
        }
        if (paused) {
            paused = false;
            resumeGame();
        }
    }

    @Override
    protected void onPause() {
        reader.stop();
        if (isPlaying()) {
            // 화면을 벗어나면 보지도 찍지도 못하므로 멈춘다. 판은 그대로 두고 돌아오면 이어서 한다.
            // 보여주던 색은 끝까지 보여주지 못했으므로 showIndex가 그 색에 머물러 있다.
            handler.removeCallbacksAndMessages(null);
            clearColor();
            paused = true;
        }
        super.onPause();
    }

    /** 화면을 벗어났다 돌아왔을 때 이어서 한다. */
    private void resumeGame() {
        if (phase == Phase.SHOWING) {
            binding.colorsequenceTextWarning.setText(R.string.colorsequence_resume_showing);
            if (!isQuitDialogShowing()) { // 그만두기 창이 떠 있으면 창을 닫을 때 이어서 보여준다.
                handler.postDelayed(() -> showColor(showIndex), ColorSequenceConfig.BEFORE_SHOW_MS);
            }
        } else if (phase == Phase.INPUT) {
            // 어디까지 찍었는지 헷갈릴 수 있어 이번 순서를 처음부터 다시 찍는다.
            judge.restartInput();
            reader.resetDuplicateFilter();
            showProgress();
            binding.colorsequenceTextWarning.setText(R.string.colorsequence_resume_input);
        }
    }

    // ---------- 개발용 화면에서 바꾸는 부분 ----------

    /** NFC가 켜져 있어야 시작할 수 있는지. 버튼으로 해 보는 개발용 화면만 false로 바꾼다. */
    boolean needsNfc() {
        return true;
    }

    /** 기록을 저장할 이름. 개발용 화면의 기록이 실제 랭킹에 섞이지 않게 나눈다. */
    String rankingId() {
        return ColorSequenceConfig.GAME_ID;
    }

    // ---------- 준비 ----------

    private void showHelp() {
        GameHelp.show(this, R.string.colorsequence_title, getString(R.string.colorsequence_help));
    }

    private void loadReady() {
        int keep = binding.colorsequenceSpinnerPlayer.getSelectedItemPosition();
        players.clear();
        players.addAll(new PlayerStore(this).playablePlayers()); // 방에서는 각자 자기 폰으로 하므로 자기만 보인다.
        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.getName());
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, R.layout.item_player_spinner, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.colorsequenceSpinnerPlayer.setAdapter(adapter);
        RoomDialogs.lockPlayerChoice(this, binding.colorsequenceSpinnerPlayer); // 방에서는 자기만, 바꿀 수 없다.
        if (keep >= 0 && keep < players.size()) {
            binding.colorsequenceSpinnerPlayer.setSelection(keep);
        }

        boolean hasPlayers = !players.isEmpty();
        show(binding.colorsequenceSpinnerPlayer, hasPlayers);
        show(binding.colorsequenceBtnPlayers, !hasPlayers);
        binding.colorsequenceBtnStart.setEnabled(hasPlayers);
        binding.colorsequenceTextNotice.setText(
                hasPlayers ? "" : getString(R.string.colorsequence_no_players));
    }

    /** 결과를 본 뒤 명단의 다음 사람을 골라 둔다. 마지막 사람이면 처음으로 돌아간다. */
    private void nextPlayer() {
        setPhase(Phase.READY);
        loadReady();
        int index = players.indexOf(player);
        if (index >= 0) {
            binding.colorsequenceSpinnerPlayer.setSelection((index + 1) % players.size());
        }
    }

    // ---------- 게임 ----------

    private void startGame() {
        int index = binding.colorsequenceSpinnerPlayer.getSelectedItemPosition();
        if (index < 0 || index >= players.size()) {
            return;
        }
        if (needsNfc() && reader.getStatus() != NfcStatus.READY) {
            reader.showNfcGuide();
            return;
        }
        Player selected = players.get(index);
        if (round.hasRecord(selected.getId())) {
            // 이번 라운드에 이미 기록이 있는 사람이면 다시 할지 먼저 묻는다.
            ReplayConfirm.show(this, selected.getName(), () -> begin(selected));
        } else {
            begin(selected);
        }
    }

    private void begin(Player selected) {
        player = selected;
        binding.colorsequenceTextPlayer.setText(player.getName());
        binding.colorsequenceTextWarning.setText("");
        clearColor();
        judge = new ColorSequenceJudge(new Random());
        showSequence();
    }

    /** 순서를 보여주기 전에 잠깐 쉬어 준비할 시간을 준다. */
    private void showSequence() {
        setPhase(Phase.SHOWING);
        showGuide(R.string.colorsequence_watch, R.color.app_hint, 16);
        showCount(0);
        showIndex = 0;
        handler.postDelayed(() -> showColor(showIndex), ColorSequenceConfig.BEFORE_SHOW_MS);
    }

    /** index번째 색부터 하나씩 켰다 끈다. 다 보여주면 찍을 차례가 된다. */
    private void showColor(int index) {
        if (index == judge.getSequence().size()) {
            startInput();
            return;
        }
        fillColor(judge.getSequence().get(index));
        showCount(index + 1);
        handler.postDelayed(() -> {
            clearColor();
            showIndex = index + 1; // 끝까지 보여준 색은 이어서 할 때 다시 보여주지 않는다.
        }, ColorSequenceConfig.SHOW_COLOR_MS);
        handler.postDelayed(() -> showColor(index + 1),
                ColorSequenceConfig.SHOW_COLOR_MS + ColorSequenceConfig.SHOW_GAP_MS);
    }

    private void startInput() {
        setPhase(Phase.INPUT);
        binding.colorsequenceTextWarning.setText("");
        // 앞 문제에서 마지막으로 찍은 블록이 이번 문제의 첫 색일 수 있다.
        reader.resetDuplicateFilter();
        // 보던 것을 멈추고 찍을 차례라는 걸 알아채도록 안내를 더 크고 진하게 바꾼다.
        showGuide(R.string.colorsequence_input, R.color.app_blue, 24);
        showProgress();
    }

    // NfcReader가 UI 스레드에서 불러준다.
    private void onTag(String tagId) {
        if (phase != Phase.INPUT || isQuitDialogShowing()) {
            return;
        }
        ColorBlock block = ColorBlock.fromTagId(tagId);
        if (block == null) {
            binding.colorsequenceTextWarning.setText(R.string.colorsequence_unknown_tag);
            return;
        }
        onBlock(block);
    }

    void onBlock(ColorBlock block) {
        if (phase != Phase.INPUT) {
            return; // 순서를 보여주는 동안 찍은 것은 무시한다.
        }
        binding.colorsequenceTextWarning.setText("");
        switch (judge.onBlock(block)) {
            case CORRECT:
                fillColor(block); // 무엇을 찍었는지 보여준다.
                showProgress();
                break;
            case ROUND_CLEARED:
                clearColor();
                beep(ToneGenerator.TONE_PROP_ACK);
                showSequence();
                break;
            case FAILED:
                finishGame(block);
                break;
            default:
                break;
        }
    }

    private void showProgress() {
        showCount(judge.getPosition());
    }

    /** 전체 중 몇 번째인지 "12 / 19"처럼 보여준다. */
    private void showCount(int current) {
        binding.colorsequenceTextCount.setText(BigText.smallTotal(
                getString(R.string.colorsequence_progress, current, judge.getSequence().size()),
                getColor(R.color.app_ink)));
    }

    private void showGuide(@StringRes int text, @ColorRes int color, int sp) {
        binding.colorsequenceTextGuide.setText(text);
        binding.colorsequenceTextGuide.setTextColor(getColor(color));
        binding.colorsequenceTextGuide.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    private void fillColor(ColorBlock block) {
        binding.colorsequenceViewColor.setBackgroundTintList(
                ColorStateList.valueOf(block.getColor()));
    }

    private void clearColor() {
        // 원래 흰 동그라미라 흰 화면에서는 보이지 않는다.
        binding.colorsequenceViewColor.setBackgroundTintList(null);
    }

    // ---------- 결과 ----------

    private void finishGame(ColorBlock tapped) {
        beep(ToneGenerator.TONE_PROP_NACK);
        long score = judge.getScore();
        ColorBlock answer = judge.getSequence().get(judge.getPosition());

        round.record(player, score);

        binding.colorsequenceTextResultPlayer.setText(
                getString(R.string.colorsequence_result, player.getName()));
        binding.colorsequenceTextResultScore.setText(
                BigText.smallUnit(getString(R.string.colorsequence_score, score)));
        binding.colorsequenceTextAnswer.setText(getString(R.string.colorsequence_answer,
                judge.getPosition() + 1, getString(answer.getNameRes()),
                getString(tapped.getNameRes())));
        showLeaderboard();
        setPhase(Phase.RESULT);
    }

    private void showLeaderboard() {
        List<ScoreRecord> board = round.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER);
        StringBuilder text = new StringBuilder();
        int count = Math.min(board.size(), ColorSequenceConfig.LEADERBOARD_SIZE);
        for (int i = 0; i < count; i++) {
            ScoreRecord record = board.get(i);
            text.append(getString(R.string.colorsequence_leaderboard_row,
                    RoundRank.of(board, i), record.getPlayerName(), record.getValue()));
            text.append('\n');
        }
        binding.colorsequenceTextLeaderboard.setText(text.toString().trim());
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        show(binding.colorsequenceLayoutReady, next == Phase.READY);
        show(binding.colorsequenceLayoutPlay, isPlaying());
        show(binding.colorsequenceLayoutResult, next == Phase.RESULT);
        quitGuard.setEnabled(isPlaying());
        binding.getRoot().scrollTo(0, 0);
    }

    private boolean isPlaying() {
        return phase == Phase.SHOWING || phase == Phase.INPUT;
    }

    private void cancelGame() {
        handler.removeCallbacksAndMessages(null);
        setPhase(Phase.READY);
        loadReady();
    }

    private void confirmQuit() {
        if (phase == Phase.SHOWING) {
            // 창에 가려 순서를 놓치지 않도록 멈춘다. "계속하기"를 누르면 멈춘 색부터 이어서 보여준다.
            handler.removeCallbacksAndMessages(null);
            clearColor();
        }
        quitDialog = new AlertDialog.Builder(this)
                .setMessage(R.string.colorsequence_quit_message)
                .setPositiveButton(R.string.colorsequence_quit, (dialog, which) -> {
                    if (isPlaying()) { // 화면을 벗어나면서 이미 취소됐을 수 있다.
                        cancelGame();
                    }
                })
                .setNeutralButton(R.string.colorsequence_quit_round, (dialog, which) -> {
                    // 이번 라운드의 기록을 이전 기록으로 되돌리고 처음 화면으로 돌아간다.
                    round.cancel();
                    cancelGame();
                })
                .setNegativeButton(R.string.colorsequence_quit_cancel, null)
                .setOnDismissListener(dialog -> {
                    if (phase == Phase.SHOWING) { // 그만두지 않고 창을 닫았다.
                        handler.postDelayed(() -> showColor(showIndex),
                                ColorSequenceConfig.BEFORE_SHOW_MS);
                    }
                })
                .show();
        RoomDialogs.hideRoundCancel(this, quitDialog); // 방의 참가자는 라운드를 취소하지 않는다.
    }

    private boolean isQuitDialogShowing() {
        return quitDialog != null && quitDialog.isShowing();
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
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
