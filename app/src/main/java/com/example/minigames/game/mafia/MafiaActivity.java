package com.example.minigames.game.mafia;

import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.databinding.ActivityMafiaBinding;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 마피아 화면. 폰 한 대가 사회자를 대신한다.
 *
 * <p>진행: 참가자 확인 → 폰을 돌려 역할 확인 → 밤(눈 감고 음성 안내) → 아침 → 투표 → 다시 밤 ...
 *
 * <p>화면에는 세 가지 모양만 있다: 준비, 안내(message), 번호 고르기(choice).
 */
public class MafiaActivity extends AppCompatActivity {

    private interface OnChosen {
        /** @param target 고른 사람. "처형 없음"이면 null. */
        void onChosen(MafiaPlayer target);
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private ActivityMafiaBinding binding;
    private Narrator narrator;
    private OnBackPressedCallback quitGuard;

    private List<Player> players = Collections.emptyList();
    private MafiaGame game;
    /** 번호 고르기 화면에서 지금 선택된 사람. */
    private MafiaPlayer selected;

    /** 지금 진행 중인 단계. 전화 등으로 화면을 벗어났다 돌아오면 이 단계를 처음부터 다시 한다. */
    private Runnable currentStep;
    private boolean interrupted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMafiaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        // 음량 버튼이 벨소리가 아니라 안내 음성 크기를 바꾸게 한다.
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        binding.mafiaTextVoice.setText(R.string.mafia_voice_loading);
        narrator = new Narrator(this, () -> binding.mafiaTextVoice.setText(narrator.isAvailable()
                ? R.string.mafia_voice_ready : R.string.mafia_voice_missing));

        binding.mafiaBtnPlayers.setOnClickListener(
                view -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.mafiaBtnStart.setOnClickListener(view -> startGame());

        quitGuard = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                confirmQuit();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, quitGuard);

