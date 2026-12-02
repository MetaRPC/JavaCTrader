package pro.mrpc.ctrader;

/**
 * One connection as it was when an operation started. The same id can later belong to another account (disconnect, then connect another one with
 * the same GUID), so the id alone does not name a connection.
 *
 * @param id       the connection id
 * @param serial   grows when the connection is closed or the id goes to another account; -1 means "not checked"
 * @param connects grows on every Connect: a symbol list is only good for one
 */
record Link(String id, long serial, long connects) {

    /** For a question that names its connection itself. */
    static Link unchecked(String id) {
        return new Link(id, -1, 0);
    }

    /** Enough of a connection id to recognise it, not enough to use it. */
    static String shortId(String id) {
        return id == null || id.isEmpty() ? "none" : id.length() <= 8 ? "..." : id.substring(0, 8) + "...";
    }

    @Override
    public String toString() {
        return "Link[" + shortId(id) + "]";
    }
}
