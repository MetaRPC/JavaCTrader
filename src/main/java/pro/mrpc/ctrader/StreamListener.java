package pro.mrpc.ctrader;

import pro.mrpc.ctrader.exceptions.ApiException;

/** Told when a stream lost the service and is about to subscribe again. */
@FunctionalInterface
public interface StreamListener {

    /**
     * Runs on the thread that reads the stream. What it throws is ignored.
     *
     * @param stream OnQuotes, OnTrade or OnAccount
     * @param reason why; code STREAM_ENDED when the service ended the stream normally (it does when it is updated), STREAM_SILENT when no event
     *               came for 45 seconds
     */
    void reconnecting(String stream, ApiException reason);
}
