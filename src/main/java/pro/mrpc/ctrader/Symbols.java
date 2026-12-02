package pro.mrpc.ctrader;

import io.grpc.Status;
import pro.mrpc.ctrader.api.Instrument;
import pro.mrpc.ctrader.exceptions.ApiException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** The instruments of one connection. Symbol ids differ between accounts and brokers, so a list is never used for another connection. */
final class Symbols {

    private final Map<String, List<Instrument>> byName = new HashMap<>();
    private final Map<String, List<Instrument>> byFoldedName = new HashMap<>();
    private final Map<String, Instrument> byId = new HashMap<>();

    Symbols(List<Instrument> all) {
        for (Instrument i : all) {
            byName.computeIfAbsent(i.getName(), k -> new ArrayList<>()).add(i);
            byFoldedName.computeIfAbsent(fold(i.getName()), k -> new ArrayList<>()).add(i);
            byId.putIfAbsent(i.getId(), i);
        }
    }

    private static String fold(String name) {
        return name.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT);
    }

    /** By name in exactly this spelling, else by name in any case, else by id; null when there is none. */
    Instrument find(String nameOrId) {
        Instrument exact = only(byName.get(nameOrId), nameOrId);
        if (exact != null) {
            return exact;
        }
        Instrument folded = only(byFoldedName.get(fold(nameOrId)), nameOrId);
        return folded != null ? folded : byId.get(nameOrId);
    }

    Instrument byId(String id) {
        return byId.get(id);
    }

    private static Instrument only(List<Instrument> found, String asked) {
        if (found == null) {
            return null;
        }
        if (found.size() > 1) {
            throw new ApiException("SYMBOL_AMBIGUOUS", "SYMBOL_AMBIGUOUS: " + asked + " can be "
                    + found.stream().map(i -> i.getName() + " (id " + i.getId() + ")").collect(Collectors.joining(", ")) + ". Nothing was sent.",
                    Status.Code.FAILED_PRECONDITION, null);
        }
        return found.get(0);
    }
}
