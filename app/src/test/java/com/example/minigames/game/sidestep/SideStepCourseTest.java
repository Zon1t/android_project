package com.example.minigames.game.sidestep;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.minigames.core.nfc.ColorBlock;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SideStepCourseTest {

    private final SideStepCourse course = new SideStepCourse(new Random(1));

    @Test
    public void 블록_8개를_한_번씩_놓는다() {
        assertEquals(ColorBlock.values().length, course.getLayout().size());
        assertEquals(new HashSet<>(Arrays.asList(ColorBlock.values())),
                new HashSet<>(course.getLayout()));
    }

    @Test
    public void 모든_경로는_가운데에서_출발해_움직이는_거리가_같다() {
        for (int i = 0; i < course.getRouteCount(); i++) {
            assertEquals(SideStepConfig.TOTAL_DISTANCE, distanceOf(course.next()), 0);
        }
    }

    @Test
    public void 한_판에_같은_색은_한_번만_나온다() {
        for (int i = 0; i < course.getRouteCount(); i++) {
            List<ColorBlock> colors = course.next();
            assertEquals(SideStepConfig.COURSE_SIZE, colors.size());
            assertEquals(SideStepConfig.COURSE_SIZE, new HashSet<>(colors).size());
        }
    }

    @Test
    public void 한_라운드에서_경로가_겹치지_않고_충분히_많다() {
        assertTrue("경로 " + course.getRouteCount() + "개", course.getRouteCount() >= 100);
        Set<List<ColorBlock>> seen = new HashSet<>();
        for (int i = 0; i < course.getRouteCount(); i++) {
            assertTrue(seen.add(course.next()));
        }
        assertTrue("다 쓰면 처음 경로부터 다시 낸다", seen.contains(course.next()));
    }

    @Test
    public void 라운드마다_놓는_자리가_달라진다() {
        assertNotEquals(course.getLayout(), new SideStepCourse(new Random(2)).getLayout());
    }

    private double distanceOf(List<ColorBlock> colors) {
        double from = SideStepCourse.centerOf(course.getLayout().size());
        double distance = 0;
        for (ColorBlock block : colors) {
            int position = course.getLayout().indexOf(block);
            distance += Math.abs(position - from);
            from = position;
        }
        return distance;
    }
}
