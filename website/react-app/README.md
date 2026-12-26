# ZeroPay React companion

Double-click **ZeroPay-Dashboard.html** for the compiled, standalone dashboard. For React development on Windows, double-click START-ZEROPAY.cmd or run `npm.cmd ci` then `npm.cmd run dev` from this folder. Use the local URL Vite prints. Linux/macOS: `npm ci && npm run dev`. To update the standalone file after source edits, run `npm run build` followed by `node scripts/make-standalone.mjs`. Run `npm test` for ledger tests.

Use the app's Expenses → Export dashboard JSON, then click Import activity. All calculations come from that snapshot. The website does not move money, connect to a bank, or store activity on a server. Load demo is optional and clearly labelled. Refresh clears displayed data. Get Started, Profile (local display name), Notifications (snapshot review status), View All, search, filters, import, data clear and chart period buttons have working frontend behavior. Profiles are session-only, not authenticated financial accounts.
