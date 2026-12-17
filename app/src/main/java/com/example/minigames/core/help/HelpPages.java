package com.example.minigames.core.help;

import java.util.ArrayList;
import java.util.List;

/** 게임 방법 설명을 한 장씩 넘겨 볼 수 있게 나눈다. */
final class HelpPages {

    /** "1. "처럼 번호로 시작하는 줄. */
    private static final String STEP_LINE = "\\d+\\. .*";

    private HelpPages() {
    }

    /**
     * 빈 줄이 나오거나 번호로 시작하는 줄이 나오면 새 장으로 나눈다.
     * 번호 없는 줄은 앞 줄에 딸린 설명이므로 같은 장에 둔다.
     */
    static List<String> split(String message) {
        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        for (String rawLine : message.split("\n")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.matches(STEP_LINE)) {
                addPage(pages, page);
            }
            if (!line.isEmpty()) {
                if (page.length() > 0) {
                    page.append('\n');
                }
                page.append(line);
            }
        }
        addPage(pages, page);
        return pages;
    }

    /** 지금 몇 번째 장인지 점으로 나타낸다. 예: 4장 중 2번째 → "○ ● ○ ○" */
    static String dots(int index, int count) {
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                dots.append(' ');
            }
            dots.append(i == index ? '●' : '○');
        }
        return dots.toString();
    }

    /** 쓰던 장에 내용이 있으면 목록에 넣고 비운다. */
    private static void addPage(List<String> pages, StringBuilder page) {
        if (page.length() > 0) {
            pages.add(page.toString());
            page.setLength(0);
        }
    }
}
