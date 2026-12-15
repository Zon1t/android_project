package com.example.minigames.core.nfc;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.SystemClock;
import android.provider.Settings;

import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;

/**
 * NFC 태그를 읽어 태그 ID를 알려준다. 게임 코드는 NfcAdapter를 직접 쓰지 않고 이 클래스를 쓴다.
 *
 * <p>사용법:
 * <pre>
 * reader = new NfcReader(this, tagId -> binding.text.setText(tagId));
 * // onResume
 * if (reader.getStatus() == NfcStatus.READY) reader.start(false); else reader.showNfcGuide();
 * // onPause
 * reader.stop();
 * </pre>
 *
 * <p>NFC는 화면이 켜지고 잠금이 풀린 상태에서만 읽힌다. 게임 화면에서는 FLAG_KEEP_SCREEN_ON을 켠다.
 */
public class NfcReader {

    /** 태그를 읽었을 때 호출된다. 항상 UI 스레드에서 호출되므로 바로 화면을 바꿔도 된다. */
    public interface Listener {
        void onTagRead(String tagId);
    }

    // 지원하는 태그 종류. NDEF 확인을 건너뛰어 ID만 빠르게 읽는다.
    private static final int READER_FLAGS = NfcAdapter.FLAG_READER_NFC_A
            | NfcAdapter.FLAG_READER_NFC_B
            | NfcAdapter.FLAG_READER_NFC_F
            | NfcAdapter.FLAG_READER_NFC_V
            | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK;

    private final Activity activity;
    private final Listener listener;
    private final NfcAdapter adapter;
    private final TagDebouncer debouncer = new TagDebouncer(NfcConfig.DUPLICATE_IGNORE_MS);

    public NfcReader(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.adapter = NfcAdapter.getDefaultAdapter(activity);
    }

    /** NFC 지원 여부와 켜짐 여부를 확인한다. */
    public NfcStatus getStatus() {
        if (adapter == null) {
            return NfcStatus.NOT_SUPPORTED;
        }
        return adapter.isEnabled() ? NfcStatus.READY : NfcStatus.DISABLED;
    }

    /**
     * 태그 읽기를 시작한다. onResume에서 부른다. NFC를 쓸 수 없으면 아무것도 하지 않는다.
     *
     * @param silent true면 태그를 찍을 때 시스템 소리를 내지 않는다 (마피아처럼 조용해야 하는 게임).
     */
    public void start(boolean silent) {
        if (getStatus() != NfcStatus.READY) {
            return;
        }
        int flags = READER_FLAGS;
        if (silent) {
            flags |= NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS;
        }
        adapter.enableReaderMode(activity, this::handleTag, flags, null);
    }

    /** 태그 읽기를 멈춘다. onPause에서 부른다. */
    public void stop() {
        if (adapter != null) {
            adapter.disableReaderMode(activity);
        }
    }

    /** 중복 인식 기록을 지운다. 새 라운드를 시작할 때 부르면 같은 태그도 바로 다시 인식된다. */
    public synchronized void resetDuplicateFilter() {
        debouncer.reset();
    }

    /** NFC가 없거나 꺼져 있을 때 안내 창을 띄운다. 꺼져 있으면 설정 화면으로 가는 버튼을 준다. */
    public void showNfcGuide() {
        NfcStatus status = getStatus();
        if (status == NfcStatus.READY) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(R.string.nfc_guide_title);
        if (status == NfcStatus.NOT_SUPPORTED) {
            builder.setMessage(R.string.nfc_guide_not_supported)
                    .setPositiveButton(R.string.nfc_guide_ok, null);
        } else {
            builder.setMessage(R.string.nfc_guide_disabled)
                    .setPositiveButton(R.string.nfc_guide_open_settings, (dialog, which) -> openNfcSettings())
                    .setNegativeButton(R.string.nfc_guide_cancel, null);
        }
        builder.show();
    }

    private void openNfcSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
        } catch (ActivityNotFoundException e) {
            // 일부 기기에는 NFC 설정 화면이 따로 없다. 무선 설정 화면을 대신 연다.
            activity.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
        }
    }

    // 태그 콜백은 백그라운드 스레드에서 온다. 중복을 거른 뒤 UI 스레드로 넘긴다.
    private void handleTag(Tag tag) {
        String tagId = TagIds.toHex(tag.getId());
        boolean accepted;
        synchronized (this) {
            accepted = debouncer.accept(tagId, SystemClock.elapsedRealtime());
        }
        if (accepted) {
            activity.runOnUiThread(() -> listener.onTagRead(tagId));
        }
    }
}
