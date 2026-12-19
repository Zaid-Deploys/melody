#!/usr/bin/env python3
"""Daily Melody/AURA song uploader.

Reads a manifest JSON: a list of tracks, each with
  source_id (stable dedupe key), title, artist, audio_path (local file),
  optional: album, genre, language, release_year, artwork_path, lyrics_path,
            license, source_url
Uploads tracks not already in the ledger to the Melody admin API and
verifies each one returns a playable stream URL.

Env: MELODY_BASE_URL, MELODY_ADMIN_EMAIL, MELODY_ADMIN_PASSWORD
     (on the EC2 host these live in a root-only env file, never in git)
Usage: upload_songs.py manifest.json [--limit 10] [--ledger ledger.json]
"""
import argparse, hashlib, json, mimetypes, os, sys, urllib.request, uuid
from pathlib import Path

BASE = os.environ.get("MELODY_BASE_URL", "http://localhost:4000").rstrip("/")

def req(method, path, token=None, json_body=None, multipart=None):
    url = BASE + path
    headers = {}
    data = None
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if json_body is not None:
        data = json.dumps(json_body).encode()
        headers["Content-Type"] = "application/json"
    elif multipart is not None:
        boundary = "----melody" + uuid.uuid4().hex
        chunks = []
        for name, value in multipart["fields"].items():
            if value is None:
                continue
            chunks.append(f"--{boundary}\r\nContent-Disposition: form-data; "
                          f"name=\"{name}\"\r\n\r\n{value}\r\n".encode())
        for name, filepath in multipart["files"].items():
            if not filepath:
                continue
            p = Path(filepath)
            ctype = mimetypes.guess_type(p.name)[0] or "application/octet-stream"
            chunks.append(f"--{boundary}\r\nContent-Disposition: form-data; "
                          f"name=\"{name}\"; filename=\"{p.name}\"\r\n"
                          f"Content-Type: {ctype}\r\n\r\n".encode())
            chunks.append(p.read_bytes())
            chunks.append(b"\r\n")
        chunks.append(f"--{boundary}--\r\n".encode())
        data = b"".join(chunks)
        headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
    r = urllib.request.Request(url, data=data, headers=headers, method=method)
    with urllib.request.urlopen(r, timeout=300) as resp:
        body = resp.read().decode()
        return json.loads(body) if body else {}

def login():
    email = os.environ["MELODY_ADMIN_EMAIL"]
    password = os.environ["MELODY_ADMIN_PASSWORD"]
    out = req("POST", "/api/v1/auth/login", json_body={"email": email, "password": password})
    data = out.get("data", out)
    token = data.get("accessToken") or data.get("token")
    if not token:
        raise SystemExit(f"login response had no access token: {list(data)}")
    return token

def ensure_artist(token, name, cache):
    if name in cache:
        return cache[name]
    out = req("GET", "/api/v1/artists", token=token)
    data = out.get("data", out)
    artists = data.get("artists", data) if isinstance(data, dict) else data
    for a in artists or []:
        cache[a["name"]] = a["id"]
    if name not in cache:
        out = req("POST", "/api/v1/admin/artists", token=token, json_body={"name": name})
        cache[name] = out.get("data", out)["id"]
    return cache[name]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("manifest")
    ap.add_argument("--limit", type=int, default=10)
    ap.add_argument("--ledger", default=str(Path(__file__).with_name("ledger.json")))
    args = ap.parse_args()

    tracks = json.loads(Path(args.manifest).read_text())
    ledger_path = Path(args.ledger)
    ledger = json.loads(ledger_path.read_text()) if ledger_path.exists() else {}
    token = login()
    artist_cache = {}
    uploaded, skipped, failed = 0, 0, []

    for t in tracks:
        if uploaded >= args.limit:
            break
        key = t.get("source_id") or hashlib.sha256(
            f"{t['artist']}|{t['title']}".lower().encode()).hexdigest()
        if key in ledger:
            skipped += 1
            continue
        try:
            artist_id = ensure_artist(token, t["artist"], artist_cache)
            out = req("POST", "/api/v1/admin/songs", token=token, multipart={
                "fields": {"title": t["title"], "artistId": artist_id,
                           "genre": t.get("genre"), "language": t.get("language"),
                           "releaseYear": t.get("release_year")},
                "files": {"audio": t["audio_path"],
                          "artwork": t.get("artwork_path"),
                          "lyrics": t.get("lyrics_path")},
            })
            song = out.get("data", out)
            stream = req("GET", f"/api/v1/songs/{song['id']}/stream-url", token=token)
            stream_url = stream.get("data", stream).get("streamUrl")
            if not stream_url:
                raise RuntimeError("no streamUrl returned")
            ledger[key] = {"song_id": song["id"], "title": t["title"],
                           "artist": t["artist"], "license": t.get("license"),
                           "source_url": t.get("source_url")}
            ledger_path.write_text(json.dumps(ledger, indent=2))
            uploaded += 1
            print(f"OK {t['artist']} - {t['title']} ({song['id']})")
        except Exception as e:  # keep going; report at end
            failed.append(f"{t.get('artist')} - {t.get('title')}: {e}")
            print(f"FAIL {failed[-1]}", file=sys.stderr)

    print(json.dumps({"uploaded": uploaded, "skipped_duplicates": skipped,
                      "failed": failed}))
    return 0 if uploaded >= min(args.limit, len(tracks)) and not failed else 1

if __name__ == "__main__":
    sys.exit(main())
