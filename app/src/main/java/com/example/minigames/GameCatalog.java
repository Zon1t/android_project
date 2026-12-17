package com.example.minigames;

import com.example.minigames.core.ranking.ScoreOrder;
import com.example.minigames.game.shuttlerun.ShuttleRunActivity;
import com.example.minigames.game.colorsequence.ColorSequenceActivity;
import com.example.minigames.game.colorsequence.ColorSequenceConfig;
import com.example.minigames.game.colormatch.ColorMatchActivity;
import com.example.minigames.game.colormatch.ColorMatchConfig;
import com.example.minigames.game.curling.CurlingActivity;
import com.example.minigames.game.curling.CurlingConfig;
import com.example.minigames.game.sidestep.SideStepActivity;
import com.example.minigames.game.sidestep.SideStepConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 메인 화면에 보일 게임 목록. 메인 화면은 이 순서대로 버튼을 만든다.
 *
 * <p>게임을 추가할 때는 createGames()에 한 줄만 넣는다. 예:
 * <pre>
 * games.add(new GameInfo("shuttlerun", R.string.shuttlerun_title, R.string.shuttlerun_ability, ShuttleRunActivity.class, ScoreOrder.LOWER_IS_BETTER));
 * </pre>
 * 이 파일은 둘이 같이 고치므로 자기 게임 줄만 추가하고 다른 줄은 건드리지 않는다.
 * 매니페스트에 게임 Activity를 등록하는 것도 잊지 않는다.
 */
public final class GameCatalog {

    public static final List<GameInfo> GAMES = createGames();

    private GameCatalog() {
    }

    private static List<GameInfo> createGames() {
        List<GameInfo> games = new ArrayList<>();
        // 게임이 생기면 여기에 games.add(...) 한 줄씩 추가한다.
        games.add(new GameInfo("shuttlerun", R.string.shuttlerun_title, R.string.shuttlerun_ability, ShuttleRunActivity.class, ScoreOrder.LOWER_IS_BETTER));
        games.add(new GameInfo(CurlingConfig.GAME_ID, R.string.curling_title, R.string.curling_ability, CurlingActivity.class, ScoreOrder.HIGHER_IS_BETTER));
        games.add(new GameInfo(ColorMatchConfig.GAME_ID, R.string.colormatch_title, R.string.colormatch_ability, ColorMatchActivity.class, ScoreOrder.HIGHER_IS_BETTER));
        games.add(new GameInfo(SideStepConfig.GAME_ID, R.string.sidestep_title, R.string.sidestep_ability, SideStepActivity.class, ScoreOrder.LOWER_IS_BETTER));
        games.add(new GameInfo(ColorSequenceConfig.GAME_ID, R.string.colorsequence_title, R.string.colorsequence_ability, ColorSequenceActivity.class, ScoreOrder.HIGHER_IS_BETTER));
        return Collections.unmodifiableList(games);
    }

    /** id로 게임을 찾는다. 없으면 null. */
    public static GameInfo find(String id) {
        for (GameInfo game : GAMES) {
            if (game.getId().equals(id)) {
                return game;
            }
        }
        return null;
    }
}
