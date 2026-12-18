package com.example.minigames.game.colormatch;

import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.Html;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.OnBackPressedCallback;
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
import com.example.minigames.databinding.ActivityColormatchBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 색깔 맞추기 화면. 글자의 뜻이 아니라 글자 색과 같은 색깔 블록을 찍는다.
 *
 * <p>진행: 준비(READY) → 시작 버튼 → 카운트다운(COUNTDOWN) → 게임(PLAYING) → 시간 끝 → 결과(RESULT)
 * 판정은 {@link ColorMatchGame}이 하고, 이 화면은 보여주기만 한다.
 */
public class ColorMatchActivity extends AppCompatActivity {

    private enum Phase { READY, COUNTDOWN, PLAYING, RESULT }

    private static final int TONE_VOLUME = 100;
    private static final int TONE_SHORT_MS = 120;
    private static final int TONE_END_MS = 600;
    // 태그가 찍혔다는 걸 손으로도 알 수 있게 진동한다. 틀리면 조금 길게.
    private static final long VIBRATE_CORRECT_MS = 40;
    private static final long VIBRATE_WRONG_MS = 150;
    private static final long ONE_SECOND_MS = 1_000;
    private static final float REMAINING_UNIT_SIZE = 0.46f; // 남은 시간에서 "초"의 크기
    // 흰 바탕에서 노란 글자가 잘 안 보여서, 노랑에만 두르는 그림자.
    private static final float YELLOW_SHADOW_RADIUS = 6;
    private static final int YELLOW_SHADOW_COLOR = 0x99000000;

    private ActivityColormatchBinding binding;
    private NfcReader reader;
    private RankingStore rankingStore;
    // 이번 라운드. 이 화면에 들어올 때 시작한다. 기록을 저장하고, "라운드 전체 취소"로 되돌린다.
    private GameRound round;
    // "메인으로": 라운드를 끝낼지 묻고 이번 라운드 결과를 보여준 뒤 나간다.
    private RoundExit roundExit;
    // 그만두기 창. 떠 있는 동안에는 태그를 받지 않고, 그사이 끝난 판은 창을 닫을 때까지 저장을 미룬다.
    private AlertDialog quitDialog;
    private boolean finishPending;
    private OnBackPressedCallback quitGuard;
    private ToneGenerator tone;

    private final List<Player> players = new ArrayList<>();
    private Phase phase = Phase.READY;
    private ColorMatchGame game;
    private Player challenger;
    private int countdownLeft;
    /** 화면을 벗어나 게임을 취소했는지. 돌아왔을 때 취소 안내가 지워지지 않게 한다. */
    private boolean interrupted;

