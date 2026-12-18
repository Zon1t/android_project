package com.example.minigames.core.room;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.R;
import com.example.minigames.core.ui.ScreenBars;
import com.example.minigames.databinding.ActivityRoomBinding;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * 방 화면. 방 번호와 QR을 크게 보여주고, 들어온 사람을 실시간으로 보여준다.
 * 진행자와 참가자 모두 이 화면에서 QR을 띄울 수 있어, 누구 폰으로든 사람을 더 부를 수 있다.
 */
public class RoomActivity extends AppCompatActivity {

    private ActivityRoomBinding binding;
    private final RoomRepository repository = new RoomRepository();
    // 다른 폰의 기록이나 열린 라운드가 바뀌면 라운드 버튼을 다시 그린다.
    private final Runnable roomChanged = this::showRound;
    private ArrayAdapter<String> adapter;
    private List<RoomMember> shownMembers = new ArrayList<>();
    // 참가자 목록 실시간 연결. 화면이 보일 때만 연결해 둔다.
    private ListenerRegistration membersListener;
    private String code;

    public static void open(Context context) {
        context.startActivity(new Intent(context, RoomActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        code = RoomSession.getCode(this);
        if (code == null) {
            finish(); // 다른 화면에서 방을 나갔다.
            return;
        }
        ScreenBars.onBlueTop(this);
        binding = ActivityRoomBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            binding.roomPanel.setPadding(0, bars.top, 0, 0); // 상태 바 뒤까지 파랗게 보인다.
            return insets;
        });

        binding.roomTextRole.setText(RoomSession.isHost(this)
                ? R.string.room_role_host : R.string.room_role_member);
        binding.roomTextCode.setText(getString(R.string.room_title, code));
        binding.roomImageQr.setImageBitmap(
                QrImage.create(RoomCode.toQrText(code), RoomConfig.QR_SIZE_PX));

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        binding.roomListMembers.setAdapter(adapter);
        binding.roomBtnRound.setOnClickListener(v -> showRoundManager());
        showMembers(new ArrayList<>());

        binding.roomBtnMain.setOnClickListener(v -> finish());
        binding.roomBtnLeave.setOnClickListener(v -> confirmLeave());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (code != null) {
            membersListener = repository.listenMembers(code, this::showMembers);
            RoomSync.addListener(roomChanged);
            showRound();
        }
    }

    @Override
    protected void onStop() {
        if (membersListener != null) {
            membersListener.remove();
            membersListener = null;
        }
        RoomSync.removeListener(roomChanged);
        super.onStop();
    }

    // 지금 라운드 버튼. "색깔 맞추기 라운드 · 2/5명 완료". 참가자 폰에서는 보기만 한다.
    private void showRound() {
        String title = RoomSession.getOpenTitle(this);
        if (title == null) {
            binding.roomBtnRound.setText(R.string.room_round_none);
        } else {
            binding.roomBtnRound.setText(getString(R.string.room_round_now,
                    title, countDone(), shownMembers.size()));
        }
        binding.roomBtnRound.setEnabled(RoomSession.isHost(this) && title != null);
    }

    private int countDone() {
        long round = RoomSession.getOpenRound(this);
        int done = 0;
        for (RoomMember m : shownMembers) {
            if (RoomSync.hasRecord(round, m.getUid())) {
                done++;
            }
        }
        return done;
    }

    /**
     * 라운드 관리 창(진행자). 참가자마다 했는지 보여주고, 누르면 그 사람의 이번 라운드 기록을 지운다.
     * 지우면 그 사람이 다시 할 수 있다. 아래 버튼으로 라운드를 끝낸다.
     */
    private void showRoundManager() {
        String title = RoomSession.getOpenTitle(this);
        if (!RoomSession.isHost(this) || title == null) {
            return;
        }
        long round = RoomSession.getOpenRound(this);
        List<RoomMember> members = new ArrayList<>(shownMembers);
        String[] rows = new String[members.size()];
        for (int i = 0; i < rows.length; i++) {
            RoomMember m = members.get(i);
            rows[i] = getString(RoomSync.hasRecord(round, m.getUid())
                    ? R.string.room_manage_done : R.string.room_manage_waiting, m.getName());
        }
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.room_manage_title, title))
                .setItems(rows, (dialog, which) -> confirmDelete(round, members.get(which)))
                .setPositiveButton(R.string.room_manage_end, (dialog, which) -> confirmEnd(members))
                .setNegativeButton(R.string.room_btn_main, null)
                .show();
    }

    private void confirmDelete(long round, RoomMember member) {
        if (!RoomSync.hasRecord(round, member.getUid())) {
            Toast.makeText(this, getString(R.string.room_record_none, member.getName()),
                    Toast.LENGTH_SHORT).show();
            showRoundManager();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.room_record_delete_message, member.getName()))
                .setPositiveButton(R.string.room_record_delete_ok, (dialog, which) -> {
                    RoomSync.deleteRecord(this, round, member.getUid());
                    showRoundManager();
                })
                .setNegativeButton(R.string.room_cancel, (dialog, which) -> showRoundManager())
                .show();
    }

    // 아직 안 한 사람이 있으면 이름을 보여주고 한 번 더 묻는다.
    private void confirmEnd(List<RoomMember> members) {
        long round = RoomSession.getOpenRound(this);
        List<String> waiting = new ArrayList<>();
        for (RoomMember m : members) {
            if (!RoomSync.hasRecord(round, m.getUid())) {
                waiting.add(m.getName());
            }
        }
        String message = getString(R.string.room_end_message);
        if (!waiting.isEmpty()) {
            message += "\n\n" + getString(R.string.room_exit_remaining, String.join(", ", waiting));
        }
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton(R.string.room_manage_end, (dialog, which) -> RoomSync.closeRound(this))
                .setNegativeButton(R.string.room_cancel, null)
                .show();
    }

    private void showMembers(List<RoomMember> members) {
        shownMembers = members;
        String me = repository.getUid();
        List<String> names = new ArrayList<>();
        for (RoomMember member : members) {
            names.add(member.getUid().equals(me)
                    ? getString(R.string.room_member_me, member.getName()) : member.getName());
        }
        adapter.clear();
        adapter.addAll(names);
        binding.roomTextCount.setText(getString(R.string.room_members, members.size()));
        showRound();
    }

    private void confirmLeave() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.room_leave_title)
                .setMessage(R.string.room_leave_message)
                .setPositiveButton(R.string.room_leave_ok, (dialog, which) -> {
                    RoomSession.leave(this);
                    finish();
                })
                .setNegativeButton(R.string.room_cancel, null)
                .show();
    }
}
