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

import androidx.annotation.ColorRes;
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
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.room.RoomSync;
import com.example.minigames.core.ui.ScreenBars;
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
 * <p>게임 결과 화면에서 여는 법 (방금 한 사람의 칸을 파란 글자로 보여준다):
 * <pre>
 * OverallResultActivity.open(this, player.getId());
 * </pre>
 */
public class OverallResultActivity extends AppCompatActivity {

    private static final String EXTRA_PLAYER_ID = "playerId";
    private static final int NO_PLAYER = -1;
    private static final int HEADER_SP = 17;
    private static final int POINTS_SP = 20;
    private static final int TOTAL_SP = 28;
    private static final int ROW_HEIGHT_DP = 76;
    private static final int ROUND_WIDTH_DP = 126;
    // 사람 칸은 남는 너비를 똑같이 나눈다. 사람이 많아 이보다 좁아지면 옆으로 밀어서 본다.
    private static final int PLAYER_MIN_WIDTH_DP = 54;
    private static final int TABLE_MARGIN_DP = 20;

    private ActivityOverallResultBinding binding;
    private final Runnable roomChanged = this::refresh;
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
        ScreenBars.onBlueTop(this);
        binding = ActivityOverallResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            binding.overallPanel.setPadding(0, bars.top, 0, 0); // 상태 바 뒤까지 파랗게 보인다.
            return insets;
        });

        highlightId = getIntent().getIntExtra(EXTRA_PLAYER_ID, NO_PLAYER);
        if (highlightId != NO_PLAYER) {
            // 게임에서 열었으면 게임으로 돌아간다. 메인으로는 게임 화면에서 라운드를 끝내고 나간다.
            binding.overallBtnMain.setText(R.string.overall_btn_back);
            // 게임에서 열었으면 라운드 도중이다. 지우면 진행 중인 라운드 기록까지 사라지므로 지우기는 메인에서만 한다.
            binding.overallBtnClear.setVisibility(View.GONE);
        }
        if (RoomSession.isInRoom(this)) {
            // 방의 기록은 여러 폰이 함께 쓰는 것이라 한 폰에서 지우지 않는다. 새로 하려면 방을 새로 만든다.
            binding.overallBtnClear.setVisibility(View.GONE);
        }
        binding.overallBtnMain.setOnClickListener(v -> finish());
        binding.overallBtnClear.setOnClickListener(v -> confirmClear());

        // 위 줄과 아래 점수는 가로로 함께 움직인다. 같은 위치로 옮기면 다시 불리지 않아 서로 계속 부르지 않는다.
        binding.overallBodyScroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> binding.overallHeaderScroll.scrollTo(x, 0));
        binding.overallHeaderScroll.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> binding.overallBodyScroll.scrollTo(x, 0));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 방에서는 다른 폰의 기록이 들어올 때마다 표를 다시 그린다.
        RoomSync.addListener(roomChanged);
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        RoomSync.removeListener(roomChanged);
    }

    private void refresh() {
        List<Player> players = new PlayerStore(this).load().getPlayers();
        binding.overallTextEmpty.setVisibility(players.isEmpty() ? View.VISIBLE : View.GONE);
        binding.overallCorner.removeAllViews();
        binding.overallHeaderRow.removeAllViews();
        binding.overallRoundColumn.removeAllViews();
        binding.overallTable.removeAllViews();
        binding.overallTableArea.setVisibility(players.isEmpty() ? View.GONE : View.VISIBLE);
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
     * 표를 그린다. 위 줄과 왼쪽 칸은 스크롤해도 고정되도록 따로 그린다.
     * <pre>
     *  [왼쪽 위]       [위 줄: 가로로만 움직인다]
     *  라운드         1등   2등   3등
     *                예은  지훈  민수
     *  [왼쪽 칸]       [점수: 가로, 세로로 움직인다]
     *  1. 왕복 달리기  3     2     1
     *  2. 컬링        2     3     1
     *  합계           5     5     2
     * </pre>
     * 칸의 높이는 모두 같게 정해 두어 왼쪽 칸과 점수 줄이 어긋나지 않는다.
     */
    private void showTable(List<Round> rounds, List<OverallScore.Row> rows) {
        int tableWidth = getResources().getDisplayMetrics().widthPixels - dp(TABLE_MARGIN_DP) * 2;
        int playerWidth = Math.max(dp(PLAYER_MIN_WIDTH_DP),
                (tableWidth - dp(ROUND_WIDTH_DP)) / rows.size());

        // 위 줄
        TextView corner = roundCell(getString(R.string.overall_header_round), R.color.app_ink);
        corner.setBackgroundResource(R.drawable.bg_row_line);
        binding.overallCorner.addView(corner);
        binding.overallHeaderRow.setBackgroundResource(R.drawable.bg_row_line);
        for (OverallScore.Row row : rows) {
            binding.overallHeaderRow.addView(playerCell(getString(R.string.overall_header_player,
                            row.getRank(), row.getPlayer().getName()),
                    HEADER_SP, playerWidth, colorFor(row)));
        }

        // 라운드마다 한 줄
        for (int r = 0; r < rounds.size(); r++) {
            addRoundName(getString(R.string.overall_round, r + 1,
                    getString(rounds.get(r).game.getTitleRes())), R.color.app_ink, R.drawable.bg_row_line);
            TableRow line = addRow(R.drawable.bg_row_line);
            for (OverallScore.Row row : rows) {
                line.addView(playerCell(String.valueOf(row.getRoundPoints(r)),
                        POINTS_SP, playerWidth, colorFor(row)));
            }
        }

        // 합계
        addRoundName(getString(R.string.overall_total), R.color.app_blue, R.color.app_blue_soft);
        TableRow total = addRow(R.color.app_blue_soft);
        for (OverallScore.Row row : rows) {
            total.addView(playerCell(String.valueOf(row.getTotal()),
                    TOTAL_SP, playerWidth, R.color.app_blue));
        }
    }

    // 방금 게임을 한 사람의 칸은 파란 글자로 보여준다.
    @ColorRes
    private int colorFor(OverallScore.Row row) {
        return row.getPlayer().getId() == highlightId ? R.color.app_blue : R.color.app_ink;
    }

    /** 왼쪽 칸에 라운드 이름(또는 "합계")을 하나 더한다. */
    private void addRoundName(String text, @ColorRes int color, int background) {
        TextView view = roundCell(text, color);
        view.setBackgroundResource(background);
        binding.overallRoundColumn.addView(view);
    }

    private TableRow addRow(int background) {
        TableRow row = new TableRow(this);
        row.setBackgroundResource(background);
        binding.overallTable.addView(row);
        return row;
    }

    private TextView roundCell(String text, @ColorRes int color) {
        TextView view = cell(text, HEADER_SP, dp(ROUND_WIDTH_DP), color);
        view.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        view.setPadding(dp(14), 0, dp(4), 0);
        return view;
    }

    private TextView playerCell(String text, int sp, int width, @ColorRes int color) {
        TextView view = cell(text, sp, width, color);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    // 위 줄, 왼쪽 칸, 표 어디에 넣어도 크기가 같다. 높이를 정해 두어 왼쪽 칸과 점수 줄이 맞는다.
    private TextView cell(String text, int sp, int width, @ColorRes int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTypeface(null, Typeface.BOLD);
        view.setTextColor(getColor(color));
        view.setLayoutParams(new TableRow.LayoutParams(width, dp(ROW_HEIGHT_DP)));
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
