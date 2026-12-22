# license/

Seller-side tool for the app's offline license keys. **Nothing in this folder is used by the app itself**:
the app only contains the *public* key (injected at build time) and checks keys on the phone.

IMPORTANT - this repository is PUBLIC:
- Never commit the private key (`private.pem`), `.key`, `.jks` or anything secret. `.gitignore` blocks common names; check `git status` before every push.
- `dh_license.py` stores the private key in `~/.daftare-license/` (outside the repository) with mode 600. Back it up offline.
  If it is lost no new key can ever be issued for apps that carry its public key.

## One-time setup (on your own computer)
```
pip install cryptography
python license/tools/dh_license.py genkey
```
It prints the PUBLIC key (one long Base64 line). In GitHub: Settings > Secrets and variables > Actions > **Variables** >
New repository variable `DAFTAR_LICENSE_PUBLIC_KEY` = that line. (It is public, a variable is correct; do not use a secret.)
Optionally set a second variable `DAFTAR_REQUIRE_LICENSE_KEY` = `true` so a build without the key FAILS instead of warning.
Push (or run the workflow again): the new APK can now accept keys.

## Selling a key
1. The customer opens the app > Settings > Pro version, and sends you the **device code** (like `F5VVR-A6Y7N`).
2. You run:
```
python license/tools/dh_license.py issue --device F5VVR-A6Y7N --id order-1042            # lifetime
python license/tools/dh_license.py issue --device F5VVR-A6Y7N --id order-1043 --days 365  # one-year subscription
```
3. Send the printed text (one long line) to the customer. They paste it in the same screen and tap Activate.

`--any-device` makes a key that works on every phone (it can be shared freely, so use it only for gifts/tests).
A new phone (or a factory reset) has a new device code and needs a new key.

## How it works
Key = `PAYLOAD.SIGNATURE` (Base64url). PAYLOAD = `DH1|id|tier|device|issuedDay|expiryDay`; SIGNATURE = RSA-2048/SHA-256
(PKCS#1 v1.5). The app verifies with the public key, then checks the device code and the expiry day.
The Kotlin verifier and this Python tool are tested against each other (see `LicenseVerifierTest`).

## Known limits (honest)
- Offline keys cannot be revoked; an expired subscription simply stops working on its end date.
- A patched APK can skip the check; this stops casual sharing, not a determined cracker.
- A subscription clock is the phone's clock; the app never accepts a date earlier than the latest it has seen.
- Store billing (Bazaar/Myket) is NOT connected. See docs/PROJECT_STATE.md, section 7.
