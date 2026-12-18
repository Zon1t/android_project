package com.example.minigames;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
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
import com.example.minigames.core.room.RoomSession;
import com.example.minigames.core.ui.ScreenBars;
import com.example.minigames.databinding.ActivityMainBinding;
import com.example.minigames.databinding.ItemMainGameBinding;

/** 게임 선택 화면. 게임 목록은 {@link GameCatalog}에서 읽어 한 줄씩 만든다. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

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
        // 등록 화면에서 돌아오면 인원 수가 바뀌었을 수 있으니 매번 다시 읽는다.
        int count = new PlayerStore(this).load().size();
        binding.mainBtnPlayers.setText(getString(R.string.main_btn_players, count));
        // 방 화면에서 나갔을 수 있으니 매번 다시 읽는다.
        String roomCode = RoomSession.getCode(this);
        binding.mainBtnRoom.setText(roomCode == null
                ? getString(R.string.room_btn_offline) : getString(R.string.room_btn_in_room, roomCode));
    }

    // GameCatalog의 게임마다 한 줄씩 만든다. 게임이 없으면 안내 문구를 보여준다.
    private void showGames() {
        binding.mainTextEmpty.setVisibility(GameCatalog.GAMES.isEmpty() ? View.VISIBLE : View.GONE);
        for (GameInfo game : GameCatalog.GAMES) {
            ItemMainGameBinding row = ItemMainGameBinding.inflate(
                    getLayoutInflater(), binding.mainGameList, true);
            row.mainGameTitle.setText(game.getTitleRes());
            row.getRoot().setOnClickListener(
                    v -> startActivity(new Intent(this, game.getActivity())));
        }
    }
}
