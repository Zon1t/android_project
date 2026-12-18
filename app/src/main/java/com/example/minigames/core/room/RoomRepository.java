package com.example.minigames.core.room;

import android.content.Context;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.minigames.core.ranking.ScoreRecord;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Firebase에 방과 참가자를 저장하고 불러온다. 게임 화면은 이 클래스를 직접 쓰지 않는다.
 *
 * <p>저장 구조 (Firestore):
 * <pre>
 * rooms/{방 번호}                    hostUid, createdAt, openGame, openRound, openTitle
 * rooms/{방 번호}/players/{uid}      name, joinedAt
 * rooms/{방 번호}/records/{라운드_uid} uid, name, gameId, roundId, value, recordedAt
 * </pre>
 * openGame, openRound, openTitle은 진행자가 지금 연 게임, 라운드, 게임 이름이다. 열린 게임이 없으면 비어 있다.
 *
 * <p>로그인 화면은 없다. 처음 쓸 때 Firebase 익명 로그인으로 폰마다 고유 ID(uid)를 받는다.
 * 누가 무엇을 쓸 수 있는지는 레포의 firestore.rules가 정한다.
 *
 * <p>결과는 모두 콜백으로 화면(메인 스레드)에 돌려준다. Firebase는 인터넷을 거치므로 바로 돌아오지 않는다.
 */
public final class RoomRepository {

    /** 오래 걸리는 작업의 결과를 받는다. */
    public interface Callback<T> {
        void onSuccess(T value);

        void onFailure(@NonNull Exception error);
    }

    /** 참가자 목록이 바뀔 때마다 받는다. */
    public interface MembersListener {
        void onMembers(List<RoomMember> members);
    }

    /** 방 문서(지금 열린 게임과 라운드)가 바뀔 때마다 받는다. */
    public interface RoomListener {
        void onRoom(@Nullable String openGame, long openRound, @Nullable String openTitle);
    }

    /** 방의 기록이 바뀔 때마다 모든 기록을 받는다. */
    public interface RecordsListener {
        void onRecords(List<RoomRecord> records);
    }

    /** 방에 같은 이름이 이미 있을 때. 순위표에서 누가 누군지 헷갈리지 않게 막는다. */
    public static final class NameTakenException extends Exception {
        NameTakenException(String name) {
            super("같은 이름이 있다: " + name);
        }
    }

    /** 입력한 번호의 방이 없을 때. */
    public static final class RoomNotFoundException extends Exception {
        private final String code;

        RoomNotFoundException(String code) {
            super("방이 없다: " + code);
            this.code = code;
        }

        public String getCode() {
            return code;
        }
    }

    private static final String ROOMS = "rooms";
    private static final String PLAYERS = "players";
    private static final String FIELD_HOST = "hostUid";
    private static final String FIELD_CREATED = "createdAt";
    private static final String FIELD_NAME = "name";
    private static final String FIELD_JOINED = "joinedAt";
    private static final String RECORDS = "records";
    private static final String FIELD_OPEN_GAME = "openGame";
    private static final String FIELD_OPEN_ROUND = "openRound";
    private static final String FIELD_OPEN_TITLE = "openTitle";
    private static final String FIELD_UID = "uid";
    private static final String FIELD_GAME = "gameId";
    private static final String FIELD_ROUND = "roundId";
    private static final String FIELD_VALUE = "value";
    private static final String FIELD_RECORDED = "recordedAt";
    private static final String TAG = "RoomRepository";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final Random random = new SecureRandom();

    /**
     * Firebase 설정 파일(google-services.json)을 넣고 빌드했는지.
     * 없으면 방 기능을 쓸 수 없으니, 이 클래스를 만들기 전에 확인한다.
     */
    public static boolean isConfigured(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }

