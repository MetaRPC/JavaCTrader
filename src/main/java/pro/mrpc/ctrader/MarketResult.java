package pro.mrpc.ctrader;

import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.Position;

import java.math.BigDecimal;
import java.util.List;

/**
 * What became of a market order: the command, and the position that is really there.
 *
 * @param command       the last state of the order. COMPLETED means "processing finished", not "all of it was filled".
 * @param position      the position found, or null when there is none or when it is not clear which one it is
 * @param opened        how many units of it this order opened. Less than you asked for means a partial fill. Null means "cannot tell": there is
 *                      no position, or the order went against a position that was there before.
 * @param existedBefore true when the position was there before the order (an account that merges positions, also called netting). Then it holds
 *                      older units too: close only {@code opened}, and leave its stop loss alone.
 * @param candidates    every position that can be this one: more than one when others were opened at the same time
 * @param positionsRead false when the positions could not be read: then a position may be open although none was found
 */
public record MarketResult(Command command, Position position, BigDecimal opened, boolean existedBefore, List<Position> candidates, boolean positionsRead) {

    /** True when the one position of this order was found. */
    public boolean hasPosition() {
        return position != null;
    }

    /** True when that position holds only the units of this order. */
    public boolean isNew() {
        return position != null && !existedBefore;
    }
}
