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
import java.util.List;

/**
 * 종합 순위 화면. {@link GameCatalog}의 모든 게임 순위를 점수로 바꿔 더해 표로 보여준다.
 * 칸은 사람(종합 순위순), 줄은 게임이고 맨 아래 줄이 합계다. 게임 점수는 모든 라운드의 순위 점수를 더한 값이다.
 * 아직 아무도 안 한 게임은 줄이 없다.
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
        binding.overallBtnMain.setOnClickListener(v -> goToMain());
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

        // 게임마다 모든 라운드의 순위표를 넘긴다. 라운드마다 점수를 매겨 더한다.
        RankingStore store = new RankingStore(this);
        List<List<List<ScoreRecord>>> gameRounds = new ArrayList<>();
        for (GameInfo game : GameCatalog.GAMES) {
            gameRounds.add(store.getRoundLeaderboards(game.getId(), game.getScoreOrder()));
        }
        showTable(OverallScore.calculate(players, gameRounds));
    }

    /**
     * 표를 그린다.
     * <pre>
     *            1위   2위   3위
     *            예은  지훈  민수
     * 왕복 달리기   4     3     2
     * 컬링         3     4     0
     * ...
     * 합계         7     7     2
     * </pre>
     */
    private void showTable(List<OverallScore.Row> rows) {
        TableRow header = new TableRow(this);
        header.setBackgroundColor(HEADER_ROW_COLOR);
        header.addView(cell(getString(R.string.overall_header_game), false, Gravity.START));
        for (OverallScore.Row row : rows) {
            header.addView(cell(getString(R.string.overall_header_player,
                    row.getRank(), row.getPlayer().getName()), isHighlighted(row), Gravity.CENTER));
        }
        binding.overallTable.addView(header);

        for (int g = 0; g < GameCatalog.GAMES.size(); g++) {
            if (!anyonePlayed(rows, g)) {
                continue; // 아직 아무도 안 한 게임은 줄을 만들지 않는다.
            }
            TableRow line = new TableRow(this);
            line.addView(cell(getString(GameCatalog.GAMES.get(g).getTitleRes()), false, Gravity.START));
            for (OverallScore.Row row : rows) {
                line.addView(cell(String.valueOf(row.getGamePoints(g)), isHighlighted(row),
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

    // 기록이 있는 사람은 최소 1점이므로, 모두 0점이면 아무도 안 한 게임이다.
    private static boolean anyonePlayed(List<OverallScore.Row> rows, int gameIndex) {
        for (OverallScore.Row row : rows) {
            if (row.getGamePoints(gameIndex) > 0) {
                return true;
            }
        }
        return false;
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

    // 게임 화면을 거쳐 왔어도 한 번에 메인으로 돌아간다.
    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
