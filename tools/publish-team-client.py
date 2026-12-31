"""Publish the team's first-party client build and pin the exact bytes for pull-time installs."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import urllib.error
import urllib.request
import zipfile


ROOT = Path(__file__).resolve().parents[1]
REPO = "Cockr00Ach/TN-C_MC-magic-s-world"
API = f"https://api.github.com/repos/{REPO}"
INPUTS = ("src/main", "build.gradle", "gradle.properties", "settings.gradle", "gradle/wrapper", "wildwonders", "animalclient", "lensflower/src/main")
FILENAME = "tnc-1.0.0.jar"


def git(*args):
    return subprocess.check_output(["git", "-C", str(ROOT), *args], text=True).strip()


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def credential():
    if token := os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN"):
        return token
    query = f"protocol=https\nhost=github.com\npath={REPO}.git\n\n"
    result = subprocess.run(["git", "-C", str(ROOT), "-c", "credential.interactive=false",
                             "credential", "fill"], input=query, text=True, capture_output=True,
                            env={**os.environ, "GIT_TERMINAL_PROMPT": "0", "GCM_INTERACTIVE": "never"})
    fields = dict(row.split("=", 1) for row in result.stdout.splitlines() if "=" in row)
    if result.returncode or not fields.get("password"):
        raise SystemExit("No GitHub release credential in GH_TOKEN or the Git credential manager.")
    return fields["password"]


def github(token, endpoint, method="GET", payload=None, length=None):
    headers = {"User-Agent": "TNC-team-release", "Accept": "application/vnd.github+json",
               "Authorization": f"Bearer {token}", "X-GitHub-Api-Version": "2022-11-28"}
    if isinstance(payload, dict):
        headers["Content-Type"] = "application/json"
        payload = json.dumps(payload).encode()
    elif length is not None:
        headers.update({"Content-Type": "application/java-archive", "Content-Length": str(length)})
    req = urllib.request.Request(endpoint, data=payload, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=300) as response:
        return None if response.status == 204 else json.load(response)


ADDONS = {"tnc-wild-wonders-1.0.0.jar": "tncwonders", "tncanimals-1.0.0.jar": "tncanimals"}


def upload(token, release, path):
    name = path.name
    sha = digest(path)
    asset = next((a for a in release["assets"] if a["name"] == name), None)
    if asset and release["draft"] and asset["state"] == "starter" and not asset["size"]:
        github(token, f"{API}/releases/assets/{asset['id']}", "DELETE")
        asset = None
    if asset is None:
        url = f"https://uploads.github.com/repos/{REPO}/releases/{release['id']}/assets?name={name}"
        print(f"Uploading {path.stat().st_size:,} bytes to {release['tag_name']}: {name}", flush=True)
        with path.open("rb") as stream:
            asset = github(token, url, "POST", stream, path.stat().st_size)
    if asset.get("digest") != f"sha256:{sha}" or asset["size"] != path.stat().st_size:
        raise SystemExit(f"Published asset differs from the local build: {name}")
    return asset["id"], sha


def check_item_assets(archive):
    """Compare the actual public artifact to source before uploading anything."""
    base = ROOT / "src/main/resources"
    for path in (base / "assets/tnc/textures/item").rglob("*.png"):
        key = path.relative_to(base).as_posix()
        if key not in archive.NameToInfo or archive.read(key) != path.read_bytes():
            raise SystemExit(f"Missing or stale TN-C item texture: {key}")
    profile = json.loads((ROOT / "tools/tnc-origin-profile.json").read_text(encoding="utf-8-sig"))
    pack = ROOT / "modpack" / profile["instance"]
    entries = set(profile["files"])
    for pattern in ("kubejs/*_scripts/warrior*.js", "kubejs/assets/kubejs/textures/item/war_*.png"):
        for path in pack.glob(pattern):
            if path.relative_to(pack).as_posix() not in entries:
                raise SystemExit(f"Warrior file missing from pull profile: {path}")
    for name in entries:
        if not (pack / name).is_file():
            raise SystemExit(f"Profile source missing: {name}")


def publish(jar, addons):
    if jar.name != FILENAME or {path.name for path in addons} != set(ADDONS) or len(addons) != len(ADDONS):
        raise SystemExit("Provide the TN-C JAR, wild wonders JAR and animated animals JAR.")
    for path in addons:
        with zipfile.ZipFile(path) as archive:
            if f'modId="{ADDONS[path.name]}"'.encode() not in archive.read("META-INF/mods.toml") or archive.testzip():
                raise SystemExit(f"Invalid add-on archive: {path}")
    sha = digest(jar)
    if git("status", "--porcelain", "--untracked-files=normal", "--", *INPUTS):
        raise SystemExit("Commit all build inputs before publishing.")
    # Reject local-only profile inputs even when .gitignore masks the file.
    profile = json.loads((ROOT / "tools/tnc-origin-profile.json").read_text(encoding="utf-8-sig"))
    pack = Path("modpack") / profile["instance"]
    required = {(pack / name).as_posix() for name in profile["files"]}
    required.update(("tools/tnc-origin-profile.json", "tools/legacy-arsenal-icons.json", "tools/sync-team-client.ps1"))
    required.update(p.relative_to(ROOT).as_posix() for p in
                    (ROOT / "src/main/resources/assets/tnc/textures/item").rglob("*.png"))
    tracked = set(subprocess.check_output(["git", "-C", str(ROOT), "ls-tree", "-rz", "--name-only", "HEAD"]).decode("utf-8").split("\0"))
    if required - tracked:
        raise SystemExit(f"Uncommitted team inputs: {sorted(required - tracked)[:10]}")
    if git("status", "--porcelain", "--", pack.as_posix() + "/kubejs", "tools/tnc-origin-profile.json",
           "tools/legacy-arsenal-icons.json", "tools/sync-team-client.ps1"):
        raise SystemExit("Commit the client profile and KubeJS changes before publishing.")
    commit = git("rev-parse", "HEAD")
    trees = {part: git("rev-parse", f"{commit}:{part}") for part in INPUTS}
    local_only = json.loads((ROOT / "tools/skyhaven-local-assets.json").read_text(encoding="utf-8-sig"))
    with zipfile.ZipFile(jar) as archive:
        check_item_assets(archive)
        names = set(archive.namelist())
        if ("data/tnc/skyhaven/starter.zip" not in names or "META-INF/mods.toml" not in names or
                names.intersection(local_only) or
                any(n.startswith(("data/tnc/dungeon_gate_assets/", "data/tnc/structures/dungeon_gates/"))
                    and not n.endswith("/") for n in names)):
            raise SystemExit("Expected a public TN-C build without local-only music or gates.")
        marker = "META-INF/tnc-team-build.json"
        if marker not in names or json.loads(archive.read(marker))["sourceTrees"] != trees:
            raise SystemExit("Build provenance does not match the current committed inputs. Rebuild with -PteamPublicRelease.")
        for binary in ("tnc/lens/Lens.class", "com/tnc/tnc/magic/Chronicle.class", "com/tnc/tnc/magic/StoneRites.class",
                       "com/tnc/tnc/client/MagicStoneScreen.class", "com/tnc/tnc/magic/free/client/FreeMagicClient.class"):
            if binary not in names:
                raise SystemExit(f"Missing spell implementation: {binary}")
        for resource in (
            "assets/tnc/models/item/sky_halberd.json",
            "assets/tnc/models/item/arsenal_icons/ashwood_jian.json",
            "assets/tnc/models/item/weapon_surfaces/ashwood_jian.obj",
            "data/tnc/spells/chronicle.json",
            "data/tnc/spells/earth_shot.json",
            "data/tnc/spells/mountain_crown.json",
            "assets/tnc/models/leviathan17.bin",
            "assets/tnc/models/cathedral5.bin",
            "assets/tnc/textures/gui/stone_spells/earth_rift.png",
        ):
            source = ROOT / "src/main/resources" / resource
            if not source.is_file() or resource not in names or archive.read(resource) != source.read_bytes():
                raise SystemExit(f"Packaged asset differs from the repository: {resource}")
        resources = ROOT / "src/main/resources"
        # Reject a split-brain release with two providers (or none) for an earth spell.
        for group, ids in {
            "earth_shot": "earth_shot earth_ball rock_cannon ten_thousand_rocks earth_god_spear",
            "earth_move": "earth_stir earth_spike rock_burst earth_rift star_quake",
            "earth_mud": "mud pit mire earth_flow earth_core_burst",
            "earth_ring": "earth_ring earth_prison rock_kingdom all_things_grow earth_god_blessing",
            "earth_soul": "mountain_root mountain_bone mountain_pulse mountain_heart mountain_crown",
            "dark_summon": "summon_dark summon_elite summon_lord dark_king evil_god",
        }.items():
            for tier, spell in enumerate(ids.split(), 1):
                member = f"data/tnc/spells/{spell}.json"
                files = list((ROOT / "modpack").glob(f"*/kubejs/{member}"))
                in_jar = group in {"earth_shot", "earth_soul"}
                if (member in names) != in_jar or len(files) != int(not in_jar):
                    raise SystemExit(f"Missing or duplicate spell definition: {member}")
                definition = json.loads(archive.read(member) if in_jar else files[0].read_bytes())
                if definition["learn"]["tier"] != tier or definition["group"] != group:
                    raise SystemExit(f"Unexpected group or tier: {member}")
        spell_folders = (
            "data/tnc/spells",
            "assets/tnc/textures/gui/stone_spells",
            "assets/tnc/textures/spell",
        )
        for folder in spell_folders:
            for source in (resources / folder).rglob("*"):
                if not source.is_file() or source.suffix not in {".json", ".png"}:
                    continue
                member = source.relative_to(resources).as_posix()
                if member not in names or archive.read(member) != source.read_bytes():
                    raise SystemExit(f"Spell release asset missing or outdated: {member}")
    tag = f"team-client-{commit[:12]}"
    # Publish the source snapshot without making an incomplete runtime lock visible on main.
    git("push", "origin", f"{commit}:refs/tags/{tag}")
    token = credential()
    try:
        release = github(token, f"{API}/releases/tags/{tag}")
    except urllib.error.HTTPError as exc:
        if exc.code != 404:
            raise
        # GitHub may list a previous draft only in the authenticated release list.
        release = next((r for r in github(token, f"{API}/releases?per_page=100") if r["tag_name"] == tag), None)
        if release is None:
            release = github(token, f"{API}/releases", "POST", {
                "tag_name": tag, "target_commitish": commit, "draft": True,
                "name": f"TN-C team client · {commit[:12]}",
                "body": f"TN-C 客户端构建。源码 {commit}。SHA-256 \x60{sha}\x60。队友拉取后由 tools/sync-team-client.ps1 安装。",
            })
    uploaded = {path.name: upload(token, release, path) for path in [jar, *addons]}
    if release["draft"]:
        github(token, f"{API}/releases/{release['id']}", "PATCH", {"draft": False, "make_latest": "false"})
    published = github(token, f"{API}/releases/tags/{tag}")
    if published["draft"]:
        raise SystemExit("Wait until GitHub makes the tagged release downloadable.")
    entries = {}
    for name, (asset_id, asset_sha) in uploaded.items():
        asset = next(a for a in published["assets"] if a["id"] == asset_id)
        url = f"https://github.com/{REPO}/releases/download/{tag}/{name}"
        if asset["browser_download_url"] != url or asset.get("digest") != f"sha256:{asset_sha}":
            raise SystemExit(f"Release asset is not ready: {name}")
        entries[name] = {"id": ADDONS.get(name, "tnc"), "folder": "mods", "name": name,
                         "url": url, "size": asset["size"], "sha256": asset_sha}
    lock = {"sourceCommit": commit, "sourceTrees": trees, "entry": entries[FILENAME],
            "addons": [entries[name] for name in ADDONS]}
    output = ROOT / "tools/tnc-client-release.lock.json"
    temp = output.with_suffix(".tmp")
    temp.write_text(json.dumps(lock, indent=2) + "\n", encoding="utf-8", newline="\n")
    temp.replace(output)
    print(f"Updated {output} with {len(entries)} verified assets")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, required=True, help="Verified public first-party JAR from this source revision")
    parser.add_argument("--addon", action="append", type=Path, required=True)
    args = parser.parse_args()
    publish(args.jar, args.addon)
