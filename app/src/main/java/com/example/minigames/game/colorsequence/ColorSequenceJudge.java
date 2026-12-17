package com.example.minigames.game.colorsequence;

import com.example.minigames.core.nfc.ColorBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 색깔 순서 기억하기 한 판의 문제 출제와 판정.
 *
 * <p>색 1개로 시작해 끝까지 맞히면 뒤에 색을 하나 붙인다. 앞의 순서는 그대로다.
 * 예: 빨 → 빨파 → 빨파빨. 한 번이라도 틀리면 끝난다.
 */
final class ColorSequenceJudge {

    /** 블록 하나를 찍었을 때의 결과. */
    enum TapResult {
        /** 맞았다. 이번 순서에서 아직 남았다. */
        CORRECT,
        /** 이번 순서를 끝까지 맞혔다. 순서가 하나 늘었으니 처음부터 다시 보여준다. */
        ROUND_CLEARED,
        /** 틀렸다. 게임이 끝났다. */
        FAILED,
        /** 이미 끝난 판이다. */
        ALREADY_FINISHED
    }

    private final Random random;
    private final List<ColorBlock> sequence = new ArrayList<>();
    /** 이번 순서에서 맞게 찍은 개수. 다음에 찍을 색의 위치이기도 하다. */
    private int position;
    private boolean finished;

    ColorSequenceJudge(Random random) {
        this.random = random;
        addColor();
    }

    TapResult onBlock(ColorBlock block) {
        if (finished) {
            return TapResult.ALREADY_FINISHED;
        }
        if (block != sequence.get(position)) {
            finished = true;
            return TapResult.FAILED;
        }
        position++;
        if (position < sequence.size()) {
            return TapResult.CORRECT;
        }
        position = 0;
        addColor();
        return TapResult.ROUND_CLEARED;
    }

    /** 이번 순서를 처음부터 다시 찍게 한다. 순서와 기록은 그대로다. 화면을 벗어났다 돌아왔을 때 쓴다. */
    void restartInput() {
        if (!finished) {
            position = 0;
        }
    }

    /** 지금 맞혀야 할 순서 전체. */
    List<ColorBlock> getSequence() {
        return Collections.unmodifiableList(sequence);
    }

    /** 이번 순서에서 맞게 찍은 개수. */
    int getPosition() {
        return position;
    }

    boolean isFinished() {
        return finished;
    }

    /** 기록. 끝까지 맞힌 가장 긴 순서의 길이. 첫 문제에서 틀리면 0. */
    int getScore() {
        return sequence.size() - 1; // 마지막 순서는 아직 맞히지 못했다.
    }

    /** 같은 색이 연달아 나오지 않게 하나를 붙인다. 같은 태그를 바로 다시 찍으면 무시되기 때문이다. */
    private void addColor() {
        List<ColorBlock> candidates = new ArrayList<>();
        Collections.addAll(candidates, ColorBlock.values());
        if (!sequence.isEmpty()) {
            candidates.remove(sequence.get(sequence.size() - 1));
        }
        sequence.add(candidates.get(random.nextInt(candidates.size())));
    }
}
