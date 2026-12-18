package com.example.minigames.core.room;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
        binding.roomTextHint.setVisibility(RoomSession.isHost(this) ? View.VISIBLE : View.GONE);
        binding.roomImageQr.setImageBitmap(
                QrImage.create(RoomCode.toQrText(code), RoomConfig.QR_SIZE_PX));

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        binding.roomListMembers.setAdapter(adapter);
        binding.roomListMembers.setOnItemClickListener(
                (parent, view, position, id) -> onMemberClick(position));
        showMembers(new ArrayList<>());

        binding.roomBtnMain.setOnClickListener(v -> finish());
        binding.roomBtnLeave.setOnClickListener(v -> confirmLeave());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (code != null) {
            membersListener = repository.listenMembers(code, this::showMembers);
        }
    }

    @Override
    protected void onStop() {
        if (membersListener != null) {
            membersListener.remove();
            membersListener = null;
        }
        super.onStop();
    }

    // 진행자가 참가자를 누르면, 지금 열린 라운드의 그 사람 기록을 지울지 묻는다. 지우면 그 사람이 다시 할 수 있다.
    private void onMemberClick(int position) {
        if (!RoomSession.isHost(this) || position >= shownMembers.size()) {
            return;
        }
        RoomMember member = shownMembers.get(position);
        String openGame = RoomSession.getOpenGame(this);
        long round = RoomSession.getOpenRound(this);
        if (openGame == null || !RoomSync.hasRecord(round, member.getUid())) {
            Toast.makeText(this, getString(R.string.room_record_none, member.getName()),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.room_record_delete_message, member.getName()))
                .setPositiveButton(R.string.room_record_delete_ok,
                        (dialog, which) -> RoomSync.deleteRecord(this, round, member.getUid()))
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
