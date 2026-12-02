# Billing and trial

!!! danger "An open connection costs money until you disconnect it"
    - The first hour is the minimum.
    - Ending your program, or `account.close()`, does **not** stop it.
    - Call `disconnect()` in a `finally` block.

```java
try (CTraderAccount account = new CTraderAccount("your_mrpc_api_key")) {
    try {
        // sign in, connect, work
    } finally {
        for (String id : account.getConnectionIds()) {
            account.disconnect(id);
        }
    }
}
```

## Several connections

Connecting again does not close the earlier connection. `getConnectionIds()` lists every connection this object opened and did not disconnect. Close one with `disconnect(connectionId)`.

A `connect` whose answer was lost may have opened a connection. Its id is in the list too. Call `connect` again with the same account and grant: the SDK asks for the same connection and opens no second one.

To use one connection on every run, make a GUID once and give it to the constructor:

```java
new CTraderAccount("your_mrpc_api_key", null, "your-guid");
```

## Trial

Without an API key you are on a trial (`account.isTrial()`):

- about 15 minutes per sign-in
- at most 3 connections per sign-in, and a limited number of starts
- the service chooses the connection ids: a GUID you give is ignored
- the connection id is the only secret, so do not show it to anybody
- **never leave a trial trading on its own**: it ends while your positions stay open
