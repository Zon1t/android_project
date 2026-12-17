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

    /**
     * 장의 첫 줄이 "2. 블록을 놓습니다"처럼 번호로 시작하면 번호와 나머지 글로 나눈다.
     * 번호는 창에서 크게 따로 보여준다.
     *
     * @return {번호, 글}. 번호로 시작하지 않으면 번호 자리는 빈 문자열이다. 예: "2. 놓기" → {"2", "놓기"}
     */
    static String[] splitStep(String page) {
        int dot = page.indexOf(". ");
        String firstLine = page.split("\n", 2)[0];
        if (dot > 0 && firstLine.matches(STEP_LINE)) {
            return new String[] {page.substring(0, dot), page.substring(dot + 2)};
        }
        return new String[] {"", page};
    }

    /** 쓰던 장에 내용이 있으면 목록에 넣고 비운다. */
    private static void addPage(List<String> pages, StringBuilder page) {
        if (page.length() > 0) {
            pages.add(page.toString());
            page.setLength(0);
        }
    }
}