    // 게임 중 남은 시간을 고치고, 시간이 끝났는지 확인한다.
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.elapsedRealtime();
            if (game.isOver(now)) {
                if (isQuitDialogShowing()) {
                    finishPending = true; // 창에서 고를 때까지 저장을 미룬다.
                    return;
                }
                finishGame();
                return;
            }
            showStatus(now);
            binding.getRoot().postDelayed(this, ColorMatchConfig.TIMER_TICK_MS);
        }
    };

    // 3, 2, 1을 센 뒤 게임을 시작한다.
    private final Runnable countdown = new Runnable() {
        @Override
        public void run() {
            if (countdownLeft == 0) {
                startGame();
                return;
            }
            binding.colormatchTextWord.setText(String.valueOf(countdownLeft));
            countdownLeft--;
            binding.getRoot().postDelayed(this, ONE_SECOND_MS);
        }
    };

    private final Runnable clearFeedback = () -> binding.colormatchTextFeedback.setText("");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenBars.onWhite(this);
        binding = ActivityColormatchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        reader = new NfcReader(this, this::onTag);
        rankingStore = new RankingStore(this);
        round = new GameRound(rankingStore, ColorMatchConfig.GAME_ID);
        // 게임 중 그만두기(quitGuard)보다 먼저 만들어야 게임 중에는 quitGuard가 뒤로 가기를 받는다.
        roundExit = new RoundExit(this, round, ScoreOrder.HIGHER_IS_BETTER,
                value -> getString(R.string.colormatch_result_score, (int) value));
        tone = createTone();

        long seconds = ColorMatchConfig.DURATION_MS / ONE_SECOND_MS;
        binding.colormatchTextRule.setText(Html.fromHtml(
                getString(R.string.colormatch_rule, (int) seconds), Html.FROM_HTML_MODE_LEGACY));
        binding.colormatchBtnHelp.setOnClickListener(v -> showHelp());
        binding.colormatchBtnRegisterPlayers.setOnClickListener(
                v -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.colormatchBtnStart.setOnClickListener(v -> startOrAskReplay());
        binding.colormatchBtnNext.setOnClickListener(v -> nextChallenger());
        binding.colormatchBtnOverall.setOnClickListener(
                v -> OverallResultActivity.open(this, challenger.getId()));
        binding.colormatchBtnMain.setOnClickListener(v -> roundExit.start());
        binding.colormatchBtnExit.setOnClickListener(v -> roundExit.start());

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
        // 플레이어 등록 화면에서 돌아왔을 수 있으니 명단을 다시 읽는다.
        if (phase == Phase.READY && !interrupted) {
            loadPlayers();
        }
        interrupted = false;
        if (reader.getStatus() == NfcStatus.READY) {
            reader.start(true); // 시스템 소리 대신 정답/오답 소리를 직접 낸다.
        } else {
            reader.showNfcGuide();
        }
    }

    @Override
    protected void onPause() {
        reader.stop();
        if (phase == Phase.COUNTDOWN || phase == Phase.PLAYING) {
            // 화면을 벗어나면 태그를 읽을 수 없으므로 이번 판은 취소한다. 기록도 남기지 않는다.
            finishPending = false;
            if (quitDialog != null) {
                quitDialog.dismiss();
            }
            setPhase(Phase.READY);
            loadPlayers();
            show(binding.colormatchTextStopped, true);
            interrupted = true;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopTimers();
        if (tone != null) {
            tone.release();
        }
        super.onDestroy();
    }

    // ---------- 태그 ----------

    // NfcReader가 UI 스레드에서 불러준다.
    private void onTag(String tagId) {
        if (phase != Phase.PLAYING || isQuitDialogShowing()) {
            return; // 그만두기 창이 떠 있는 동안 찍은 태그는 세지 않는다.
        }
        ColorBlock block = ColorBlock.fromTagId(tagId);
        if (block == null) {
            showFeedback(getString(R.string.colormatch_not_block), getColor(android.R.color.darker_gray));
            return;
        }
        long now = SystemClock.elapsedRealtime();
        switch (game.answer(block, now)) {
            case CORRECT:
                beep(ToneGenerator.TONE_PROP_ACK, TONE_SHORT_MS);
                vibrate(VIBRATE_CORRECT_MS);
                showFeedback(getString(R.string.colormatch_correct), ColorBlock.GREEN.getColor());
                showQuestion();
                showStatus(now);
                break;
            case WRONG:
                beep(ToneGenerator.TONE_PROP_NACK, TONE_SHORT_MS);
                vibrate(VIBRATE_WRONG_MS);
                showFeedback(getString(R.string.colormatch_wrong), ColorBlock.RED.getColor());
                showQuestion();
                showStatus(now);
                break;
            default:
                break; // 시간이 끝난 직후의 태그는 무시한다.
        }
    }

    // ---------- 준비 ----------

    private void showHelp() {
        GameHelp.show(this, R.string.colormatch_title, getString(R.string.colormatch_help,
                ColorMatchConfig.COUNTDOWN_SECONDS, ColorMatchConfig.DURATION_MS / ONE_SECOND_MS));
    }

    private void loadPlayers() {
        int keep = binding.colormatchSpinnerPlayer.getSelectedItemPosition();
        players.clear();
        players.addAll(new PlayerStore(this).playablePlayers()); // 방에서는 각자 자기 폰으로 하므로 자기만 보인다.

        List<String> names = new ArrayList<>();
        for (Player p : players) {
            names.add(p.getName());
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, R.layout.item_player_spinner, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.colormatchSpinnerPlayer.setAdapter(adapter);
        RoomDialogs.lockPlayerChoice(this, binding.colormatchSpinnerPlayer); // 방에서는 자기만, 바꿀 수 없다.
        if (keep >= 0 && keep < players.size()) {
            binding.colormatchSpinnerPlayer.setSelection(keep);
        }

        boolean hasPlayers = !players.isEmpty();
        show(binding.colormatchSpinnerPlayer, hasPlayers);
        show(binding.colormatchBtnStart, hasPlayers);
        show(binding.colormatchTextNoPlayers, !hasPlayers);
        show(binding.colormatchTextStopped, false);
        show(binding.colormatchBtnRegisterPlayers, !hasPlayers);
    }

    private Player selectedPlayer() {
        int index = binding.colormatchSpinnerPlayer.getSelectedItemPosition();
        if (index < 0 || index >= players.size()) {
            return null;
        }
        return players.get(index);
    }

    /** 결과를 본 뒤 명단의 다음 사람을 골라 둔다. 마지막 사람이면 처음으로 돌아간다. */
    private void nextChallenger() {
        setPhase(Phase.READY);
        loadPlayers();
        int index = players.indexOf(challenger);
        if (index >= 0 && !players.isEmpty()) {
            binding.colormatchSpinnerPlayer.setSelection((index + 1) % players.size());
        }
    }

    // ---------- 게임 ----------

    /** 이번 라운드에 이미 한 사람이면 다시 할지 먼저 묻는다. 이전 라운드 기록은 상관없다. */
    private void startOrAskReplay() {
        Player selected = selectedPlayer();
        if (selected != null && round.hasRecord(selected.getId())) {
            ReplayConfirm.show(this, selected.getName(), this::startCountdown);
        } else {
            startCountdown();
        }
    }

    private void startCountdown() {
        challenger = selectedPlayer();
        if (challenger == null) {
            return;
        }
        game = new ColorMatchGame(new QuestionGenerator(new Random()), ColorMatchConfig.DURATION_MS);
        countdownLeft = ColorMatchConfig.COUNTDOWN_SECONDS;
        setPhase(Phase.COUNTDOWN);
        binding.colormatchTextWord.setTextColor(binding.colormatchTextPlayingPlayer.getCurrentTextColor());
        binding.colormatchTextWord.setShadowLayer(0, 0, 0, 0);
        binding.colormatchBarRemaining.setMax((int) ColorMatchConfig.DURATION_MS);
        showStatus(ColorMatchConfig.DURATION_MS, 0);
        binding.getRoot().post(countdown);
    }

    private void startGame() {
        long now = SystemClock.elapsedRealtime();
        game.start(now);
        // 카운트다운 중에 찍은 태그가 첫 문제를 막지 않도록 중복 기록을 지운다.
        reader.resetDuplicateFilter();
        setPhase(Phase.PLAYING);
        showQuestion();
        showStatus(now);
        binding.getRoot().post(tick);
    }

    private void showQuestion() {
        ColorQuestion q = game.getCurrent();
        binding.colormatchTextWord.setText(q.word.getNameRes());
        binding.colormatchTextWord.setTextColor(q.ink.getColor());
        binding.colormatchTextWord.setShadowLayer(
                q.ink == ColorBlock.YELLOW ? YELLOW_SHADOW_RADIUS : 0, 0, 0, YELLOW_SHADOW_COLOR);
    }

    private void showStatus(long now) {
        showStatus(game.getRemainingMs(now), game.getScore());
    }

    private void showStatus(long remainingMs, int score) {
        binding.colormatchTextRemaining.setText(BigText.smallUnit(
                getString(R.string.colormatch_remaining, formatSeconds(remainingMs)), REMAINING_UNIT_SIZE));
        binding.colormatchBarRemaining.setProgress((int) remainingMs);
        binding.colormatchTextScore.setText(
                BigText.smallUnit(getString(R.string.colormatch_result_score, score)));
    }

    private void showFeedback(String text, int color) {
        binding.colormatchTextFeedback.setText(text);
        binding.colormatchTextFeedback.setTextColor(color);
        binding.getRoot().removeCallbacks(clearFeedback);
        binding.getRoot().postDelayed(clearFeedback, ColorMatchConfig.FEEDBACK_MS);
    }

    private void finishGame() {
        beep(ToneGenerator.TONE_PROP_BEEP2, TONE_END_MS);
        int score = game.getScore();
        round.record(challenger, score);

        binding.colormatchTextResultPlayer.setText(
                getString(R.string.colormatch_result, challenger.getName()));
        binding.colormatchTextResultScore.setText(
                BigText.smallUnit(getString(R.string.colormatch_result_score, score)));
        binding.colormatchTextResultDetail.setText(getString(R.string.colormatch_result_detail,
                game.getCorrectCount(), game.getWrongCount()));
        showLeaderboard();
        setPhase(Phase.RESULT);
    }

    // 이번 라운드의 순위.
    private void showLeaderboard() {
        List<ScoreRecord> board = round.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER);
        StringBuilder text = new StringBuilder();
        int count = Math.min(board.size(), ColorMatchConfig.LEADERBOARD_SIZE);
        for (int i = 0; i < count; i++) {
            ScoreRecord r = board.get(i);
            if (i > 0) {
                text.append('\n');
            }
            text.append(getString(R.string.colormatch_leaderboard_row,
                    RoundRank.of(board, i), r.getPlayerName(), (int) r.getValue()));
        }
        binding.colormatchTextLeaderboard.setText(text.toString());
    }

    // 지금까지만 기록하고 멈추거나, 이번 라운드(이 화면에 들어온 뒤)의 기록을 모두 취소한다.
    private void confirmQuit() {
        quitDialog = new AlertDialog.Builder(this)
                .setMessage(R.string.colormatch_quit_message)
                .setPositiveButton(R.string.colormatch_quit, (dialog, which) -> {
                    finishPending = false; // 창이 떠 있는 동안 끝난 판도 저장하지 않는다.
                    setPhase(Phase.READY);
                    loadPlayers();
                })
                .setNeutralButton(R.string.colormatch_quit_round, (dialog, which) -> {
                    finishPending = false;
                    round.cancel();
                    setPhase(Phase.READY);
                    loadPlayers();
                })
                .setNegativeButton(R.string.colormatch_quit_cancel, null)
                // "계속하기"를 누르거나 창 밖을 눌러 닫으면, 그사이 끝난 판을 이제 저장한다.
                .setOnDismissListener(dialog -> {
                    if (finishPending) {
                        finishPending = false;
                        finishGame();
                    }
                })
                .show();
        RoomDialogs.hideRoundCancel(this, quitDialog); // 방의 참가자는 라운드를 취소하지 않는다.
    }

    private boolean isQuitDialogShowing() {
        return quitDialog != null && quitDialog.isShowing();
    }

    // ---------- 공통 ----------

    private void setPhase(Phase next) {
        phase = next;
        stopTimers();
        boolean inGame = next == Phase.COUNTDOWN || next == Phase.PLAYING;
        show(binding.colormatchLayoutReady, next == Phase.READY);
        show(binding.colormatchLayoutPlaying, inGame);
        show(binding.colormatchLayoutResult, next == Phase.RESULT);
        quitGuard.setEnabled(inGame);
        binding.colormatchTextFeedback.setText("");
        if (inGame) {
            binding.colormatchTextPlayingPlayer.setText(
                    getString(R.string.colormatch_playing_player, challenger.getName()));
        }
    }

    private void stopTimers() {
        binding.getRoot().removeCallbacks(tick);
        binding.getRoot().removeCallbacks(countdown);
        binding.getRoot().removeCallbacks(clearFeedback);
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 12345ms → "12.4". 남은 시간이므로 올림해서 0.0초가 되기 전에 끝나 보이지 않게 한다. */
    private static String formatSeconds(long ms) {
        long tenths = (ms + 99) / 100;
        return (tenths / 10) + "." + (tenths % 10);
    }

    private static ToneGenerator createTone() {
        try {
            return new ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME);
        } catch (RuntimeException e) {
            return null; // 소리를 낼 수 없어도 게임은 계속한다.
        }
    }

    private void beep(int toneType, int durationMs) {
        if (tone != null) {
            tone.startTone(toneType, durationMs);
        }
    }

    private void vibrate(long ms) {
        Vibrator vibrator = getSystemService(Vibrator.class);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(ms); // 안드로이드 8 미만은 예전 방법만 있다.
        }
    }
}