        showSetup();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentStep == null) {
            loadPlayers(); // 플레이어 등록 화면에서 돌아왔을 수 있다.
        } else if (interrupted) {
            currentStep.run();
        }
        interrupted = false;
    }

    @Override
    protected void onPause() {
        interrupted = true;
        stopWaiting();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        narrator.shutdown();
        super.onDestroy();
    }

    // ---------- 준비 ----------

    private void showSetup() {
        stopWaiting();
        currentStep = null;
        game = null;
        showLayout(binding.mafiaLayoutSetup);
        quitGuard.setEnabled(false);
        loadPlayers();
    }

    private void loadPlayers() {
        players = new PlayerStore(this).load().getPlayers();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            text.append(getString(R.string.mafia_player, i + 1, players.get(i).getName()));
            text.append('\n');
        }
        boolean enough = players.size() >= MafiaConfig.MIN_PLAYERS;
        if (!enough) {
            text.append(getString(R.string.mafia_need_players, MafiaConfig.MIN_PLAYERS));
        }
        binding.mafiaTextPlayers.setText(text.toString().trim());
        binding.mafiaBtnStart.setEnabled(enough);
    }

    private void startGame() {
        List<String> names = new ArrayList<>();
        for (Player player : players) {
            names.add(player.getName());
        }
        game = new MafiaGame(names, RoleDealer.deal(names.size(), random));
        quitGuard.setEnabled(true);
        runStep(() -> passPhoneTo(0));
    }

    // ---------- 역할 확인 ----------

    private void passPhoneTo(int index) {
        MafiaPlayer player = game.getPlayers().get(index);
        showMessage(getString(R.string.mafia_pass_title, player.getNumber(), player.getName()),
                getString(R.string.mafia_pass_body),
                R.string.mafia_show_role, () -> showRole(index));
    }

    /** 단계로 등록하지 않는다. 화면을 벗어났다 돌아오면 역할이 가려진 화면부터 다시 시작한다. */
    private void showRole(int index) {
        Role role = game.getPlayers().get(index).getRole();
        boolean last = index == game.getPlayers().size() - 1;
        showMessage(getString(roleName(role)), getString(roleDescription(role)),
                R.string.mafia_hide_role,
                () -> runStep(last ? this::placePhone : () -> passPhoneTo(index + 1)));
    }

    private void placePhone() {
        showMessage(getString(R.string.mafia_place_title), getString(R.string.mafia_place_body),
                R.string.mafia_start_night, () -> runStep(this::startNight));
    }

    // ---------- 밤 ----------

    private void startNight() {
        showNight();
        narrator.speak(getString(R.string.mafia_say_night),
                () -> waitThen(MafiaConfig.EYES_CLOSE_MS, () -> runStep(this::wakeRole)));
    }

    /** 이번 차례인 역할을 깨워 대상을 고르게 한다. */
    private void wakeRole() {
        MafiaGame.Phase phase = game.getPhase();
        if (!game.hasLivingActor()) {
            // 이 역할이 죽었다는 것을 들키지 않도록 똑같이 안내하고 고르는 척 기다린다.
            showNight();
            narrator.speak(getString(wakeText(phase)),
                    () -> waitThen(randomWait(), () -> finishTurn(phase, null)));
            return;
        }
        showChoice(choiceTitle(phase), false, target -> {
            if (phase == MafiaGame.Phase.POLICE) {
                runStep(() -> showInvestigation(target));
            } else {
                finishTurn(phase, target);
            }
        });
        narrator.speak(getString(wakeText(phase)), () -> { });
    }

    /** 조사 결과는 경찰만 봐야 하므로 소리로 읽지 않는다. */
    private void showInvestigation(MafiaPlayer target) {
        int result = target.getRole() == Role.MAFIA
                ? R.string.mafia_is_mafia : R.string.mafia_is_not_mafia;
        showMessage(getString(R.string.mafia_player, target.getNumber(), target.getName()),
                getString(result), R.string.mafia_ok,
                () -> finishTurn(MafiaGame.Phase.POLICE, target));
    }

    private void finishTurn(MafiaGame.Phase phase, MafiaPlayer target) {
        game.choose(target);
        runStep(() -> closeEyes(phase));
    }

    private void closeEyes(MafiaGame.Phase phase) {
        showNight();
        narrator.speak(getString(sleepText(phase)), () -> waitThen(MafiaConfig.EYES_CLOSE_MS,
                () -> runStep(game.getPhase() == MafiaGame.Phase.MORNING
                        ? this::announceMorning : this::wakeRole)));
    }

    /** 다음 안내를 기다리는 밤 화면. 누가 무엇을 골랐는지 남지 않는다. */
    private void showNight() {
        showMessage(getString(R.string.mafia_night_title, game.getDay()),
                getString(R.string.mafia_night_body), 0, null);
    }

    // ---------- 낮 ----------

    private void announceMorning() {
        MafiaPlayer dead = game.getLastDeath();
        String result = dead == null ? getString(R.string.mafia_nobody_died)
                : getString(R.string.mafia_died, dead.getNumber(), dead.getName());
        showMessage(getString(R.string.mafia_morning_title, game.getDay()), result,
                R.string.mafia_next, this::goNext);
        narrator.speak(getString(R.string.mafia_say_morning, result), () -> { });
    }

    private void vote() {
        showChoice(R.string.mafia_choose_vote, true, target -> {
            game.choose(target);
            runStep(this::announceVerdict);
        });
        narrator.speak(getString(R.string.mafia_say_vote), () -> { });
    }

    private void announceVerdict() {
        MafiaPlayer dead = game.getLastDeath();
        String result = dead == null ? getString(R.string.mafia_nobody_executed)
                : getString(R.string.mafia_executed, dead.getNumber(), dead.getName());
        showMessage(getString(R.string.mafia_verdict_title), result,
                R.string.mafia_next, this::goNext);
        narrator.speak(result, () -> { });
    }

    private void goNext() {
        game.next();
        switch (game.getPhase()) {
            case VOTE:
                runStep(this::vote);
                break;
            case MAFIA:
                runStep(this::startNight);
                break;
            default:
                runStep(this::showResult);
                break;
        }
    }

    private void showResult() {
        String winner = getString(game.getWinner() == MafiaGame.Winner.MAFIA
                ? R.string.mafia_win_mafia : R.string.mafia_win_citizens);
        StringBuilder roles = new StringBuilder();
        for (MafiaPlayer player : game.getPlayers()) {
            roles.append(getString(R.string.mafia_result_row, player.getNumber(),
                    player.getName(), getString(roleName(player.getRole()))));
            roles.append('\n');
        }
        showMessage(winner, roles.toString().trim(), R.string.mafia_finish, this::showSetup);
        quitGuard.setEnabled(false);
        narrator.speak(winner, () -> { });
    }

    // ---------- 화면 모양 ----------

    /** @param button 버튼 글자. 0이면 버튼을 숨긴다. */
    private void showMessage(String title, String body, @StringRes int button, Runnable onClick) {
        showLayout(binding.mafiaLayoutMessage);
        binding.mafiaTextTitle.setText(title);
        binding.mafiaTextBody.setText(body);
        binding.mafiaBtnNext.setVisibility(button == 0 ? View.GONE : View.VISIBLE);
        if (button != 0) {
            binding.mafiaBtnNext.setText(button);
            binding.mafiaBtnNext.setOnClickListener(view -> onClick.run());
        }
    }

    /** 번호를 누르면 선택되고, "결정"을 눌러야 확정된다. 잘못 눌러도 다시 고를 수 있다. */
    private void showChoice(@StringRes int title, boolean allowNone, OnChosen onChosen) {
        showLayout(binding.mafiaLayoutChoice);
        binding.mafiaTextChoice.setText(title);
        binding.mafiaBtnConfirm.setEnabled(false);
        binding.mafiaBtnConfirm.setOnClickListener(view -> onChosen.onChosen(selected));
        binding.mafiaBtnNone.setVisibility(allowNone ? View.VISIBLE : View.GONE);
        binding.mafiaBtnNone.setOnClickListener(view -> onChosen.onChosen(null));

        selected = null;
        binding.mafiaListTargets.removeAllViews();
        for (MafiaPlayer target : game.getTargets()) {
            MaterialButton button = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setText(getString(R.string.mafia_player, target.getNumber(), target.getName()));
            button.setCheckable(true);
            button.setSoundEffectsEnabled(false); // 터치 소리로 고르는 사람이 들키지 않게 한다.
            button.setOnClickListener(view -> select(target, button));
            binding.mafiaListTargets.addView(button, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void select(MafiaPlayer target, MaterialButton button) {
        for (int i = 0; i < binding.mafiaListTargets.getChildCount(); i++) {
            ((MaterialButton) binding.mafiaListTargets.getChildAt(i)).setChecked(false);
        }
        button.setChecked(true);
        selected = target;
        binding.mafiaBtnConfirm.setEnabled(true);
    }

    private void showLayout(View layout) {
        binding.mafiaLayoutSetup.setVisibility(View.GONE);
        binding.mafiaLayoutMessage.setVisibility(View.GONE);
        binding.mafiaLayoutChoice.setVisibility(View.GONE);
        layout.setVisibility(View.VISIBLE);
        binding.getRoot().scrollTo(0, 0);
    }

    private void confirmQuit() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.mafia_quit_message)
                .setPositiveButton(R.string.mafia_quit, (dialog, which) -> showSetup())
                .setNegativeButton(R.string.mafia_quit_cancel, null)
                .show();
    }

    // ---------- 단계 진행 ----------

    private void runStep(Runnable step) {
        stopWaiting();
        currentStep = step;
        step.run();
    }

    private void waitThen(long delayMs, Runnable next) {
        handler.postDelayed(next, delayMs);
    }

    private void stopWaiting() {
        handler.removeCallbacksAndMessages(null);
        narrator.stop();
    }

    private long randomWait() {
        int range = (int) (MafiaConfig.DEAD_ROLE_WAIT_MAX_MS - MafiaConfig.DEAD_ROLE_WAIT_MIN_MS);
        return MafiaConfig.DEAD_ROLE_WAIT_MIN_MS + random.nextInt(range);
    }

    // ---------- 역할별 글자 ----------

    @StringRes
    private static int roleName(Role role) {
        switch (role) {
            case MAFIA:
                return R.string.mafia_role_mafia;
            case DOCTOR:
                return R.string.mafia_role_doctor;
            case POLICE:
                return R.string.mafia_role_police;
            default:
                return R.string.mafia_role_citizen;
        }
    }

    @StringRes
    private static int roleDescription(Role role) {
        switch (role) {
            case MAFIA:
                return R.string.mafia_desc_mafia;
            case DOCTOR:
                return R.string.mafia_desc_doctor;
            case POLICE:
                return R.string.mafia_desc_police;
            default:
                return R.string.mafia_desc_citizen;
        }
    }

    @StringRes
    private static int choiceTitle(MafiaGame.Phase phase) {
        switch (phase) {
            case MAFIA:
                return R.string.mafia_choose_mafia;
            case DOCTOR:
                return R.string.mafia_choose_doctor;
            default:
                return R.string.mafia_choose_police;
        }
    }

    @StringRes
    private static int wakeText(MafiaGame.Phase phase) {
        switch (phase) {
            case MAFIA:
                return R.string.mafia_say_wake_mafia;
            case DOCTOR:
                return R.string.mafia_say_wake_doctor;
            default:
                return R.string.mafia_say_wake_police;
        }
    }

    @StringRes
    private static int sleepText(MafiaGame.Phase phase) {
        switch (phase) {
            case MAFIA:
                return R.string.mafia_say_sleep_mafia;
            case DOCTOR:
                return R.string.mafia_say_sleep_doctor;
            default:
                return R.string.mafia_say_sleep_police;
        }
    }
}
