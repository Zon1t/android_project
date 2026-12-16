package com.example.minigames.core.nfc;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.databinding.ActivityColorBlockSetupBinding;

import java.util.EnumMap;
import java.util.Map;

/**
 * 색깔 블록 등록 화면. 안내하는 색의 블록을 찍으면 그 태그를 그 색으로 저장하고 다음 색으로 넘어간다.
 * 목록에서 색을 누르면 그 색을 다시 등록한다.
 *
 * <p>게임에서는 {@code ColorBlockStore.isComplete()}가 false일 때 이 화면을 연다.
 */
public class ColorBlockSetupActivity extends AppCompatActivity {

    private static final int SWATCH_DP = 28;
    private static final int ROW_MIN_HEIGHT_DP = 56;
    private static final int ROW_PADDING_DP = 12;
    // 지금 등록할 줄의 배경. 반투명 회색이라 밝은 테마와 어두운 테마 모두에서 보인다.
    private static final int SELECTED_ROW_COLOR = 0x22888888;

    private ActivityColorBlockSetupBinding binding;
    private NfcReader reader;
    private ColorBlockStore store;
    private ColorBlockMap map;
    private ColorBlock target;
    private final Map<ColorBlock, LinearLayout> rows = new EnumMap<>(ColorBlock.class);
    private final Map<ColorBlock, TextView> statusViews = new EnumMap<>(ColorBlock.class);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityColorBlockSetupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        reader = new NfcReader(this, this::onTag);
        store = new ColorBlockStore(this);
        map = store.load();
        target = map.firstMissing();

        buildRows();
        binding.blockSetupBtnClear.setOnClickListener(v -> confirmClear());
        binding.blockSetupBtnDone.setOnClickListener(v -> finish());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (reader.getStatus() == NfcStatus.READY) {
            reader.start(false);
        } else {
            reader.showNfcGuide();
        }
    }

    @Override
    protected void onPause() {
        reader.stop();
        super.onPause();
    }

    // NfcReader가 UI 스레드에서 불러준다.
    private void onTag(String tagId) {
        if (target == null) {
            ColorBlock owner = map.find(tagId);
            binding.blockSetupMessage.setText(owner != null
                    ? getString(R.string.nfc_block_setup_already, getString(owner.getNameRes()))
                    : getString(R.string.nfc_block_setup_pick_color));
            return;
        }
        ColorBlock owner = map.find(tagId);
        switch (map.assign(target, tagId)) {
            case OK:
                store.save(map);
                binding.blockSetupMessage.setText(getString(
                        R.string.nfc_block_setup_saved, getString(target.getNameRes())));
                target = map.firstMissing();
                break;
            case ALREADY_THIS_BLOCK:
                binding.blockSetupMessage.setText(getString(
                        R.string.nfc_block_setup_already, getString(target.getNameRes())));
                target = map.firstMissing();
                break;
            case USED_BY_OTHER:
            default:
                binding.blockSetupMessage.setText(getString(R.string.nfc_block_setup_used_by_other,
                        getString(owner.getNameRes()), getString(target.getNameRes())));
                break;
        }
        refresh();
    }

    // 색마다 한 줄: 색 동그라미, 이름, 등록 상태. 줄을 누르면 그 색을 다시 등록한다.
    private void buildRows() {
        int padding = dp(ROW_PADDING_DP);
        for (ColorBlock block : ColorBlock.values()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(ROW_MIN_HEIGHT_DP));
            row.setPadding(padding, 0, padding, 0);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                target = block;
                binding.blockSetupMessage.setText("");
                refresh();
            });

            View swatch = new View(this);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(block.getColor());
            swatch.setBackground(circle);
            row.addView(swatch, new LinearLayout.LayoutParams(dp(SWATCH_DP), dp(SWATCH_DP)));

            TextView name = new TextView(this);
            name.setText(block.getNameRes());
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            nameParams.setMarginStart(padding);
            row.addView(name, nameParams);

            TextView status = new TextView(this);
            status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            row.addView(status);

            binding.blockSetupList.addView(row);
            rows.put(block, row);
            statusViews.put(block, status);
        }
    }

    // 안내 문구, 줄마다 등록 상태, 지금 등록할 줄 강조를 다시 그린다.
    private void refresh() {
        if (target == null) {
            binding.blockSetupTarget.setText(R.string.nfc_block_setup_done);
            binding.blockSetupTarget.setTextColor(binding.blockSetupMessage.getCurrentTextColor());
        } else {
            binding.blockSetupTarget.setText(getString(
                    R.string.nfc_block_setup_target, getString(target.getNameRes())));
            binding.blockSetupTarget.setTextColor(target.getColor());
        }
        for (ColorBlock block : ColorBlock.values()) {
            statusViews.get(block).setText(map.isRegistered(block)
                    ? R.string.nfc_block_setup_registered : R.string.nfc_block_setup_missing);
            rows.get(block).setBackgroundColor(block == target ? SELECTED_ROW_COLOR : 0);
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.nfc_block_setup_clear_message)
                .setPositiveButton(R.string.nfc_block_setup_clear_ok, (dialog, which) -> {
                    map.clear();
                    store.save(map);
                    reader.resetDuplicateFilter();
                    target = map.firstMissing();
                    binding.blockSetupMessage.setText("");
                    refresh();
                })
                .setNegativeButton(R.string.nfc_block_setup_clear_cancel, null)
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
