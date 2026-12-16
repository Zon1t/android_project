package com.example.minigames.game.colormatch;

import com.example.minigames.core.nfc.ColorBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 문제를 만든다. 안드로이드에 의존하지 않는다.
 *
 * <p>규칙:
 * <ul>
 *   <li>글자의 뜻과 색은 항상 다르다 (예: 빨간 글씨 "노랑")</li>
 *   <li>정답 색은 직전 정답 색과 다르다 (같은 색을 연달아 내지 않음)</li>
 *   <li>정답 색은 직전에 찍은 블록과도 다르다. 같은 태그를 1.5초 안에 다시 찍으면 NfcReader가 무시하므로,
 *       틀린 블록이 바로 다음 정답이면 찍어도 인식되지 않기 때문이다</li>
 * </ul>
 */
final class QuestionGenerator {

    private final Random random;

    /** 테스트에서는 seed를 고정한 Random을 넣어 매번 같은 문제가 나오게 한다. */
    QuestionGenerator(Random random) {
        this.random = random;
    }

    /**
     * @param avoidA 정답으로 내지 않을 색 (직전 정답). 없으면 null
     * @param avoidB 정답으로 내지 않을 색 (직전에 찍은 블록). 없으면 null
     */
    ColorQuestion next(ColorBlock avoidA, ColorBlock avoidB) {
        List<ColorBlock> inks = new ArrayList<>();
        for (ColorBlock block : ColorBlock.values()) {
            if (block != avoidA && block != avoidB) {
                inks.add(block);
            }
        }
        ColorBlock ink = inks.get(random.nextInt(inks.size()));

        List<ColorBlock> words = new ArrayList<>();
        for (ColorBlock block : ColorBlock.values()) {
            if (block != ink) {
                words.add(block);
            }
        }
        ColorBlock word = words.get(random.nextInt(words.size()));
        return new ColorQuestion(word, ink);
    }
}
