# Ely.by account integration — setup notes

The account manager UI is present, but a real Ely.by OAuth connection is not enabled yet.

Ely.by's official OAuth documentation requires an application registered with Ely.by, a matching redirect URI, and a token exchange using the application's client credentials. The launcher must request `account_info`, `offline_access`, and `minecraft_server_session` scopes. User identity is then retrieved from the account info endpoint.

**Security requirement:** do not put an Ely.by client secret in the public desktop executable or commit it to this repository. A production integration needs a small HTTPS backend to perform the confidential token exchange, or an Ely.by-supported public-client flow. The launcher should store user refresh tokens in the Windows Credential Manager, not in plain settings JSON.

Official documentation:
- https://docs.ely.by/ru/oauth.html
- https://docs.ely.by/ru/minecraft-auth.html

The current "Открыть Ely.by" button only opens the official site. It does not claim to authenticate the user or create a playable Ely.by session.
