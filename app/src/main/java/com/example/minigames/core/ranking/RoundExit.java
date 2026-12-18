package com.example.minigames.core.ranking;

import android.content.Context;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.minigames.R;
import com.example.minigames.databinding.DialogRoundResultBinding;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.room.RoomDialogs;
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.room.RoomSync;
import com.example.minigames.databinding.RowRoundResultBinding;

import java.util.List;
import java.util.function.LongFunction;

/**
 * 게임에서 메인으로 나가는 과정. 모든 게임이 같은 모양으로 쓴다.
 * 라운드를 끝낼지 묻고, 이번 라운드 결과를 보여준 뒤 게임 화면을 닫는다.
 * 끝낸 사람이 없으면 보여줄 결과가 없으므로 바로 닫는다.
 *
 * <p>사용법:
 * <pre>
 * // onCreate에서 한 번. 게임 중 그만두기(quitGuard)를 등록하기 전에 만든다.
 * roundExit = new RoundExit(this, round, ScoreOrder.LOWER_IS_BETTER,
 *         value -&gt; getString(R.string.shuttlerun_time, ...)); // 기록을 화면 글자로 바꾸는 방법
 * binding.btnMain.setOnClickListener(view -&gt; roundExit.start());
 * </pre>
 *
 * <p>게임 중이 아닐 때의 뒤로 가기도 여기서 받아 똑같이 묻는다. 나중에 등록한 것이 먼저 불리므로,
 * 게임 중에는 quitGuard가 대신 받는다.
 *
 * <p>라운드를 끝내지 않고 앱을 벗어나면 {@link RoundReminder}가 아직 안 한 사람을 알림으로 알려준다.
 *
 * <p>여러 폰으로 하는 방에서는:
 * <ul>
 *   <li>진행자: 끝낼지 물을 때 아직 안 한 사람을 함께 보여준다. 끝내면 참가자 폰에도 라운드가 끝난다</li>
 *   <li>참가자: 라운드를 끝내지 않고 자기 폰만 메인으로 나간다. 진행자가 라운드를 끝내면
 *       알림 창을 띄우고 메인으로 돌아간다</li>
 * </ul>
 */
public final class RoundExit {

    private final ComponentActivity activity;
    private final GameRound round;
    private final ScoreOrder order;
    private final LongFunction<String> valueText;
    private AlertDialog dialog;

    /**
     * @param order     기록이 클수록 좋은지, 작을수록 좋은지
     * @param valueText 저장한 기록을 화면에 보여줄 글자로 바꾼다. 예: 12340 → "12.34초"
     */
    public RoundExit(@NonNull ComponentActivity activity, @NonNull GameRound round,
                     @NonNull ScoreOrder order, @NonNull LongFunction<String> valueText) {
        this.activity = activity;
        this.round = round;
        this.order = order;
        this.valueText = valueText;
        RoundReminder.start(activity, round, order);
        if (RoomDialogs.isMember(activity)) {
            watchRoundEnd();
        }
        activity.getOnBackPressedDispatcher().addCallback(activity, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                start();
            }
        });
    }

    /** 떠 있는 라운드 알림을 지운다. 메인 화면에 있으면 진행 중인 라운드가 없으므로 메인에서 부른다. */
    public static void dismissReminder(@NonNull Context context) {
        RoundReminder.dismiss(context);
    }

    /** "메인으로"를 눌렀을 때 부른다. 라운드를 끝낼지 묻는다. */
    public void start() {
        if (isShowing()) {
            return; // 버튼을 빠르게 두 번 눌러도 창은 하나만 띄운다.
        }
        boolean member = RoomDialogs.isMember(activity);
        dialog = new AlertDialog.Builder(activity)
                .setMessage(member ? activity.getString(R.string.room_exit_member_message) : exitMessage())
                .setPositiveButton(member ? R.string.room_exit_member_ok : R.string.ranking_exit_ok,
                        (d, which) -> showResult())
                .setNegativeButton(R.string.ranking_exit_cancel, null)
                .show();
    }

    // 방의 진행자에게는 아직 안 한 사람을 함께 보여준다. 끝내면 그 사람들은 이번 라운드를 할 수 없다.
    private String exitMessage() {
        String message = activity.getString(R.string.ranking_exit_message);
        if (!RoomSession.isHost(activity)) {
            return message;
        }
        List<String> remaining = RoundRemaining.names(
                new PlayerStore(activity).load().getPlayers(), round.getLeaderboard(order)); // 방 참가자 전체
        if (remaining.isEmpty()) {
            return message;
        }
        return message + "\n\n" + activity.getString(R.string.room_exit_remaining,
                String.join(", ", remaining));
    }

    // 참가자 폰: 진행자가 이 라운드를 끝내면 알리고 메인으로 돌아간다. 화면이 보일 때만 확인한다.
    private void watchRoundEnd() {
        Runnable check = () -> {
            boolean ended = RoomSession.getOpenRound(activity) != round.getRoundId();
            if (ended && !activity.isFinishing()) {
                if (dialog != null) {
                    dialog.dismiss();
                }
                dialog = new AlertDialog.Builder(activity)
                        .setMessage(R.string.room_round_ended)
                        .setPositiveButton(R.string.room_ok, (d, which) -> activity.finish())
                        .setCancelable(false)
                        .show();
            }
        };
        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner owner) {
                RoomSync.addListener(check);
                check.run(); // 화면을 떠난 사이에 끝났을 수 있다.
            }

            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                RoomSync.removeListener(check);
            }
        });
    }

    /** 창이 떠 있는지. 태그를 찍으면 바로 시작하는 게임은 이때 찍은 태그를 무시해야 한다. */
    public boolean isShowing() {
        return dialog != null && dialog.isShowing();
    }

    private void showResult() {
        List<ScoreRecord> board = round.getLeaderboard(order);
        if (board.isEmpty()) {
            activity.finish();
            return;
        }
        DialogRoundResultBinding result =
                DialogRoundResultBinding.inflate(activity.getLayoutInflater());
        for (int i = 0; i < board.size(); i++) {
            ScoreRecord record = board.get(i);
            RowRoundResultBinding row = RowRoundResultBinding.inflate(
                    activity.getLayoutInflater(), result.roundResultTable, true);
            row.roundResultRank.setText(
                    activity.getString(R.string.ranking_round_rank, RoundRank.of(board, i)));
            row.roundResultName.setText(record.getPlayerName());
            row.roundResultValue.setText(valueText.apply(record.getValue()));
        }
        dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.ranking_round_title)
                .setView(result.getRoot())
                .setPositiveButton(R.string.ranking_round_main, (d, which) -> activity.finish())
                .setCancelable(false) // 이미 끝내기로 했으므로 게임으로 돌아가지 않는다.
                .show();
    }
}
