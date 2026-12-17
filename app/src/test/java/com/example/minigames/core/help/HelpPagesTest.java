package com.example.minigames.core.help;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class HelpPagesTest {

    @Test
    public void 소개와_번호마다_한_장씩_나눈다() {
        assertEquals(Arrays.asList("소개", "1. 놓기", "2. 찍기", "마무리"),
                HelpPages.split("소개\n\n1. 놓기\n2. 찍기\n\n마무리"));
    }

    @Test
    public void 번호_없는_줄은_앞_단계와_같은_장에_둔다() {
        assertEquals(Arrays.asList("1. 찍기\n예: 빨강", "2. 점수"),
                HelpPages.split("1. 찍기\n   예: 빨강\n2. 점수"));
    }

    @Test
    public void 숫자로_시작해도_단계_번호가_아니면_나누지_않는다() {
        assertEquals(Collections.singletonList("소개\n30초 동안 합니다."),
                HelpPages.split("소개\n30초 동안 합니다."));
    }

    @Test
    public void 지금_장만_색칠된_점으로_나타낸다() {
        assertEquals("● ○ ○", HelpPages.dots(0, 3));
        assertEquals("○ ○ ●", HelpPages.dots(2, 3));
    }

    @Test
    public void 빈_줄이_여러_개여도_빈_장은_만들지_않는다() {
        assertEquals(Arrays.asList("가", "나"), HelpPages.split("\n가\n\n\n나\n"));
    }
}
