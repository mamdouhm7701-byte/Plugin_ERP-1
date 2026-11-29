> This custom gateway is a retired prototype. The active Codex connector is the vendor-hosted https://mcp.plugin-soft.com/mcp with plugin:read scope. Use that official endpoint for reports.

# Plugin ERP MCP

The same Streamable HTTP MCP server supports local Codex and a hosted ChatGPT connection. OAuth opens an Arabic connection page with company domain, username and password. Each successful link owns a separate Java/Chrome process. The worker reuses the repository's `ApiLoginSession`, `VueComponentAccess` authentication path and Selenium dependencies.

## Local use

Requirements are Node.js 24+, Java/Javac 21+, Maven, Chrome, and this repository. Run from the repository root in PowerShell.

```powershell
./mcp/Build.ps1
./mcp/Start.ps1
```

In a second terminal, register the server and request both scopes.

```powershell
codex mcp add plugin-erp --url http://127.0.0.1:8787/mcp --oauth-client-registration dcr
codex mcp login plugin-erp --scopes erp:read,erp:write --oauth-client-registration dcr
```

The add command can start an initial read-only login. Complete it or cancel that login and run the second command to request write tools. New Codex sessions load the registered MCP server. Restart the server with `Start.ps1` after a machine restart.

## Hosted ChatGPT use

Deploy this repository and the built worker on a host with Java, Node and Chrome. Build on that host so `mcp/build/classpath.txt` contains its dependency paths. Copy `mcp/.env.example` to `mcp/.env`, set `PUBLIC_URL` to the public HTTPS origin, and set `HOST` to the appropriate private bind address. Keep the Node port private behind a TLS reverse proxy. Forward the original public Host header. The connection form enforces the public Origin on submission.

Add `https://your-public-host/mcp` as the MCP URL in ChatGPT using OAuth and dynamic client registration. The service advertises OAuth and protected-resource discovery endpoints automatically. It accepts ChatGPT HTTPS callback URLs under `/connector/oauth/` and `/connector_platform_oauth_redirect`, plus loopback callbacks for Codex. The connection opens the same three-field form. A public domain and a host remain required for deployment. No public deployment is included in the local setup.

Run one server instance per data directory. `ERP_MCP_DATA_DIR` optionally sets a persistent directory for public OAuth client registrations. Tokens and ERP browser sessions remain in process memory. A restart requires reconnecting accounts. Each link expires after eight hours. Access tokens expire after one hour and refresh tokens rotate. Revocation closes the worker. Use a process manager and reverse-proxy access limits for a hosted service. Up to ten linked/authorizing ERP browser sessions are supported by this initial implementation.

## Tools and behavior

`erp_inspect` reads visible text, controls, tab count and a fresh revision. `erp_navigate` opens an observed ERP hash route. `erp_switch_tab` reads a report tab. With `erp:write`, the server also exposes `erp_click`, `erp_fill`, `erp_select` and `erp_key`. All interactive tools declare write/destructive annotations because the same screen controls can save or delete records. Read-only connections can inspect and navigate. Producing reports with interactive filters requires the interaction scope.

These are general ERP screen tools. Dedicated typed endpoints for every report and accounting operation are not implemented. The assistant reads the screen, chooses the requested customer/item and uses the displayed controls. Only accessible data under the linked ERP account is available. All operations for an account are serialized. Every mutation consumes the last inspection revision. An uncertain write must be inspected before another attempt.

Only HTTPS tenant origins matching `<tenant>.plugin-erp.com` are accepted by the login form. Passwords travel from the form to the worker over its private stdin, then through the existing ERP authentication path. They are not MCP arguments or application logs. Report URLs and their token-bearing query strings are omitted from tool output. Raw worker diagnostics are discarded. Chrome certificate checks use their secure defaults.

## Validation

```powershell
Set-Location mcp
npm run build
npm test
npm audit
```

Automated checks exercise discovery, CSRF rejection, tenant validation, OAuth state, PKCE rejection, authorization-code reuse prevention, MCP tool discovery, token refresh rotation and revocation using an in-memory ERP worker. Java worker compilation verifies integration with the repository dependencies. A real ERP login requires completing the connection form. Local tests do not establish public ChatGPT connectivity or coverage of every ERP business workflow.

The initial implementation was prepared on `TestCodeex` at `20688256bbf40d687caa617e54020da33e13865f`, alongside pre-existing working-tree changes. It adds the `mcp/` component and a focused knowledge entry. It does not advance the repository-wide analyzed baseline.


Latest local validation (2026-11-26): three automated test groups passed, including the real Java worker framing/UTF-8 contract. A live Binfares login returned the authenticated home and visible controls. The complete local Codex OAuth callback and token exchange passed. Public ChatGPT deployment remains pending.
