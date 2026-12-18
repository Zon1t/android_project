package com.example.minigames.core.room;

import android.app.Activity;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.minigames.R;
import com.example.minigames.core.player.PlayerConfig;
import com.example.minigames.databinding.DialogRoomInputBinding;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

/**
 * 메인의 "여러 폰으로 하기" 버튼에서 시작하는 방 만들기와 참가 과정.
 * 고르기 → (QR 찍기 또는 번호 입력) → 이름 입력 → 연결 → 방 화면 순서로 창을 띄운다.
 */
public final class RoomEntry {

    private static final String TAG = "RoomEntry";

    private final Activity activity;
    private final RoomRepository repository = new RoomRepository();
    private AlertDialog progress;

    private RoomEntry(Activity activity) {
        this.activity = activity;
    }

    /** 방에 들어가 있으면 방 화면을, 아니면 만들기와 참가를 고르는 창을 연다. */
    public static void open(Activity activity) {
        if (!RoomRepository.isConfigured(activity)) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.room_menu_title)
                    .setMessage(R.string.room_error_not_configured)
                    .setPositiveButton(R.string.room_ok, null)
                    .show();
            return;
        }
        if (RoomSession.isInRoom(activity)) {
            RoomActivity.open(activity);
            return;
        }
        new RoomEntry(activity).showMenu();
    }

    private void showMenu() {
        String[] items = {
                activity.getString(R.string.room_menu_create),
                activity.getString(R.string.room_menu_scan),
                activity.getString(R.string.room_menu_code)};
        new AlertDialog.Builder(activity)
                .setTitle(R.string.room_menu_title)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        askName(name -> run(callback -> repository.createRoom(activity, name, callback)));
                    } else if (which == 1) {
                        scanQr();
                    } else {
                        askCode();
                    }
                })
                .setNegativeButton(R.string.room_cancel, null)
                .show();
    }

    // ---------- 참가할 방 고르기 ----------

    /**
     * 구글 코드 스캐너로 QR을 찍는다. 카메라 화면은 구글 플레이 서비스가 띄우므로 앱에 카메라 권한이 필요 없다.
     * 처음 쓸 때 스캐너를 내려받느라 잠깐 걸릴 수 있다.
     */
    private void scanQr() {
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        GmsBarcodeScanning.getClient(activity, options).startScan()
                .addOnSuccessListener(barcode -> {
                    String code = RoomCode.fromQrText(barcode.getRawValue());
                    if (code == null) {
                        toast(R.string.room_error_wrong_qr);
                    } else {
                        askName(name -> join(code, name));
                    }
                })
                .addOnFailureListener(error -> {
                    toast(R.string.room_error_scan);
                    askCode(); // 스캐너를 못 쓰는 폰도 번호로 들어올 수 있다.
                });
    }

    private void askCode() {
        showInput(R.string.room_code_title, R.string.room_code_hint, "",
                InputType.TYPE_CLASS_NUMBER, RoomConfig.CODE_LENGTH, text -> {
                    if (!RoomCode.isValid(text)) {
                        return activity.getString(R.string.room_code_error);
                    }
                    askName(name -> join(text, name));
                    return null;
                });
    }

    private void join(String code, String name) {
        // 같은 이름이 있으면 이름을 다시 묻고 같은 방으로 다시 해 본다.
        run(callback -> repository.joinRoom(activity, code, name, callback),
                () -> askName(other -> join(code, other)));
    }

    // ---------- 이름 ----------

    private interface NameHandler {
        void onName(String name);
    }

    private void askName(NameHandler handler) {
        showInput(R.string.room_name_title, R.string.room_name_hint, RoomSession.getName(activity),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME,
                PlayerConfig.MAX_NAME_LENGTH, text -> {
                    if (text.isEmpty()) {
                        return activity.getString(R.string.room_name_error);
                    }
                    handler.onName(text);
                    return null;
                });
    }

    // ---------- 공통 ----------

    /** 입력한 글자를 확인한다. 잘못됐으면 보여줄 오류 문구, 맞으면 null을 돌려준다. */
    private interface InputCheck {
        String check(String text);
    }

    private void showInput(@StringRes int title, @StringRes int hint, String initial,
                           int inputType, int maxLength, InputCheck check) {
        DialogRoomInputBinding view = DialogRoomInputBinding.inflate(activity.getLayoutInflater());
        EditText input = view.roomInput;
        input.setHint(hint);
        input.setInputType(inputType);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        input.setText(initial);
        input.setSelection(input.length());
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(view.getRoot())
                .setPositiveButton(R.string.room_ok, null)
                .setNegativeButton(R.string.room_cancel, null)
                .show();
        // 입력이 잘못됐을 때 창이 닫히지 않도록, 확인 버튼은 창을 띄운 뒤에 따로 연결한다.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String error = check.check(input.getText().toString().trim());
            if (error == null) {
                dialog.dismiss();
            } else {
                input.setError(error);
            }
        });
    }

    private interface Task {
        void start(RoomRepository.Callback<String> callback);
    }

    private void run(Task task) {
        run(task, null);
    }

    /**
     * 연결하는 동안 창을 띄워 두고, 끝나면 방 화면을 열거나 오류를 알린다.
     *
     * @param onNameTaken 같은 이름이 있을 때, 오류 창의 확인을 누른 뒤 할 일
     */
    private void run(Task task, Runnable onNameTaken) {
        progress = new AlertDialog.Builder(activity)
                .setMessage(R.string.room_working)
                .setCancelable(false)
                .show();
        task.start(new RoomRepository.Callback<String>() {
            @Override
            public void onSuccess(String code) {
                progress.dismiss();
                RoomSync.start(activity); // 참가자 목록, 라운드, 기록을 받기 시작한다.
                RoomActivity.open(activity);
            }

            @Override
            public void onFailure(@NonNull Exception error) {
                progress.dismiss();
                Log.w(TAG, "방 연결 실패", error); // 원인은 Logcat에서 확인한다.
                boolean nameTaken = error instanceof RoomRepository.NameTakenException;
                String message;
                if (error instanceof RoomRepository.RoomNotFoundException) {
                    message = activity.getString(R.string.room_error_not_found,
                            ((RoomRepository.RoomNotFoundException) error).getCode());
                } else if (nameTaken) {
                    message = activity.getString(R.string.room_error_name_taken);
                } else {
                    message = activity.getString(R.string.room_error_network);
                }
                new AlertDialog.Builder(activity)
                        .setTitle(R.string.room_menu_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.room_ok, (dialog, which) -> {
                            if (nameTaken && onNameTaken != null) {
                                onNameTaken.run();
                            }
                        })
                        .show();
            }
        });
    }

    private void toast(@StringRes int text) {
        Toast.makeText(activity, text, Toast.LENGTH_SHORT).show();
    }
}
