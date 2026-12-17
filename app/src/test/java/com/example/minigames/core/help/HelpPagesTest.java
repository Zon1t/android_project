package com.example.minigames.core.help;

import static org.junit.Assert.assertArrayEquals;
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
    public void 번호로_시작하는_장은_번호와_글로_나눈다() {
        assertArrayEquals(new String[] {"2", "블록을 놓습니다.\n두 줄째"},
                HelpPages.splitStep("2. 블록을 놓습니다.\n두 줄째"));
        assertArrayEquals(new String[] {"12", "열두 번째"}, HelpPages.splitStep("12. 열두 번째"));
    }

    @Test
    public void 번호로_시작하지_않는_장은_글만_남긴다() {
        assertArrayEquals(new String[] {"", "기둥 사이를 오갑니다."},
                HelpPages.splitStep("기둥 사이를 오갑니다."));
        assertArrayEquals(new String[] {"", "30초 동안. 찍습니다"}, HelpPages.splitStep("30초 동안. 찍습니다"));
    }

    @Test
    public void 빈_줄이_여러_개여도_빈_장은_만들지_않는다() {
        assertEquals(Arrays.asList("가", "나"), HelpPages.split("\n가\n\n\n나\n"));
    }
}
