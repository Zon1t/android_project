package com.example.minigames.core.ranking;

import java.util.ArrayList;
import java.util.List;

/**
 * 기록 모음을 저장용 문자열로 바꾸고 되돌린다. 안드로이드에 의존하지 않는다.
 *
 * <p>형식: 한 줄에 기록 하나, "플레이어번호[탭]값[탭]기록시각[탭]라운드[탭]이름".
 * 이름에는 탭과 줄바꿈이 들어갈 수 없다 (플레이어 등록에서 막는다).
 * 라운드가 없는 예전 형식("번호[탭]값[탭]시각[탭]이름")도 읽는다. 그 기록은 {@link ScoreRecord#LEGACY_ROUND} 라운드가 된다.
 */
final class RankingCodec {

    private RankingCodec() {
    }

    static String encode(Ranking ranking) {
        StringBuilder sb = new StringBuilder();
        for (ScoreRecord r : ranking.getAll()) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(r.getPlayerId()).append('\t')
                    .append(r.getValue()).append('\t')
                    .append(r.getRecordedAt()).append('\t')
                    .append(r.getRoundId()).append('\t')
                    .append(r.getPlayerName());
        }
        return sb.toString();
    }

    /** 저장된 문자열로 기록 모음을 만든다. 비어 있거나 형식이 깨졌으면 빈 기록 모음을 돌려준다. */
    static Ranking decode(String saved) {
        Ranking ranking = new Ranking();
        if (saved == null || saved.isEmpty()) {
            return ranking;
        }
        try {
            List<ScoreRecord> records = new ArrayList<>();
            for (String line : saved.split("\n")) {
                String[] parts = line.split("\t", 5);
                if (parts.length == 4) { // 라운드가 없는 예전 형식
                    records.add(new ScoreRecord(Integer.parseInt(parts[0]), parts[3],
                            Long.parseLong(parts[1]), Long.parseLong(parts[2]), ScoreRecord.LEGACY_ROUND));
                } else {
                    records.add(new ScoreRecord(Integer.parseInt(parts[0]), parts[4],
                            Long.parseLong(parts[1]), Long.parseLong(parts[2]), Long.parseLong(parts[3])));
                }
            }
            ranking.restore(records);
        } catch (RuntimeException e) {
            // 형식이 깨졌다. 앱이 죽지 않도록 빈 기록으로 시작한다.
            ranking.clear();
        }
        return ranking;
    }
}
