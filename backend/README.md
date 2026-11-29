# HomeSphere secure AI provider pairing

The TV talks to this Spring Boot backend. The Anthropic key is entered only on the phone, sent directly to this backend over HTTPS, validated with Claude, encrypted at rest with AES-256-GCM, and never returned by an API. The TV must explicitly approve every new or replacement key. The TV stores only the backend address and its own encrypted bearer credential.

## Windows LAN development

Requirements: JDK 17 or newer, Windows PowerShell, Android TV and development PC on a trusted private Wi-Fi network. Outbound internet access from the PC is needed for Claude validation and chat.

1. From the repository root, run `powershell -ExecutionPolicy Bypass -File .\backend\setup-dev.ps1 -LanIp 192.168.1.40` (replace this with the PC's current Wi-Fi IPv4 address if it changes). Passing the Wi-Fi IP avoids selecting a WSL/virtual adapter. This creates a local self-signed CA/server certificate, an AES master key, and private local data files under `backend\dev-certs` and `backend\data`; those folders are excluded from Git and ACL-restricted to your Windows account. If you regenerate the certificate for a new IP, reinstall the newly generated `.crt` on the TV and phone.
2. Install `backend\dev-certs\homesphere-local.crt` as a trusted CA certificate on the phone and the Sony TV. On Android devices this is commonly under Security > Encryption & credentials > Install a certificate > CA certificate. Sony menu names vary by Android TV version; transfer the `.crt` with USB or supported file access. The phone browser must trust it too. Do not continue past a browser certificate warning.
3. If Windows Defender Firewall blocks the TV, allow inbound TCP 8443 on the **Private** network profile only. Do not configure router port forwarding or expose this port to the internet.
4. Run `powershell -ExecutionPolicy Bypass -File .\backend\run-dev.ps1`. Keep its console open. It prints a one-time eight-digit enrollment code (15 minutes). The TV backend URL is `https://<PC-LAN-IP>:8443`.
5. Build and install the debug APK. Open AI Assistant > AI provider settings, enter that HTTPS URL and the one-time code, and select Connect TV. This code enrolls that TV once; it is not the Anthropic key.
6. Select Connect AI Provider, scan the TV QR with the phone, paste the Anthropic key into the HTTPS page, and select Verify key. After validation, approve the pending request on the TV. The same approval is required for Replace API Key.

### If Android reports `CertPathValidatorException`

This usually means Android does not trust the backend certificate. Install the latest `homesphere-local.crt` as a **CA certificate for apps**, not as a Wi-Fi client certificate. Remove an older HomeSphere development CA from the device's user-installed certificates first if its name/fingerprint differs, then restart the TV and reinstall the latest debug APK. This APK's debug network config explicitly trusts Android's user-installed CA store; a release APK does not.

Check the phone browser by opening `https://<PC-LAN-IP>:8443/configure/index.html`. It should show the HomeSphere pairing page without a certificate warning. If the PC's Wi-Fi address changed, rerun `setup-dev.ps1 -LanIp <new-Wi-Fi-IP>`, restart the backend so it loads the regenerated certificate, and install that new `.crt` on both devices. Never solve this by disabling certificate validation or switching the API to HTTP.

Keep the Windows PC awake and on the same trusted network while using the assistant. The phone page and API are served by the backend itself; no third-party scripts are loaded. The QR secret is in the URL fragment, cleared from browser history before use, and redeemed once. Pairings expire after five minutes.

## Security boundaries

Local HTTPS encrypts the phone-to-backend and TV-to-backend traffic. A locally installed development certificate and one-time TV enrollment provide local authorization. A self-signed certificate is for trusted development devices only; it does not establish public identity, so do not install it broadly. The backend binds on all interfaces to support LAN devices, but HTTPS is mandatory and the setup must remain on a private firewall profile.

For deployment, use a publicly trusted HTTPS certificate, a managed secret store or OS-protected master key, authenticated device enrollment, and network controls. Do not expose the configuration API to the public internet without HTTPS and authentication. The current bootstrap code is an initial local enrollment mechanism, not an internet-facing account system. Back up `data\anthropic-provider.enc` together with the correct master key; losing the master key makes the encrypted key unrecoverable. Protect both with Windows account ACLs.

The API key is never placed in the APK, QR payload, URL query/fragment after redemption, Android preferences, TV display, logs, or response payloads. Pairing submissions and stored credentials are encrypted at rest on the backend; the in-progress candidate is held encrypted in memory until TV approval.
