package pro.mrpc.ctrader;

import com.fasterxml.jackson.annotation.JsonValue;
import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.CommandState;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.io.Serializable;

/**
 * What became of one position in closeAll.
 *
 * @param positionId      the position
 * @param clientRequestId the id of the close that was sent, or null when none was sent
 * @param command         the answer, or null
 * @param error           the error, or null
 * @param attempted       false when closeAll stopped before this position: nothing was sent for it
 */
public record CloseResult(String positionId, String clientRequestId, Command command, ApiException error, boolean attempted) implements Serializable {

    /** True when it is not known whether the position was closed. Ask resolveOutcome and check the positions. */
    public boolean isUnknown() {
        return error instanceof TradeOutcomeUnknownException || command != null && (command.getState() == CommandState.EXECUTION_UNKNOWN
                || command.getState() == CommandState.COMMAND_STATE_UNSPECIFIED || command.getState() == CommandState.UNRECOGNIZED);
    }

    /** One line. Jackson writes the same: it cannot read the generated messages inside. */
    @JsonValue
    @Override
    public String toString() {
        return "CloseResult[" + "positionId=" + positionId + ", " + "clientRequestId=" + clientRequestId + ", " + "command=" + text(command) + ", " + "error=" + error + ", " + "attempted=" + attempted + "]";
    }

    private static String text(Object message) {
        return String.valueOf(message).replaceAll("\\s+", " ").trim();
    }
}
