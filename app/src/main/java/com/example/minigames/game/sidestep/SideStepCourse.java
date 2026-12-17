package com.example.minigames.game.sidestep;

import com.example.minigames.core.nfc.ColorBlock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 한 라운드의 문제. 블록을 놓는 자리를 무작위로 정하고, 한 판마다 새 경로를 낸다.
 *
 * <p>경로는 사람마다 다르지만 가운데에서 출발해 움직이는 총 거리는 모두 같다
 * ({@link SideStepConfig#TOTAL_DISTANCE}). 한 경로에서 같은 블록은 한 번만 찍는다.
 */
final class SideStepCourse {

    /** 왼쪽부터 블록을 놓는 순서. 라운드가 끝날 때까지 바뀌지 않는다. */
    private final List<ColorBlock> layout;
    /** 낼 수 있는 모든 경로. 블록 색이 아니라 자리 번호(왼쪽부터 0)로 적고, 무작위로 섞어 둔다. */
    private final List<List<Integer>> routes = new ArrayList<>();
    private int nextRoute;

    SideStepCourse(Random random) {
        layout = new ArrayList<>(Arrays.asList(ColorBlock.values()));
        Collections.shuffle(layout, random);
        findRoutes(new ArrayList<>(), centerOf(layout.size()), 0);
        Collections.shuffle(routes, random);
    }

    List<ColorBlock> getLayout() {
        return Collections.unmodifiableList(layout);
    }

    /** 이번 판에 찍을 색을 순서대로 돌려준다. 경로를 다 쓸 때까지 같은 경로는 다시 나오지 않는다. */
    List<ColorBlock> next() {
        List<ColorBlock> colors = new ArrayList<>();
        for (int position : routes.get(nextRoute)) {
            colors.add(layout.get(position));
        }
        nextRoute = (nextRoute + 1) % routes.size();
        return colors;
    }

    int getRouteCount() {
        return routes.size();
    }

    /** 출발 자리. 블록이 8개면 3.5, 곧 4번째와 5번째 블록 사이다. */
    static double centerOf(int blockCount) {
        return (blockCount - 1) / 2.0;
    }

    /** 자리를 하나씩 늘려 가며 총 거리가 딱 맞는 경로를 모두 찾는다. 경우의 수가 2만 개 정도라 금방 끝난다. */
    private void findRoutes(List<Integer> route, double from, double distance) {
        if (distance > SideStepConfig.TOTAL_DISTANCE) {
            return; // 이미 너무 멀다.
        }
        if (route.size() == SideStepConfig.COURSE_SIZE) {
            if (distance == SideStepConfig.TOTAL_DISTANCE) { // 반 칸 단위라 오차 없이 비교할 수 있다.
                routes.add(new ArrayList<>(route));
            }
            return;
        }
        for (int position = 0; position < layout.size(); position++) {
            if (!route.contains(position)) {
                route.add(position);
                findRoutes(route, position, distance + Math.abs(position - from));
                route.remove(route.size() - 1);
            }
        }
    }
}
