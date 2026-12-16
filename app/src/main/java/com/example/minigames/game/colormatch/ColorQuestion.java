package com.example.minigames.game.colormatch;

import com.example.minigames.core.nfc.ColorBlock;

/** 문제 하나. 글자(word)는 색 이름이고, 그 글자를 칠한 색(ink)이 정답이다. 둘은 항상 다르다. */
final class ColorQuestion {

    final ColorBlock word;
    final ColorBlock ink;

    ColorQuestion(ColorBlock word, ColorBlock ink) {
        this.word = word;
        this.ink = ink;
    }
}