    /** 이미 로그인했으면 이 폰의 uid, 아니면 null. */
    public String getUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? null : user.getUid();
    }

    /** 이 폰의 uid. 처음이면 익명 로그인부터 한다. */
    public void signIn(Callback<String> callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            callback.onSuccess(user.getUid());
            return;
        }
        auth.signInAnonymously()
                .addOnSuccessListener(result -> callback.onSuccess(result.getUser().getUid()))
                .addOnFailureListener(callback::onFailure);
    }

    /** 새 방을 만들고 진행자를 첫 참가자로 넣는다. 성공하면 방 번호를 돌려준다. */
    public void createRoom(Context context, String name, Callback<String> callback) {
        signIn(new Callback<String>() {
            @Override
            public void onSuccess(String uid) {
                tryCreate(context, uid, name, RoomConfig.CREATE_ATTEMPTS, callback);
            }

            @Override
            public void onFailure(@NonNull Exception error) {
                callback.onFailure(error);
            }
        });
    }

    // 무작위 번호가 이미 쓰이고 있으면 다른 번호로 다시 해 본다.
    private void tryCreate(Context context, String uid, String name, int attemptsLeft,
                           Callback<String> callback) {
        String code = RoomCode.random(random);
        DocumentReference roomRef = room(code);
        // 트랜잭션: 번호가 비었는지 확인하는 것과 만드는 것을 한 번에 한다. 그사이 다른 폰이 같은 번호를 가져가지 못한다.
        db.runTransaction(transaction -> {
            if (transaction.get(roomRef).exists()) {
                throw new FirebaseFirestoreException("이미 쓰는 방 번호",
                        FirebaseFirestoreException.Code.ALREADY_EXISTS);
            }
            Map<String, Object> roomData = new HashMap<>();
            roomData.put(FIELD_HOST, uid);
            roomData.put(FIELD_CREATED, FieldValue.serverTimestamp());
            transaction.set(roomRef, roomData);
            transaction.set(roomRef.collection(PLAYERS).document(uid), memberData(name));
            return null;
        }).addOnSuccessListener(unused -> {
            RoomSession.enter(context, code, true, name, uid);
            callback.onSuccess(code);
        }).addOnFailureListener(error -> {
            boolean taken = error instanceof FirebaseFirestoreException
                    && ((FirebaseFirestoreException) error).getCode()
                    == FirebaseFirestoreException.Code.ALREADY_EXISTS;
            if (taken && attemptsLeft > 1) {
                tryCreate(context, uid, name, attemptsLeft - 1, callback);
            } else {
                callback.onFailure(error);
            }
        });
    }

    /**
     * 번호로 방에 들어간다. 같은 폰으로 다시 들어오면 이름만 바뀌고 기록은 그대로다.
     * 방을 만든 폰으로 다시 들어오면 진행자로 돌아온다.
     */
    public void joinRoom(Context context, String code, String name, Callback<String> callback) {
        signIn(new Callback<String>() {
            @Override
            public void onSuccess(String uid) {
                room(code).get().addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onFailure(new RoomNotFoundException(code));
                        return;
                    }
                    boolean host = uid.equals(snapshot.getString(FIELD_HOST));
                    players(code).get().addOnSuccessListener(members -> {
                        for (DocumentSnapshot doc : members.getDocuments()) {
                            // 같은 폰으로 다시 들어오는 것은 괜찮다. 다른 폰이 같은 이름을 쓰면 막는다.
                            if (!doc.getId().equals(uid) && name.equalsIgnoreCase(doc.getString(FIELD_NAME))) {
                                callback.onFailure(new NameTakenException(name));
                                return;
                            }
                        }
                        players(code).document(uid).set(memberData(name))
                                .addOnSuccessListener(unused -> {
                                    RoomSession.enter(context, code, host, name, uid);
                                    callback.onSuccess(code);
                                })
                                .addOnFailureListener(callback::onFailure);
                    }).addOnFailureListener(callback::onFailure);
                }).addOnFailureListener(callback::onFailure);
            }

            @Override
            public void onFailure(@NonNull Exception error) {
                callback.onFailure(error);
            }
        });
    }

    /** 참가자 목록을 들어온 순서대로 받고, 바뀔 때마다 다시 받는다. 화면을 떠날 때 remove()로 끊는다. */
    public ListenerRegistration listenMembers(String code, MembersListener listener) {
        return listenMembers(code, listener, null);
    }

    /**
     * @param onError 연결이 끊겼을 때 할 일. Firestore는 권한 거부 등으로 오류가 나면 그 연결을 다시 잇지 않는다.
     */
    public ListenerRegistration listenMembers(String code, MembersListener listener,
                                              @Nullable Runnable onError) {
        return players(code).orderBy(FIELD_JOINED, Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) {
                        reportError(error, onError);
                        return;
                    }
                    List<RoomMember> members = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String name = doc.getString(FIELD_NAME);
                        members.add(new RoomMember(doc.getId(), name == null ? "" : name));
                    }
                    listener.onMembers(members);
                });
    }

    /** 지금 열린 게임과 라운드를 받고, 바뀔 때마다 다시 받는다. */
    public ListenerRegistration listenRoom(String code, RoomListener listener, @Nullable Runnable onError) {
        return room(code).addSnapshotListener((snapshot, error) -> {
            if (snapshot == null) {
                reportError(error, onError);
                return;
            }
            if (!snapshot.exists()) {
                return;
            }
            Long round = snapshot.getLong(FIELD_OPEN_ROUND);
            listener.onRoom(snapshot.getString(FIELD_OPEN_GAME), round == null ? 0L : round,
                    snapshot.getString(FIELD_OPEN_TITLE));
        });
    }

    /** 방의 모든 기록을 받고, 누군가 기록하거나 취소할 때마다 다시 받는다. */
    public ListenerRegistration listenRecords(String code, RecordsListener listener,
                                              @Nullable Runnable onError) {
        return records(code).addSnapshotListener((snapshot, error) -> {
            if (snapshot == null) {
                reportError(error, onError);
                return;
            }
            List<RoomRecord> result = new ArrayList<>();
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                String uid = doc.getString(FIELD_UID);
                String game = doc.getString(FIELD_GAME);
                String name = doc.getString(FIELD_NAME);
                Long round = doc.getLong(FIELD_ROUND);
                Long value = doc.getLong(FIELD_VALUE);
                Long recordedAt = doc.getLong(FIELD_RECORDED);
                if (uid == null || game == null || round == null || value == null || recordedAt == null) {
                    continue; // 형식이 깨진 기록은 건너뛴다.
                }
                result.add(new RoomRecord(uid, game, new ScoreRecord(RoomMember.playerId(uid),
                        name == null ? "" : name, value, recordedAt, round)));
            }
            listener.onRecords(result);
        });
    }

    /** 진행자가 라운드를 시작했다. 참가자 폰은 이 게임에만 들어갈 수 있다. */
    public void openRound(String code, String gameId, long roundId, String title) {
        room(code).update(FIELD_OPEN_GAME, gameId, FIELD_OPEN_ROUND, roundId, FIELD_OPEN_TITLE, title)
                .addOnFailureListener(e -> Log.w(TAG, "라운드 열기 실패", e));
    }

    /** 진행자가 라운드를 끝냈다. */
    public void closeRound(String code) {
        room(code).update(FIELD_OPEN_GAME, null, FIELD_OPEN_ROUND, null, FIELD_OPEN_TITLE, null)
                .addOnFailureListener(e -> Log.w(TAG, "라운드 닫기 실패", e));
    }

    /**
     * 기록을 저장한다. 같은 라운드의 같은 사람이면 덮어쓴다.
     * 인터넷이 잠깐 끊겨도 Firestore가 폰에 모아 두었다가 다시 연결되면 보낸다.
     */
    public void putRecord(String code, RoomRecord record) {
        ScoreRecord r = record.getRecord();
        Map<String, Object> data = new HashMap<>();
        data.put(FIELD_UID, record.getUid());
        data.put(FIELD_NAME, r.getPlayerName());
        data.put(FIELD_GAME, record.getGameId());
        data.put(FIELD_ROUND, r.getRoundId());
        data.put(FIELD_VALUE, r.getValue());
        data.put(FIELD_RECORDED, r.getRecordedAt());
        records(code).document(record.getDocId()).set(data)
                .addOnFailureListener(e -> Log.w(TAG, "기록 저장 실패", e));
    }

    public void deleteRecord(String code, String docId) {
        records(code).document(docId).delete()
                .addOnFailureListener(e -> Log.w(TAG, "기록 지우기 실패", e));
    }

    private static void reportError(@Nullable Exception error, @Nullable Runnable onError) {
        Log.w(TAG, "실시간 연결 끊김", error);
        if (onError != null) {
            onError.run();
        }
    }

    private Map<String, Object> memberData(String name) {
        Map<String, Object> data = new HashMap<>();
        data.put(FIELD_NAME, name);
        data.put(FIELD_JOINED, FieldValue.serverTimestamp());
        return data;
    }

    private DocumentReference room(String code) {
        return db.collection(ROOMS).document(code);
    }

    private CollectionReference players(String code) {
        return room(code).collection(PLAYERS);
    }

    private CollectionReference records(String code) {
        return room(code).collection(RECORDS);
    }
}
