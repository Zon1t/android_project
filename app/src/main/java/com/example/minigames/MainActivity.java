package com.example.minigames;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.databinding.ActivityMainBinding;

/** 게임 선택 화면. 게임 목록은 아직 없다. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 상태 바와 내비게이션 바에 화면 내용이 가려지지 않도록 여백을 준다.
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.mainBtnPlayers.setOnClickListener(
                v -> startActivity(new Intent(this, PlayerSetupActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 등록 화면에서 돌아오면 인원 수가 바뀌었을 수 있으니 매번 다시 읽는다.
        int count = new PlayerStore(this).load().size();
        binding.mainBtnPlayers.setText(getString(R.string.main_btn_players, count));
    }
}
