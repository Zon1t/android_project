package com.example.minigames.core.help;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;
import com.example.minigames.databinding.DialogHelpBinding;

import java.util.List;

/**
 * 게임 준비 화면의 ? 버튼을 눌렀을 때 뜨는 "게임 방법" 창. 모든 게임이 같은 모양으로 쓴다.
 * 설명을 한 장씩 보여주고 "이전"과 "다음"으로 넘긴다. 마지막 장에서는 "다음"이 "확인"이 된다.
 * 모양은 앱 화면과 같다: 게임 이름과 검은 밑줄, 크게 보여주는 파란 단계 번호, 파란 "다음" 버튼.
 */
public final class GameHelp {

    private static final int DOT_GAP_DP = 4;

    private final AlertDialog dialog;
    private final DialogHelpBinding binding;
    private final List<String> pages;
    private int index;

    private GameHelp(Activity activity, String title, List<String> pages) {
        this.pages = pages;
        binding = DialogHelpBinding.inflate(activity.getLayoutInflater());
        binding.helpTextTitle.setText(title);
        dialog = new AlertDialog.Builder(activity)
                .setView(binding.getRoot())
                .create();
        // 기본 창 모양(큰 둥근 모서리, 회색빛 바탕) 대신 앱의 흰 카드 모양을 쓴다.
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
        }

        binding.helpBtnClose.setOnClickListener(view -> dialog.dismiss());
        binding.helpBtnPrev.setOnClickListener(view -> showPage(index - 1));
        binding.helpBtnNext.setOnClickListener(view -> {
            if (isLastPage()) {
                dialog.dismiss();
            } else {
                showPage(index + 1);
            }
        });
        addDots(activity);
        showPage(0);
        dialog.show();
    }

    /**
     * @param titleRes 게임 이름
     * @param message  진행 방식 설명. 횟수나 시간은 게임의 Config 값을 넣어 만든다.
     *                 빈 줄과 "1. "처럼 번호로 시작하는 줄에서 다음 장으로 나뉜다
     * @return 띄운 창. 창이 떠 있는지 확인할 필요가 없으면 무시해도 된다
     */
    public static AlertDialog show(Activity activity, @StringRes int titleRes, String message) {
        String title = activity.getString(R.string.help_title, activity.getString(titleRes));
        return new GameHelp(activity, title, HelpPages.split(message)).dialog;
    }

    /** 장마다 막대를 하나씩 만든다. 색은 showPage에서 칠한다. */
    private void addDots(Activity activity) {
        int gap = Math.round(DOT_GAP_DP * activity.getResources().getDisplayMetrics().density);
        for (int i = 0; i < pages.size(); i++) {
            View dot = new View(activity);
            dot.setBackgroundResource(R.drawable.bg_help_page_dot);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) {
                params.setMarginStart(gap);
            }
            binding.helpLayoutDots.addView(dot, params);
        }
    }

    private void showPage(int newIndex) {
        index = newIndex;
        String[] step = HelpPages.splitStep(pages.get(index));
        binding.helpTextStep.setText(step[0]);
        binding.helpTextStep.setVisibility(step[0].isEmpty() ? View.GONE : View.VISIBLE);
        binding.helpTextPage.setText(step[1]);

        // 지금 장의 막대만 파랗게 칠한다. 화면 읽기 기능에는 숫자로 알린다.
        for (int i = 0; i < binding.helpLayoutDots.getChildCount(); i++) {
            binding.helpLayoutDots.getChildAt(i).getBackground().mutate().setTint(
                    dialog.getContext().getColor(i == index ? R.color.app_blue : R.color.app_line_soft));
        }
        binding.helpLayoutDots.setContentDescription(dialog.getContext().getString(
                R.string.help_page_count, pages.size(), index + 1));

        // 버튼 자리가 움직이지 않도록 없애지 않고 안 보이게만 한다.
        binding.helpBtnPrev.setVisibility(index == 0 ? View.INVISIBLE : View.VISIBLE);
        binding.helpBtnNext.setText(isLastPage() ? R.string.help_done : R.string.help_next);
    }

    private boolean isLastPage() {
        return index == pages.size() - 1;
    }
}
