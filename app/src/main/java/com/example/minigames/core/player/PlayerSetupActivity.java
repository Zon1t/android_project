package com.example.minigames.core.player;

import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.room.RoomActivity;
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.ui.ScreenBars;
import com.example.minigames.databinding.ActivityPlayerSetupBinding;
import com.example.minigames.databinding.DialogPlayerEditBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * 플레이어 등록 화면. 이름을 입력해 추가하고, 목록에서 이름을 누르면 이름을 바꾸거나 지운다.
 * 바뀔 때마다 바로 저장하므로 따로 저장 버튼이 없다.
 */
public class PlayerSetupActivity extends AppCompatActivity {

    private ActivityPlayerSetupBinding binding;
    private PlayerStore store;
    private PlayerRoster roster;
    private ArrayAdapter<String> adapter;
    // 목록의 n번째 줄이 어떤 플레이어인지 기억한다. 삭제할 때 번호(id)로 지우기 위해서다.
    private final List<Player> shown = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (RoomSession.isInRoom(this)) {
            // 방에서는 명단이 방 참가자라 여기서 고치지 않는다. 대신 방 화면(참가자 목록, QR)을 보여준다.
            RoomActivity.open(this);
            finish();
            return;
        }
        ScreenBars.onWhite(this);

        binding = ActivityPlayerSetupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 상태 바, 내비게이션 바, 키보드에 화면이 가려지지 않도록 여백을 준다.
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        store = new PlayerStore(this);
        roster = store.load();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        binding.playerSetupList.setAdapter(adapter);
        binding.playerSetupList.setOnItemClickListener(
                (parent, view, position, id) -> showEdit(shown.get(position)));

        // 글자 수 제한은 PlayerConfig 값을 따른다.
        binding.playerSetupInput.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(PlayerConfig.MAX_NAME_LENGTH)});
        binding.playerSetupBtnAdd.setOnClickListener(v -> addPlayer());
        // 들어온 화면(메인, 게임)으로 돌아간다. 돌아간 화면은 onResume에서 명단을 다시 읽는다.
        binding.playerSetupBtnDone.setOnClickListener(v -> finish());
        // 키보드의 완료 버튼으로도 추가한다.
        binding.playerSetupInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addPlayer();
                return true;
            }
            return false;
        });

        refresh();
    }

    private void addPlayer() {
        PlayerRoster.AddResult result = roster.add(binding.playerSetupInput.getText().toString());
        if (result == PlayerRoster.AddResult.OK) {
            store.save(roster);
            binding.playerSetupInput.setText("");
            binding.playerSetupInput.setError(null);
            refresh();
        } else {
            binding.playerSetupInput.setError(errorText(result));
        }
    }

    /** 이름을 바꾸거나 지우는 창. */
    private void showEdit(Player player) {
        DialogPlayerEditBinding view = DialogPlayerEditBinding.inflate(getLayoutInflater());
        EditText input = view.playerEditInput;
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(PlayerConfig.MAX_NAME_LENGTH)});
        input.setText(player.getName());
        input.setSelection(input.length());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.player_edit_title)
                .setView(view.getRoot())
                .setPositiveButton(R.string.player_edit_save, null)
                .setNeutralButton(R.string.player_setup_delete_ok, (d, which) -> confirmDelete(player))
                .setNegativeButton(R.string.player_setup_delete_cancel, null)
                .show();
        // 이름이 잘못됐을 때 창이 닫히지 않도록, 저장 버튼은 창을 띄운 뒤에 따로 연결한다.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            PlayerRoster.AddResult result = roster.rename(player.getId(), input.getText().toString());
            if (result == PlayerRoster.AddResult.OK) {
                store.save(roster);
                refresh();
                dialog.dismiss();
            } else {
                input.setError(errorText(result));
            }
        });
    }

    private void confirmDelete(Player player) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.player_setup_delete_title)
                .setMessage(getString(R.string.player_setup_delete_message, player.getName()))
                .setPositiveButton(R.string.player_setup_delete_ok, (dialog, which) -> {
                    roster.remove(player.getId());
                    store.save(roster);
                    // 지운 사람의 기록이 랭킹에 남지 않도록 모든 게임에서 함께 지운다.
                    new RankingStore(this).removePlayer(player.getId());
                    refresh();
                })
                .setNegativeButton(R.string.player_setup_delete_cancel, null)
                .show();
    }

    // 명단이 바뀌면 목록, 인원 수, 빈 안내를 다시 그린다.
    private void refresh() {
        shown.clear();
        shown.addAll(roster.getPlayers());
        adapter.clear();
        for (Player p : shown) {
            adapter.add(p.getName());
        }
        binding.playerSetupCount.setText(
                getString(R.string.player_setup_count, roster.size(), PlayerConfig.MAX_PLAYERS));
        binding.playerSetupEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        binding.playerSetupEditHint.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private String errorText(PlayerRoster.AddResult result) {
        switch (result) {
            case EMPTY_NAME:
                return getString(R.string.player_setup_error_empty);
            case NAME_TOO_LONG:
                return getString(R.string.player_setup_error_too_long, PlayerConfig.MAX_NAME_LENGTH);
            case INVALID_CHARACTER:
                return getString(R.string.player_setup_error_invalid);
            case DUPLICATE_NAME:
                return getString(R.string.player_setup_error_duplicate);
            case FULL:
            default:
                return getString(R.string.player_setup_error_full, PlayerConfig.MAX_PLAYERS);
        }
    }
}
