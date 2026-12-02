package pro.mrpc.ctrader;

import com.fasterxml.jackson.annotation.JsonValue;
import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.Position;

import java.math.BigDecimal;
import java.util.List;

/**
 * What became of a market order: the command, and the position that is really there.
 *
 * @param command       the last state of the order. COMPLETED means "processing finished", not "all of it was filled".
 * @param position      the position the broker itself names for this order, or null. A position that only looks right (same symbol, side or size)
 *                      is never taken: another program can have opened it at the same moment. Those are in {@code candidates}.
 * @param opened        how many units of it this order opened. Less than you asked for means a partial fill. Null means "cannot tell": there is
 *                      no position, the order went against a position that was there before, or more units are there than you ordered.
 * @param existedBefore true when the position was there before the order (an account that merges positions, also called netting). Then it holds
 *                      older units too: close only {@code opened}, and leave its stop loss alone.
 * @param candidates    without a position named by the broker: positions of the symbol that are new or changed. One of them may be this order's
 * @param olderChanged  true when an older position of the symbol is gone or smaller now. It is not known whether this order did that
 * @param positionsRead false when the positions could not be read: then a position may be open although none was found
 */
public record MarketResult(Command command, Position position, BigDecimal opened, boolean existedBefore, List<Position> candidates, boolean olderChanged,
                           boolean positionsRead) {

    /** True when the one position of this order was found. */
    public boolean hasPosition() {
        return position != null;
    }

    /** True when nothing at all changed on the symbol: no position, no candidate, no older position that is gone or smaller. */
    public boolean nothingChanged() {
        return position == null && candidates.isEmpty() && !olderChanged && positionsRead;
    }

    /** True when that position holds only the units of this order. */
    public boolean isNew() {
        return position != null && !existedBefore;
    }

    /** One line. Jackson writes the same: it cannot read the generated messages inside. */
    @JsonValue
    @Override
    public String toString() {
        return "MarketResult[" + "command=" + text(command) + ", " + "position=" + text(position) + ", " + "opened=" + opened + ", " + "existedBefore=" + existedBefore + ", " + "candidates=" + text(candidates) + ", " + "olderChanged=" + olderChanged + ", " + "positionsRead=" + positionsRead + "]";
    }

    private static String text(Object message) {
        return String.valueOf(message).replaceAll("\\s+", " ").trim();
    }
}
