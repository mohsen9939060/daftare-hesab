#!/usr/bin/env python3
"""Seller-side license tool for Daftar-e Hesab. Runs on YOUR computer, never inside the app or the repository.

  python dh_license.py genkey                      # once: makes the key pair, prints the PUBLIC key for the build
  python dh_license.py issue --device K3F9X-72QMA --id order-1042 [--days 365] [--tier PRO]
  python dh_license.py issue --any-device --id gift-1            # a key that works on every phone (use sparingly)

Needs:  pip install cryptography
The private key is stored in ~/.daftare-license/private.pem (chmod 600). NEVER copy it into the repository,
a ZIP, a chat or a GitHub secret. Back it up somewhere offline: if it is lost, no new key can ever be issued
for the apps that already carry its public key.
"""
import argparse
import base64
import datetime
import os
import re
import sys

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding, rsa

PRODUCT = "DH1"
KEY_DIR = os.environ.get("DAFTAR_LICENSE_DIR", os.path.join(os.path.expanduser("~"), ".daftare-license"))
PRIVATE = os.path.join(KEY_DIR, "private.pem")
EPOCH = datetime.date(1970, 1, 1)


def b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).decode().rstrip("=")


def public_key_text(private_key) -> str:
    der = private_key.public_key().public_bytes(
        serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
    return base64.b64encode(der).decode()


def load_private():
    if not os.path.exists(PRIVATE):
        sys.exit("No private key yet. Run:  python dh_license.py genkey")
    with open(PRIVATE, "rb") as f:
        return serialization.load_pem_private_key(f.read(), password=None)


def normalize_device(code: str) -> str:
    return re.sub(r"[^A-Z0-9]", "", code.upper())


def make_key(private_key, license_id: str, tier: str, device: str, issued: int, expiry: int) -> str:
    if not re.fullmatch(r"[A-Za-z0-9._ -]{1,40}", license_id):
        raise ValueError("--id may only contain letters, digits, space . _ - (max 40)")
    if tier not in ("PRO", "FREE"):
        raise ValueError("--tier must be PRO or FREE")
    payload = "|".join([PRODUCT, license_id, tier, device, str(issued), str(expiry)]).encode()
    signature = private_key.sign(payload, padding.PKCS1v15(), hashes.SHA256())
    return b64url(payload) + "." + b64url(signature)


def cmd_genkey(args):
    os.makedirs(KEY_DIR, exist_ok=True)
    if os.path.exists(PRIVATE) and not args.force:
        sys.exit(f"{PRIVATE} already exists. Use --force ONLY if you really want a new pair "
                 "(all keys issued so far stop working in new builds).")
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    with open(PRIVATE, "wb") as f:
        f.write(key.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8,
                                  serialization.NoEncryption()))
    os.chmod(PRIVATE, 0o600)
    print("Private key written to:", PRIVATE, "(keep it secret, back it up offline)")
    print("\nPUBLIC key (put this in the GitHub variable DAFTAR_LICENSE_PUBLIC_KEY):\n")
    print(public_key_text(key))


def cmd_pubkey(args):
    print(public_key_text(load_private()))


def cmd_issue(args):
    key = load_private()
    if args.any_device:
        device = "*"
    elif args.device:
        device = normalize_device(args.device)
        if len(device) != 10:
            sys.exit("The device code must have 10 letters/digits, like K3F9X-72QMA")
    else:
        sys.exit("Give --device CODE (from the customer's phone) or --any-device")
    today = (datetime.date.today() - EPOCH).days
    expiry = today + args.days if args.days else 0
    print(make_key(key, args.id, args.tier, device, today, expiry))
    if args.days:
        print("\nValid until:", EPOCH + datetime.timedelta(days=expiry), file=sys.stderr)
    else:
        print("\nLifetime license.", file=sys.stderr)


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)
    g = sub.add_parser("genkey", help="create the RSA key pair (once)")
    g.add_argument("--force", action="store_true")
    g.set_defaults(fn=cmd_genkey)
    sub.add_parser("pubkey", help="print the public key again").set_defaults(fn=cmd_pubkey)
    i = sub.add_parser("issue", help="make a license key")
    i.add_argument("--device", help="the code shown in the app, e.g. K3F9X-72QMA")
    i.add_argument("--any-device", action="store_true")
    i.add_argument("--id", required=True, help="label, e.g. an order number")
    i.add_argument("--tier", default="PRO")
    i.add_argument("--days", type=int, default=0, help="subscription length in days; omit for lifetime")
    i.set_defaults(fn=cmd_issue)
    args = p.parse_args()
    args.fn(args)


if __name__ == "__main__":
    main()
