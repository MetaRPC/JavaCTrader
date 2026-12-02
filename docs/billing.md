# Billing and trial

!!! danger "An open connection costs money until you disconnect it"
    - The first hour is the minimum.
    - Ending your program, or `account.close()`, does **not** stop it.
    - Call `disconnectAll()` in a `finally` block and in a shutdown hook.

```java
try (CTraderAccount account = new CTraderAccount("your_mrpc_api_key")) {
    Runtime.getRuntime().addShutdownHook(new Thread(account::disconnectAll));
    try {
        // sign in, connect, work
    } finally {
        List<String> open = account.disconnectAll();
        if (!open.isEmpty()) {
            System.out.println("WARNING: still open and costing money: " + open);
        }
    }
}
```

`disconnectAll()` closes every connection at the same time and returns the ids that may still be open. It works within about ten seconds (twenty when a `connect` is under way), also when the thread is interrupted. It includes a connection that an earlier run opened, once you used it under the GUID you gave to the constructor. So do not call it in a program that only watches the connection of another program.

## Ctrl+C, SIGTERM and kill

- **Ctrl+C, SIGTERM, `docker stop`:** Java does not run `finally` blocks. Only a shutdown hook runs. That is why the code above has both.
- **`kill -9`, Task Manager, power loss:** nothing runs. The connection stays open and costs money until you disconnect it by its id, so store `getId()` if you run unattended.

## Several connections

Connecting again does not close the earlier connection. `getConnectionIds()` lists every connection this object opened and did not disconnect. Close one with `disconnect(connectionId)`.

A `connect` whose answer was lost may have opened a connection. Its id is in the list too, and in the exception (`getConnectionId()`). It stays there when a second try is refused, because the refusal says nothing about the first one. Call `connect` again with the same account and grant: the SDK asks for the same connection and opens no second one.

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
