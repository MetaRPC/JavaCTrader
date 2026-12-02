# Sign-in

Signing in gives you a **grant**. A grant can hold several broker accounts. You then connect one of them.

!!! danger "An open connection costs money until you disconnect it"
    The first hour is the minimum. Ending your program does not stop it. See [Billing and trial](billing.md).

## In the browser

```java
import pro.mrpc.ctrader.*;
import pro.mrpc.ctrader.api.ProviderAccount;
import java.util.List;

CTraderSignIn signIn = account.beginBrowserSignIn();
System.out.println(signIn.authorizeUrl());
List<ProviderAccount> accounts = account.completeBrowserSignIn(signIn);
```

Open `authorizeUrl()` in the browser of the person who owns the account. Never send it to somebody else. `completeBrowserSignIn` waits up to ten minutes for that person, also through short network and service failures. If the time runs out it throws `ApiException` with code `OAUTH_PENDING`, and you may call it again with the same sign-in.

## With Spotware tokens

```java
account.authenticateWithTokens(accessToken);
```

!!! warning "A refresh token is used up"
    `authenticateWithTokens(accessToken, refreshToken)` hands both tokens over. The service exchanges them at once and keeps the new ones. Your copies stop working. Keep the grant id and use `connect(accountId, grantId)` the next time.

## Choose an account

```java
for (ProviderAccount a : account.getAccounts()) {
    System.out.println(a.getAccountId() + " " + a.getAccountNumber() + " " + a.getName() + " " + a.getCurrency() + (a.getLive() ? " LIVE" : " demo"));
}
account.connect(chosenAccountId);
```

Show the list and let the user choose. The list can be empty.

## Keep the connection

- `account.getGrantId()` is the grant. Store it and use `account.connect(accountId, grantId)` on the next run. No new sign-in is needed.
- `account.getId()` is the newest connection. Give a GUID to the constructor to use the same connection on every run. Without one, every `connect` makes a new one. A trial ignores your GUID. After a disconnect the same GUID can be used for another account: streams and operations of the first account then end with `CONNECTION_CHANGED`, and the symbol list is read again.
- `account.getConnectionIds()` lists every connection that is still open. Connecting again does not close the earlier one.
- `account.connectByToken()` checks the connection with that id and opens no new one.

Treat the grant, the connection id and the API key as secrets.

**Hidden:** `toString()` (so every logger that prints text), Jackson and Gson show no key, no sign-in and no full connection id for the account, service, sugar, stream, sign-in object and errors.

**Not hidden**, so keep them out of logs:

- the generated messages (`AuthenticationRequest` holds the password or tokens, `AuthenticationReply` the grant, `ConnectionData` the connection id): `toString()` and every dump tool show all of it, and the language gives us no way to change that
- exceptions you serialise with Java: `getConnectionId()` travels along
- Gson on an exception fails on Java 17 and newer, with or without this SDK; print the exception instead
- `FINE` logging of `io.grpc`, and the JDK option `jdk.httpclient.HttpClient.log`: both print request headers
