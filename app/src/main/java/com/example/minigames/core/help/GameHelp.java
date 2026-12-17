package com.example.minigames.core.help;

import android.app.Activity;
import android.content.DialogInterface;
import android.view.View;
import android.widget.Button;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;
import com.example.minigames.databinding.DialogHelpBinding;

import java.util.List;

/**
 * 게임 준비 화면의 ? 버튼을 눌렀을 때 뜨는 "게임 방법" 창. 모든 게임이 같은 모양으로 쓴다.
 * 설명을 한 장씩 보여주고 "이전"과 "다음"으로 넘긴다.
 */
public final class GameHelp {

    private final AlertDialog dialog;
    private final DialogHelpBinding binding;
    private final List<String> pages;
    private int index;

    private GameHelp(Activity activity, String title, List<String> pages) {
        this.pages = pages;
        binding = DialogHelpBinding.inflate(activity.getLayoutInflater());
        dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(binding.getRoot())
                .setNeutralButton(R.string.help_close, null)
                .setNegativeButton(R.string.help_prev, null)
                .setPositiveButton(R.string.help_next, null)
                .show();
        // 만들 때 동작을 넣으면 누를 때마다 창이 닫히므로, 창을 띄운 뒤에 바꿔 넣는다.
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener(view -> showPage(index - 1));
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(view -> {
            if (isLastPage()) {
                dialog.dismiss();
            } else {
                showPage(index + 1);
            }
        });
        showPage(0);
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

    private void showPage(int newIndex) {
        index = newIndex;
        binding.helpTextPage.setText(pages.get(index));
        // 설명 속 단계 번호와 헷갈리지 않게 쪽수는 점으로 보여주고, 화면 읽기 기능에만 숫자로 알린다.
        binding.helpTextDots.setText(HelpPages.dots(index, pages.size()));
        binding.helpTextDots.setContentDescription(dialog.getContext().getString(
                R.string.help_page_count, pages.size(), index + 1));
        binding.getRoot().scrollTo(0, 0);

        // 버튼 자리가 움직이지 않도록 없애지 않고 안 보이게만 한다.
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)
                .setVisibility(index == 0 ? View.INVISIBLE : View.VISIBLE);
        dialog.getButton(DialogInterface.BUTTON_NEUTRAL)
                .setVisibility(isLastPage() ? View.INVISIBLE : View.VISIBLE);
        Button next = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
        next.setText(isLastPage() ? R.string.help_done : R.string.help_next);
    }

    private boolean isLastPage() {
        return index == pages.size() - 1;
    }
}
