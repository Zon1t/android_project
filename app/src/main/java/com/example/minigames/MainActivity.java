package com.example.minigames;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.core.nfc.ColorBlock;
import com.example.minigames.core.nfc.ColorBlockSetupActivity;
import com.example.minigames.core.nfc.ColorBlockStore;
import com.example.minigames.core.player.PlayerSetupActivity;
import com.example.minigames.core.player.PlayerStore;
import com.example.minigames.databinding.ActivityMainBinding;

/** 게임 선택 화면. 게임 목록은 {@link GameCatalog}에서 읽어 버튼으로 만든다. */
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
        binding.mainBtnBlocks.setOnClickListener(
                v -> startActivity(new Intent(this, ColorBlockSetupActivity.class)));

        showGames();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 등록 화면에서 돌아오면 인원 수가 바뀌었을 수 있으니 매번 다시 읽는다.
        int count = new PlayerStore(this).load().size();
        binding.mainBtnPlayers.setText(getString(R.string.main_btn_players, count));
        int blocks = new ColorBlockStore(this).load().registeredCount();
        binding.mainBtnBlocks.setText(
                getString(R.string.main_btn_blocks, blocks, ColorBlock.values().length));
    }

    // GameCatalog의 게임마다 버튼을 하나씩 만든다. 게임이 없으면 안내 문구를 보여준다.
    private void showGames() {
        binding.mainTextEmpty.setVisibility(GameCatalog.GAMES.isEmpty() ? View.VISIBLE : View.GONE);
        for (GameInfo game : GameCatalog.GAMES) {
            Button button = new Button(this);
            button.setText(game.getTitleRes());
            button.setOnClickListener(v -> startActivity(new Intent(this, game.getActivity())));
            binding.mainGameList.addView(button, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }
}
