package com.example.minigames.game.mafia;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

/**
 * 사회자 목소리. TTS(글자를 음성으로 읽어주는 안드로이드 기능)로 안내를 읽는다.
 * 한국어 음성이 없는 폰에서도 게임이 멈추지 않도록, 읽는 데 걸릴 만한 시간만큼 기다린다.
 */
final class Narrator {

    /** 음성이 없을 때 한 글자를 읽는 데 걸린다고 보는 시간. */
    private static final long SILENT_MS_PER_CHAR = 150;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextToSpeech tts;
    private boolean available;

    /** 지금 읽는 안내의 번호. 멈춘 안내가 뒤늦게 끝났다고 알려와도 무시하기 위해 쓴다. */
    private int currentId;
    private Runnable onDone;

    /** @param onReady 음성 준비가 끝나면(실패해도) 메인 스레드에서 불린다. */
    Narrator(Context context, Runnable onReady) {
        tts = new TextToSpeech(context.getApplicationContext(), status -> handler.post(() -> {
            available = status == TextToSpeech.SUCCESS && setUpKorean();
            onReady.run();
        }));
    }

    private boolean setUpKorean() {
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
            }

            @Override
            public void onDone(String utteranceId) {
                handler.post(() -> finish(utteranceId));
            }

            @Override
            public void onError(String utteranceId) {
                handler.post(() -> finish(utteranceId));
            }
        });
        return tts.setLanguage(Locale.KOREAN) >= TextToSpeech.LANG_AVAILABLE;
    }

    boolean isAvailable() {
        return available;
    }

    /** 안내를 읽고, 다 읽으면 onDone을 부른다. 읽던 안내가 있으면 멈춘다. */
    void speak(String text, Runnable onDone) {
        stop();
        this.onDone = onDone;
        String id = String.valueOf(currentId);
        boolean started = available
                && tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS;
        if (!started) {
            handler.postDelayed(() -> finish(id), text.length() * SILENT_MS_PER_CHAR);
        }
    }

    /** 읽던 안내를 멈춘다. 멈춘 안내의 onDone은 불리지 않는다. */
    void stop() {
        currentId++;
        onDone = null;
        if (available) {
            tts.stop();
        }
    }

    /** 화면이 끝날 때 부른다. */
    void shutdown() {
        stop();
        tts.shutdown();
    }

    private void finish(String id) {
        if (!id.equals(String.valueOf(currentId)) || onDone == null) {
            return;
        }
        Runnable done = onDone;
        onDone = null;
        done.run();
    }
}
