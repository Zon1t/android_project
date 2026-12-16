package com.example.minigames;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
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
 * 종합 순위 화면. {@link GameCatalog}의 모든 게임 순위를 점수로 바꿔 더해 보여준다.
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
    private static final int ROW_GAP_DP = 12;
    private static final int TITLE_SP = 20;
    private static final int DETAIL_SP = 14;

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
        int count = players.size();
        binding.overallTextRule.setText(getString(R.string.overall_rule, Math.max(count, 1),
                Math.max(count - 1, 1)));
        binding.overallTextEmpty.setVisibility(players.isEmpty() ? View.VISIBLE : View.GONE);
        binding.overallList.removeAllViews();
        if (players.isEmpty()) {
            return;
        }

        RankingStore store = new RankingStore(this);
        List<List<ScoreRecord>> boards = new ArrayList<>();
        for (GameInfo game : GameCatalog.GAMES) {
            boards.add(store.getLeaderboard(game.getId(), game.getScoreOrder()));
        }
        for (OverallScore.Row row : OverallScore.calculate(players, boards)) {
            addRow(row);
        }
    }

    // 한 사람당 두 줄: "1위  예은  14점" / "왕복 달리기 4 · 컬링 3 · ..."
    private void addRow(OverallScore.Row row) {
        boolean highlight = row.getPlayer().getId() == highlightId;

        TextView title = new TextView(this);
        title.setText(getString(R.string.overall_row_title,
                row.getRank(), row.getPlayer().getName(), row.getTotal()));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, TITLE_SP);
        title.setTypeface(null, highlight ? Typeface.BOLD : Typeface.NORMAL);

        StringBuilder detail = new StringBuilder();
        for (int g = 0; g < GameCatalog.GAMES.size(); g++) {
            if (g > 0) {
                detail.append(getString(R.string.overall_detail_separator));
            }
            detail.append(getString(R.string.overall_row_detail,
                    getString(GameCatalog.GAMES.get(g).getTitleRes()), row.getGamePoints(g)));
        }
        TextView details = new TextView(this);
        details.setText(detail.toString());
        details.setTextSize(TypedValue.COMPLEX_UNIT_SP, DETAIL_SP);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = Math.round(ROW_GAP_DP * getResources().getDisplayMetrics().density);
        binding.overallList.addView(title, params);
        binding.overallList.addView(details);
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
