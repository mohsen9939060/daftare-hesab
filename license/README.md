# license/

This folder is reserved for YOUR license code. Nothing here is used by the app yet (stage 11).

IMPORTANT - this repository is PUBLIC:
- Never commit private keys, HMAC secrets, `.pem`, `.key` or `.jks` files. `.gitignore` blocks common names, but check `git status` before every push.
- The seller-side key generator must stay on your own computer, outside the repository.

Status: the supplied `license_core` package is Python-only (Windows/Linux) and cannot run on Android.
Decision (user): RSA signature scheme like the "Parvaz" project as the base; subscription via Bazaar/Myket to be researched in stage 11.
See docs/PROJECT_STATE.md, section 7.
