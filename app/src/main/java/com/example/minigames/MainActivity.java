package com.example.minigames;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.core.ranking.RoundExit;
import com.example.minigames.core.room.RoomEntry;
import com.example.minigames.core.room.RoomGate;
import com.example.minigames.core.room.RoomNotifier;
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.room.RoomSync;
import com.example.minigames.core.ui.ScreenBars;
import com.example.minigames.databinding.ActivityMainBinding;
import com.example.minigames.databinding.ItemMainGameBinding;
import com.example.minigames.game.curling.CurlingConfig;

import java.util.ArrayList;
import java.util.List;

/** 게임 선택 화면. 게임 목록은 {@link GameCatalog}에서 읽어 한 줄씩 만든다. */
public class MainActivity extends AppCompatActivity {

    // 방의 참가자 폰에서 지금 할 수 없는 게임 줄의 진하기
    private static final float DIM_ALPHA = 0.35f;

    private ActivityMainBinding binding;
    // 게임 줄. 방의 참가자 폰에서 지금 열린 게임만 진하게 보여준다.
    private final List<View> gameRows = new ArrayList<>();
    // 다른 폰에서 방이 바뀌면(참가자, 열린 게임) 화면을 다시 그린다.
    private final Runnable roomChanged = this::showRoomState;

    // 라운드 알림(RoundReminder)에 쓰는 권한. 거부해도 알림만 안 뜨고 게임은 그대로 할 수 있다.
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScreenBars.onBlueTop(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 상태 바와 내비게이션 바에 화면 내용이 가려지지 않도록 여백을 준다.
        // 위쪽 여백은 파란 부분에 줘서 상태 바 뒤까지 파랗게 보이게 한다.
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, 0, bars.right, bars.bottom);
            binding.mainPanel.setPadding(0, bars.top, 0, 0);
            return insets;
        });

        binding.mainBtnPlayers.setOnClickListener(
                v -> startActivity(new Intent(this, PlayerSetupActivity.class)));
        binding.mainBtnOverall.setOnClickListener(v -> OverallResultActivity.open(this));
        binding.mainBtnRoom.setOnClickListener(v -> RoomEntry.open(this));

        showGames();
        RoomNotifier.install(this); // 방에서 앱을 벗어나면 라운드 상태를 알림으로 알린다.
        if (savedInstanceState == null) {
            askNotificationPermission();
        }
    }

    // 안드로이드 13부터는 알림을 띄우려면 허락을 받아야 한다. 게임 도중에 묻지 않도록 메인에서 묻는다.
    // 두 번 거부하면 안드로이드가 더는 묻지 않는다.
    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 라운드 도중에 앱을 완전히 닫았다면 알림이 남아 있을 수 있다.
        RoundExit.dismissReminder(this);
        // 방에 있으면 Firebase와 맞추기 시작한다(이미 하고 있으면 그대로).
        RoomSync.start(this);
        RoomSync.addListener(roomChanged);
        showRoomState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        RoomSync.removeListener(roomChanged);
    }

    // 인원 수, 방 버튼 글자, 게임 줄의 진하기. 등록 화면이나 방 화면에서 돌아오면 바뀌었을 수 있어 매번 다시 그린다.
    private void showRoomState() {
        int count = new PlayerStore(this).load().size();
        binding.mainBtnPlayers.setText(getString(R.string.main_btn_players, count));

        String roomCode = RoomSession.getCode(this);
        String openGame = RoomSession.getOpenGame(this);
        GameInfo open = openGame == null ? null : GameCatalog.find(openGame);
        boolean member = roomCode != null && !RoomSession.isHost(this);
        if (roomCode == null) {
            binding.mainBtnRoom.setText(R.string.room_btn_offline);
        } else if (open != null) {
            binding.mainBtnRoom.setText(getString(R.string.room_btn_open_game,
                    roomCode, getString(open.getTitleRes())));
        } else if (RoomSession.isHost(this)) {
            binding.mainBtnRoom.setText(getString(R.string.room_btn_host, roomCode));
        } else {
            binding.mainBtnRoom.setText(getString(R.string.room_btn_in_room, roomCode));
        }
        for (int i = 0; i < gameRows.size(); i++) {
            boolean dim = member && !GameCatalog.GAMES.get(i).getId().equals(openGame);
            gameRows.get(i).setAlpha(dim ? DIM_ALPHA : 1f);
        }
    }

    // 방의 진행자: 지금 라운드의 게임이면 바로 들어가고, 다른 게임이면 새 라운드를 시작할지 묻는다.
    // 방의 참가자: 진행자가 연 게임에만 들어간다. 폰 한 대: 바로 들어간다.
    private void openGame(GameInfo game) {
        if (RoomSession.isHost(this) && !game.getId().equals(RoomSession.getOpenGame(this))) {
            String title = getString(game.getTitleRes());
            String current = RoomSession.getOpenTitle(this);
            new AlertDialog.Builder(this)
                    .setMessage(current == null
                            ? getString(R.string.room_start_message, title)
                            : getString(R.string.room_start_replace_message, current, title))
                    .setPositiveButton(R.string.room_start_ok, (d, which) -> {
                        RoomSync.startRound(this, game.getId(), title);
                        startActivity(new Intent(this, game.getActivity()));
                    })
                    .setNegativeButton(R.string.room_cancel, null)
                    .show();
            return;
        }
        if (RoomSession.isInRoom(this)) {
            RoomGate.Result gate = RoomGate.check(RoomSession.isHost(this),
                    RoomSession.getOpenGame(this), game.getId(),
                    CurlingConfig.GAME_ID.equals(game.getId()));
            if (gate != RoomGate.Result.PLAY) {
                new AlertDialog.Builder(this)
                        .setMessage(gate == RoomGate.Result.HOST_ONLY
                                ? R.string.room_gate_host_only : R.string.room_gate_not_open)
                        .setPositiveButton(R.string.room_ok, null)
                        .show();
                return;
            }
        }
        startActivity(new Intent(this, game.getActivity()));
    }

    // GameCatalog의 게임마다 한 줄씩 만든다. 게임이 없으면 안내 문구를 보여준다.
    private void showGames() {
        binding.mainTextEmpty.setVisibility(GameCatalog.GAMES.isEmpty() ? View.VISIBLE : View.GONE);
        for (GameInfo game : GameCatalog.GAMES) {
            ItemMainGameBinding row = ItemMainGameBinding.inflate(
                    getLayoutInflater(), binding.mainGameList, true);
            row.mainGameTitle.setText(game.getTitleRes());
            row.getRoot().setOnClickListener(v -> openGame(game));
            gameRows.add(row.getRoot());
        }
    }
}
