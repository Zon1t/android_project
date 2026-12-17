package com.example.minigames;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.core.player.Player;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.ranking.OverallScore;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.ranking.ScoreRecord;
import com.example.minigames.databinding.ActivityOverallResultBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 종합 순위 화면. {@link GameCatalog}의 모든 게임을 라운드별로 점수를 매겨 표로 보여준다.
 * 칸은 사람(종합 순위순), 줄은 라운드(진행한 순서)이고 맨 아래 줄이 합계다.
 * 같은 게임을 두 라운드 했으면 줄도 두 개다. 끝낸 사람이 없는 라운드는 줄이 없다.
 * 계산은 {@link OverallScore}가 한다.
 *
 * <p>게임 결과 화면에서 여는 법 (방금 한 사람의 줄을 굵게 보여준다):
 * <pre>
 * OverallResultActivity.open(this, player.getId());
 * </pre>
 */
public class OverallResultActivity extends AppCompatActivity {

    private static final String EXTRA_PLAYER_ID = "playerId";
    private static final int NO_PLAYER = -1;
    private static final int CELL_PADDING_H_DP = 12;
    private static final int CELL_PADDING_V_DP = 10;
    private static final int CELL_SP = 16;
    // 합계 줄과 머리글 줄의 배경. 반투명 회색이라 밝은 테마와 어두운 테마 모두에서 보인다.
    private static final int HEADER_ROW_COLOR = 0x22888888;

    private ActivityOverallResultBinding binding;
    private int highlightId;

    /** 종합 순위를 연다. 강조할 사람이 없으면 {@link #open(Context)}를 쓴다. */
    public static void open(Context context, int playerId) {
        Intent intent = new Intent(context, OverallResultActivity.class);
        intent.putExtra(EXTRA_PLAYER_ID, playerId);
        context.startActivity(intent);
    }

    public static void open(Context context) {
        context.startActivity(new Intent(context, OverallResultActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityOverallResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        highlightId = getIntent().getIntExtra(EXTRA_PLAYER_ID, NO_PLAYER);
        if (highlightId != NO_PLAYER) {
            // 게임에서 열었으면 게임으로 돌아간다. 메인으로는 게임 화면에서 라운드를 끝내고 나간다.
            binding.overallBtnMain.setText(R.string.overall_btn_back);
            // 게임에서 열었으면 라운드 도중이다. 지우면 진행 중인 라운드 기록까지 사라지므로 지우기는 메인에서만 한다.
            binding.overallBtnClear.setVisibility(View.GONE);
        }
        binding.overallBtnMain.setOnClickListener(v -> finish());
        binding.overallBtnClear.setOnClickListener(v -> confirmClear());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Player> players = new PlayerStore(this).load().getPlayers();
        binding.overallTextEmpty.setVisibility(players.isEmpty() ? View.VISIBLE : View.GONE);
        binding.overallTable.removeAllViews();
        if (players.isEmpty()) {
            return;
        }

        List<Round> rounds = loadRounds();
        List<List<ScoreRecord>> boards = new ArrayList<>();
        for (Round round : rounds) {
            boards.add(round.board);
        }
        showTable(rounds, OverallScore.calculate(players, boards));
    }

    /** 모든 게임의 라운드를 진행한 순서대로 모은다. */
    private List<Round> loadRounds() {
        RankingStore store = new RankingStore(this);
        List<Round> rounds = new ArrayList<>();
        for (GameInfo game : GameCatalog.GAMES) {
            for (List<ScoreRecord> board
                    : store.getRoundLeaderboards(game.getId(), game.getScoreOrder())) {
                if (!board.isEmpty()) { // 참가자를 모두 명단에서 지운 라운드는 뺀다.
                    rounds.add(new Round(game, board));
                }
            }
        }
        // 라운드 번호는 게임에 들어온 시각이라 작을수록 먼저 한 라운드다.
        Collections.sort(rounds, (a, b) -> Long.compare(a.getId(), b.getId()));
        return rounds;
    }

    /** 표의 한 줄이 되는 라운드. */
    private static final class Round {
        final GameInfo game;
        final List<ScoreRecord> board;

        Round(GameInfo game, List<ScoreRecord> board) {
            this.game = game;
            this.board = board;
        }

        long getId() {
            return board.get(0).getRoundId();
        }
    }

    /**
     * 표를 그린다.
     * <pre>
     *              1등   2등   3등
     *              예은  지훈  민수
     * 1. 왕복 달리기  3     2     1
     * 2. 컬링       2     3     1
     * 3. 컬링       2     0     1
     * 합계          7     5     3
     * </pre>
     */
    private void showTable(List<Round> rounds, List<OverallScore.Row> rows) {
        TableRow header = new TableRow(this);
        header.setBackgroundColor(HEADER_ROW_COLOR);
        header.addView(cell(getString(R.string.overall_header_round), false, Gravity.START));
        for (OverallScore.Row row : rows) {
            header.addView(cell(getString(R.string.overall_header_player,
                    row.getRank(), row.getPlayer().getName()), isHighlighted(row), Gravity.CENTER));
        }
        binding.overallTable.addView(header);

        for (int r = 0; r < rounds.size(); r++) {
            TableRow line = new TableRow(this);
            line.addView(cell(getString(R.string.overall_round, r + 1,
                    getString(rounds.get(r).game.getTitleRes())), false, Gravity.START));
            for (OverallScore.Row row : rows) {
                line.addView(cell(String.valueOf(row.getRoundPoints(r)), isHighlighted(row),
                        Gravity.CENTER));
            }
            binding.overallTable.addView(line);
        }

        TableRow total = new TableRow(this);
        total.setBackgroundColor(HEADER_ROW_COLOR);
        total.addView(cell(getString(R.string.overall_total), true, Gravity.START));
        for (OverallScore.Row row : rows) {
            total.addView(cell(String.valueOf(row.getTotal()), true, Gravity.CENTER));
        }
        binding.overallTable.addView(total);
    }

    // 방금 게임을 한 사람의 칸은 굵게 보여준다.
    private boolean isHighlighted(OverallScore.Row row) {
        return row.getPlayer().getId() == highlightId;
    }

    private TextView cell(String text, boolean bold, int gravity) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, CELL_SP);
        view.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setGravity(gravity | Gravity.CENTER_VERTICAL);
        view.setPadding(dp(CELL_PADDING_H_DP), dp(CELL_PADDING_V_DP),
                dp(CELL_PADDING_H_DP), dp(CELL_PADDING_V_DP));
        view.setLayoutParams(new TableRow.LayoutParams(
                TableRow.LayoutParams.WRAP_CONTENT, TableRow.LayoutParams.MATCH_PARENT));
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.overall_clear_message)
                .setPositiveButton(R.string.overall_clear_ok, (dialog, which) -> {
                    RankingStore store = new RankingStore(this);
                    for (GameInfo game : GameCatalog.GAMES) {
                        store.clear(game.getId());
                    }
                    refresh();
                })
                .setNegativeButton(R.string.overall_clear_cancel, null)
                .show();
    }
}
