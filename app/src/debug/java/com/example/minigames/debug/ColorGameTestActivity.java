package com.example.minigames.debug;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.minigames.databinding.ActivityColorGameTestBinding;
import com.example.minigames.game.colorsequence.ColorSequenceButtonActivity;
import com.example.minigames.game.sidestep.SideStepButtonActivity;

/** 색깔 게임을 태그 없이 버튼으로 해 보는 화면의 입구. debug 빌드에만 들어간다. */
public class ColorGameTestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityColorGameTestBinding binding =
                ActivityColorGameTestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        binding.colorTestBtnSidestep.setOnClickListener(
                view -> startActivity(new Intent(this, SideStepButtonActivity.class)));
        binding.colorTestBtnSequence.setOnClickListener(
                view -> startActivity(new Intent(this, ColorSequenceButtonActivity.class)));
    }
}
