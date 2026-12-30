package dev.engine_room.flywheel.actorcheck;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static dev.engine_room.flywheel.actorcheck.Control.check;

final class Catalog {
    static final int SIZE = 253;
    static final int MAID_GROUPS = (SIZE + 2) / 3;
    static final int CHAIRS = 63;
    static final int GROUPS = MAID_GROUPS + CHAIRS / 3;

    static List<String> chairs(Set<String> ids) {
        check(ids.size() == CHAIRS && ids.stream().filter(Catalog::geo).count() == 1, "Unexpected chairs " + ids.size());
        return ids.stream().sorted().toList();
    }

    static boolean geo(String id) {
        return id.startsWith("geckolib:");
    }

    static List<String> sorted(Set<String> ids) {
        check(ids.size() == SIZE && ids.stream().filter(Catalog::geo).count() == 41, "Unexpected pack " + ids.size());
        return ids.stream().sorted(Comparator.comparing(Catalog::geo).reversed().thenComparing(Comparator.naturalOrder())).toList();
    }

    static String id(List<String> ids, int group, int slot) {
        return ids.get((offset(group) + slot) % ids.size());
    }

    static int offset(int group) {
        return 3 * (group < MAID_GROUPS ? group : group - MAID_GROUPS);
    }
}
