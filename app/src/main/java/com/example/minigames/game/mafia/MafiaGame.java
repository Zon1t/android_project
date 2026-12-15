package com.example.minigames.game.mafia;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 마피아 한 판의 진행과 승패 판정.
 *
 * <pre>
 * MAFIA → DOCTOR → POLICE → MORNING → VOTE → VERDICT → (다음 날 밤) MAFIA ...
 * MORNING이나 VERDICT 뒤에 승패가 정해지면 FINISHED
 * </pre>
 *
 * 대상을 고르는 단계에서는 {@link #choose}, 결과를 알리는 단계에서는 {@link #next}를 부른다.
 */
final class MafiaGame {

    enum Phase {
        /** 밤: 마피아가 제거할 사람을 고른다 */
        MAFIA,
        /** 밤: 의사가 살릴 사람을 고른다 */
        DOCTOR,
        /** 밤: 경찰이 조사할 사람을 고른다 */
        POLICE,
        /** 아침: 밤사이 결과를 알린다 */
        MORNING,
        /** 낮: 토론하고 처형할 사람을 정한다 */
        VOTE,
        /** 낮: 투표 결과를 알린다 */
        VERDICT,
        FINISHED
    }

    enum Winner { MAFIA, CITIZENS }

    private final List<MafiaPlayer> players;
    private Phase phase = Phase.MAFIA;
    private int day = 1;
    private MafiaPlayer mafiaTarget;
    private MafiaPlayer doctorTarget;
    /** 방금 밤이나 투표에서 죽은 사람. 없으면 null. */
    private MafiaPlayer lastDeath;

    /** names와 roles는 같은 순서다. 첫 번째 사람이 1번이 된다. */
    MafiaGame(List<String> names, List<Role> roles) {
        if (names.size() != roles.size()) {
            throw new IllegalArgumentException("이름과 역할의 수가 다르다");
        }
        players = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            players.add(new MafiaPlayer(i + 1, names.get(i), roles.get(i)));
        }
    }

    Phase getPhase() {
        return phase;
    }

    /** 며칠째인지. 1부터 시작한다. */
    int getDay() {
        return day;
    }

    List<MafiaPlayer> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    MafiaPlayer getLastDeath() {
        return lastDeath;
    }

    /** 지금 단계에서 행동할 사람이 살아 있는지. 의사나 경찰이 죽었으면 false. */
    boolean hasLivingActor() {
        Role actor = getActor();
        return actor == null || count(actor) > 0;
    }

    /** 지금 단계에서 고를 수 있는 사람. */
    List<MafiaPlayer> getTargets() {
        List<MafiaPlayer> targets = new ArrayList<>();
        for (MafiaPlayer player : players) {
            // 마피아는 동료를, 경찰은 자신을 고를 수 없다. 의사는 자신도 살릴 수 있다.
            boolean excluded = (phase == Phase.MAFIA && player.getRole() == Role.MAFIA)
                    || (phase == Phase.POLICE && player.getRole() == Role.POLICE);
            if (player.isAlive() && !excluded) {
                targets.add(player);
            }
        }
        return targets;
    }

    /**
     * 대상을 정하고 다음 단계로 넘어간다.
     *
     * @param target 고른 사람. 의사나 경찰이 죽었거나 처형이 없으면 null.
     */
    void choose(MafiaPlayer target) {
        if (target != null && !getTargets().contains(target)) {
            throw new IllegalArgumentException("고를 수 없는 사람이다: " + target.getNumber());
        }
        switch (phase) {
            case MAFIA:
                mafiaTarget = target;
                phase = Phase.DOCTOR;
                break;
            case DOCTOR:
                doctorTarget = target;
                phase = Phase.POLICE;
                break;
            case POLICE:
                // 조사 결과는 화면에서 바로 보여주므로 저장하지 않는다.
                kill(mafiaTarget == doctorTarget ? null : mafiaTarget);
                phase = Phase.MORNING;
                break;
            case VOTE:
                kill(target);
                phase = Phase.VERDICT;
                break;
            default:
                throw new IllegalStateException("고르는 단계가 아니다: " + phase);
        }
    }

    /** 결과 발표를 마치고 다음 단계로 넘어간다. */
    void next() {
        if (phase != Phase.MORNING && phase != Phase.VERDICT) {
            throw new IllegalStateException("결과 발표 단계가 아니다: " + phase);
        }
        if (getWinner() != null) {
            phase = Phase.FINISHED;
        } else if (phase == Phase.MORNING) {
            phase = Phase.VOTE;
        } else {
            day++;
            mafiaTarget = null;
            doctorTarget = null;
            phase = Phase.MAFIA;
        }
    }

    /** 마피아가 모두 죽으면 시민 승리, 마피아가 나머지와 같거나 많아지면 마피아 승리. 아직이면 null. */
    Winner getWinner() {
        int mafia = count(Role.MAFIA);
        int others = count(Role.DOCTOR) + count(Role.POLICE) + count(Role.CITIZEN);
        if (mafia == 0) {
            return Winner.CITIZENS;
        }
        return mafia >= others ? Winner.MAFIA : null;
    }

    private Role getActor() {
        switch (phase) {
            case MAFIA:
                return Role.MAFIA;
            case DOCTOR:
                return Role.DOCTOR;
            case POLICE:
                return Role.POLICE;
            default:
                return null;
        }
    }

    private void kill(MafiaPlayer player) {
        lastDeath = player;
        if (player != null) {
            player.die();
        }
    }

    /** 살아 있는 사람 중 이 역할의 수. */
    private int count(Role role) {
        int count = 0;
        for (MafiaPlayer player : players) {
            if (player.isAlive() && player.getRole() == role) {
                count++;
            }
        }
        return count;
    }
}
