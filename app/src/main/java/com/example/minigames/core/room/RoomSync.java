package com.example.minigames.core.room;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.minigames.core.ranking.RankingStore;
import com.example.minigames.core.ranking.ScoreRecord;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 방에 들어가 있는 동안 Firebase와 이 폰을 맞춘다. 앱 전체에서 하나만 돈다.
 *
 * <p>하는 일:
 * <ul>
 *   <li>참가자 목록, 지금 열린 라운드, 모든 기록을 실시간으로 받아 폰에 저장한다
 *       ({@link RoomSession}, {@link RankingStore})</li>
 *   <li>이 폰에서 세운 기록과 취소를 Firebase에 올린다</li>
 * </ul>
 *
 * <p>그래서 게임 화면과 종합 순위 화면은 폰 한 대로 할 때와 똑같이 폰에 저장된 기록을 읽기만 하면 된다.
 * 다른 폰의 기록이 들어오면 {@link #addListener}로 등록한 화면에 알려 다시 그리게 한다.
 *
 * <p>Firebase의 결과는 항상 메인 스레드로 오므로 화면을 바로 바꿔도 된다.
 */
public final class RoomSync {

    // 지금 받고 있는 방 번호. 같은 방이면 다시 연결하지 않는다.
    private static String listeningCode;
    private static final List<ListenerRegistration> registrations = new ArrayList<>();
    // 방의 모든 기록. 문서 이름 → 기록.
    private static final Map<String, RoomRecord> records = new LinkedHashMap<>();
    private static final List<Runnable> listeners = new ArrayList<>();
    private static final Handler handler = new Handler(Looper.getMainLooper());

    private RoomSync() {
    }

    /** 방에 들어가 있으면 받기 시작한다. 이미 받고 있으면 아무 일도 하지 않으므로 화면마다 불러도 된다. */
    public static void start(Context context) {
        Context app = context.getApplicationContext();
        String code = RoomSession.getCode(app);
        if (code == null || !RoomRepository.isConfigured(app) || code.equals(listeningCode)) {
            return;
        }
        stop();
        listeningCode = code;
        RoomRepository repo = new RoomRepository();
        repo.signIn(new RoomRepository.Callback<String>() {
            @Override
            public void onSuccess(String uid) {
                if (!code.equals(listeningCode)) {
                    return; // 그사이 방을 나갔다.
                }
                RoomSession.setUid(app, uid);
                // 하나라도 끊기면 모두 끊고 잠시 뒤 다시 잇는다. 예: 보안 규칙을 고치기 전에 연결했을 때
                Runnable onError = () -> retryLater(app);
                registrations.add(repo.listenRoom(code, (game, round, title) -> {
                    RoomSession.setOpenRound(app, game, round, title);
                    notifyChanged();
                }, onError));
                registrations.add(repo.listenMembers(code, members -> {
                    RoomSession.setMembers(app, members);
                    notifyChanged();
                }, onError));
                registrations.add(repo.listenRecords(code, list -> {
                    records.clear();
                    for (RoomRecord r : list) {
                        records.put(r.getDocId(), r);
                    }
                    saveLocal(app);
                    notifyChanged();
                }, onError));
            }

            @Override
            public void onFailure(@NonNull Exception error) {
                retryLater(app);
            }
        });
    }

    private static void retryLater(Context app) {
        stop();
        handler.postDelayed(() -> start(app), RoomConfig.SYNC_RETRY_MS);
    }

    /** 받기를 멈춘다. 방을 나갈 때 부른다. */
    public static void stop() {
        handler.removeCallbacksAndMessages(null);
        RoomNotifier.cancel();
        for (ListenerRegistration r : registrations) {
            r.remove();
        }
        registrations.clear();
        records.clear();
        listeningCode = null;
    }

    /** 방의 무언가가 바뀌면 불린다. 화면의 onResume에서 등록하고 onPause에서 지운다. */
    public static void addListener(Runnable listener) {
        listeners.add(listener);
    }

    public static void removeListener(Runnable listener) {
        listeners.remove(listener);
    }

    /**
     * 진행자가 메인에서 게임을 골라 새 라운드를 시작한다. 열려 있던 라운드는 끝난다.
     * 라운드는 진행자가 끝낼 때까지 열려 있어서, 진행자는 게임 화면과 메인을 오가도 된다.
     *
     * @param title 화면에 보일 게임 이름. 방 화면과 참가자 폰이 쓴다
     */
    public static void startRound(Context context, String gameId, String title) {
        String code = codeIfReady(context);
        if (code == null || !RoomSession.isHost(context)) {
            return;
        }
        long roundId = System.currentTimeMillis(); // 시작한 시각이라 나중 라운드일수록 크다.
        RoomSession.setOpenRound(context, gameId, roundId, title);
        new RoomRepository().openRound(code, gameId, roundId, title);
        notifyChanged();
    }

    /** 진행자가 라운드를 끝낸다. 참가자 폰의 게임 화면도 닫힌다. 참가자는 아무 일도 하지 않는다. */
    public static void closeRound(Context context) {
        String code = codeIfReady(context);
        if (code == null || !RoomSession.isHost(context) || RoomSession.getOpenGame(context) == null) {
            return;
        }
        RoomSession.setOpenRound(context, null, 0L, null);
        new RoomRepository().closeRound(code);
        notifyChanged();
    }

    /** 이 폰에서 세운 기록을 올린다. 진행자가 다른 참가자 대신 기록한 것도 그 사람의 기록으로 올린다. */
    public static void pushRecord(Context context, String gameId, ScoreRecord record) {
        String code = codeIfReady(context);
        String uid = RoomSession.findUid(context, record.getPlayerId());
        if (code == null || uid == null) {
            return;
        }
        RoomRecord roomRecord = new RoomRecord(uid, gameId, record);
        records.put(roomRecord.getDocId(), roomRecord);
        new RoomRepository().putRecord(code, roomRecord);
    }

    /**
     * 라운드를 취소한다. 진행자는 라운드의 기록을 모두 지우고, 참가자는 자기 기록만 지운다.
     * 다른 사람의 기록은 그 사람 폰의 것이라 참가자가 지우지 않는다.
     */
    public static void cancelRound(Context context, String gameId, long roundId) {
        Context app = context.getApplicationContext();
        String code = codeIfReady(app);
        if (code == null) {
            return;
        }
        boolean host = RoomSession.isHost(app);
        String myUid = RoomSession.getUid(app);
        RoomRepository repo = new RoomRepository();
        for (RoomRecord r : new ArrayList<>(records.values())) {
            boolean sameRound = r.getGameId().equals(gameId) && r.getRecord().getRoundId() == roundId;
            if (sameRound && (host || r.getUid().equals(myUid))) {
                records.remove(r.getDocId());
                repo.deleteRecord(code, r.getDocId());
            }
        }
        saveLocal(app);
        notifyChanged();
    }

    /** 이 라운드에 이 사람의 기록이 있는지. */
    public static boolean hasRecord(long roundId, String uid) {
        return records.containsKey(RoomRecord.docId(roundId, uid));
    }

    /**
     * 진행자가 참가자 한 명의 이번 라운드 기록을 지운다. 참가자는 라운드마다 한 번만 하므로,
     * 실수로 잘못됐을 때 진행자가 지워 주면 그 사람이 다시 할 수 있다.
     */
    public static void deleteRecord(Context context, long roundId, String uid) {
        Context app = context.getApplicationContext();
        String code = codeIfReady(app);
        String docId = RoomRecord.docId(roundId, uid);
        if (code == null || !RoomSession.isHost(app) || records.remove(docId) == null) {
            return;
        }
        new RoomRepository().deleteRecord(code, docId);
        saveLocal(app);
        notifyChanged();
    }

    // 받은 기록을 게임별로 나눠 폰에 저장한다. 게임 화면은 여기 저장된 것을 읽는다.
    private static void saveLocal(Context app) {
        Map<String, List<ScoreRecord>> byGame = new HashMap<>();
        for (RoomRecord r : records.values()) {
            List<ScoreRecord> list = byGame.get(r.getGameId());
            if (list == null) {
                list = new ArrayList<>();
                byGame.put(r.getGameId(), list);
            }
            list.add(r.getRecord());
        }
        new RankingStore(app).replaceAll(byGame);
    }

    private static void notifyChanged() {
        RoomNotifier.update(); // 앱 밖에 있으면 알림 내용도 바꾼다.
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    @Nullable
    private static String codeIfReady(Context context) {
        return RoomRepository.isConfigured(context) ? RoomSession.getCode(context) : null;
    }
}
