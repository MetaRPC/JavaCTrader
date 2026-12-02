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
 * @param opened        how many units of it are new, or null without a position. Less than you asked for means a partial fill.
 * @param candidates    every position that can be this one: more than one when others were opened at the same time
 * @param positionsRead false when the positions could not be read: then a position may be open although none was found
 */
public record MarketResult(Command command, Position position, BigDecimal opened, List<Position> candidates, boolean positionsRead) {

    /** True when the one position of this order was found. */
    public boolean hasPosition() {
        return position != null;
    }
}
