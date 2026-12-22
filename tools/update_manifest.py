#!/usr/bin/env python3
"""Write meetube.json, the manifest the in-app updater reads (Settings -> About -> Check for updates).

Format (SharedModules appupdatechecker2, UpdateManifest): a "package" object with the download
links, one list per ABI ("downloadUrlList_<Build.SUPPORTED_ABIS[0]>") plus "downloadUrlList" for any
other ABI, each with the size of its file in bytes ("downloadSize_<abi>", "downloadSize" - the update
screen shows it before anything is downloaded), and one object per version name with its
versionCode and changelog lines ("changelog", "changelog_<language>"). The app offers the highest
versionCode and shows the changelog of every listed version newer than the installed one. Every
top-level key but "package" is read as a version, so new fields must go inside "package".

The changelog lines are the bold lead of each bullet of CHANGELOG.md, from the newest few versions,
in every language the app ships (issue #324). A CHANGELOG.<language>.md (CHANGELOG.es.md) gives a
language its own lines; the others get CHANGELOG.md through Google Translate, and a language the
translator fails falls back to English in the app. Usage (release.yml runs it on the built APKs):

    tools/update_manifest.py --tag v1.10.3 --dist dist --out dist/meetube.json
"""
import argparse
import json
import pathlib
import re
import sys
import urllib.parse
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
REPO = "shihabx01/tubeprime"
# x86_64 and anything else get the universal APK (arm64-v8a + armeabi-v7a), the README's "not sure"
# file: x86_64 devices run it through ARM translation.
ABIS = ["arm64-v8a", "armeabi-v7a", "x86"]
SKIP_SECTIONS = re.compile(r"still limited|behind the scenes|todav[ií]a limitad|sigue limitad|entre bastidores",
                           re.IGNORECASE)
MAX_LINES_PER_VERSION = 8
BRAND = re.compile(r"\b(?:TubePrime|PrimeFlow|Mee(?:Tune|Tube)\w*)\b")
# The last line of the newest version's notes in the update sheet and "What's new".
SUPPORT_LINES = {
    "en": "Enjoying TubePrime? Support via Binance Pay (You → Support TubePrime) or drop a ⭐ on GitHub ❤️",
}


def app_languages():
    """{manifest key: Google Translate code} for each values-<language> folder of the app. The key is
    what the updater looks up (Locale.getLanguage(), and "zh-TW" for Traditional Chinese)."""
    languages = {}
    for folder in (ROOT / "mobile" / "src" / "stmobile" / "res").glob("values-*"):
        m = re.fullmatch(r"values-([a-z]{2})(?:-r([A-Z]{2}))?", folder.name)
        if not m:
            continue  # values-night, values-sw600dp, values-v27
        language, region = m.groups()
        if language == "zh":
            key = "zh-TW" if region in ("TW", "HK") else "zh"
            languages[key] = "zh-TW" if key == "zh-TW" else "zh-CN"
        else:
            languages[language] = language
    return languages


def translate(lines, target):
    """lines in target, one for one, or None when Google Translate fails or merges lines."""
    names = []

    def hide(match):
        names.append(match.group(0))
        return f"__{len(names) - 1}__"

    text = "\n".join(BRAND.sub(hide, line) for line in lines)
    request = urllib.request.Request(
        "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&dt=t&tl=" + target,
        data=urllib.parse.urlencode({"q": text}).encode(),
        headers={"Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
                 "User-Agent": "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) "
                               "Chrome/130.0 Safari/537.36"})
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            reply = json.load(response)
        out = "".join(part[0] for part in reply[0] if part[0]).split("\n")
    except Exception as e:  # the release must not fail on a translation
        print(f"warning: no {target} changelog: {e!r}", file=sys.stderr)
        return None
    out = [line.strip() for line in out]
    if len(out) != len(lines) or not all(out):
        print(f"warning: no {target} changelog: {len(out)} lines for {len(lines)}", file=sys.stderr)
        return None
    joined = "\n".join(out)
    if any(f"__{i}__" not in joined for i in range(len(names))):
        print(f"warning: no {target} changelog: a name was lost", file=sys.stderr)
        return None
    return re.sub(r"__(\d+)__", lambda m: names[int(m.group(1))], joined).split("\n")


def version_code(name):
    major, minor, patch = (int(p) for p in name.split("."))
    return major * 10000 + minor * 100 + patch


def plain(text):
    text = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", text)  # links -> their text
    return re.sub(r"\s+", " ", text.replace("`", "")).strip()


def lead(bullet):
    """The bullet's bold lead, else its first sentence."""
    m = re.match(r"\*\*(.+?)\*\*", bullet)
    if m:
        return plain(m.group(1)).rstrip(":")
    text = plain(bullet.replace("**", ""))
    m = re.match(r"(.+?[.!?])(\s|$)", text)
    return m.group(1) if m else text


def parse_changelog(path):
    """{version name: [lines]} in file order (newest first)."""
    versions, current, section, bullet = {}, None, "", None

    def flush():
        if bullet is not None and current is not None and not SKIP_SECTIONS.search(section):
            versions[current].append(lead(bullet))

    for raw in path.read_text(encoding="utf-8").splitlines():
        if raw.startswith("## "):
            flush()
            heading = re.match(r"## (\d+\.\d+\.\d+)\b", raw)
            bullet, section = None, ""
            current = heading.group(1) if heading else None  # "## Unreleased" belongs to no version
            if current:
                versions[current] = []
        elif raw.startswith("### "):
            flush()
            bullet, section = None, raw[4:]
        elif raw.startswith("- "):
            flush()
            bullet = raw[2:]
        elif bullet is not None and raw.startswith("  "):
            bullet += " " + raw.strip()
        else:
            flush()
            bullet = None
    flush()
    return versions


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", required=True, help="release tag, e.g. v1.0.8")
    ap.add_argument("--dist", required=True, help="folder with the release APKs")
    ap.add_argument("--out", required=True)
    ap.add_argument("--version-code", type=int, default=None, help="explicit Android versionCode")
    ap.add_argument("--notes-file", default=None, help="optional newline-separated changelog notes")
    ap.add_argument("--no-translate", action="store_true", help="skip Google Translate network calls")
    ap.add_argument("--versions", type=int, default=4, help="how many versions' changelogs to list")
    args = ap.parse_args()

    name = args.tag[1:] if args.tag.startswith("v") else args.tag
    code = args.version_code if args.version_code is not None else version_code(name)

    dist = pathlib.Path(args.dist)
    base = f"https://github.com/{REPO}/releases/download/{args.tag}"
    package = {}
    for abi in ABIS:
        apk = f"TubePrime_{name}_{abi}.apk"
        if (dist / apk).is_file():
            package[f"downloadUrlList_{abi}"] = [f"{base}/{apk}"]
            package[f"downloadSize_{abi}"] = (dist / apk).stat().st_size
    universal = f"TubePrime_{name}_universal.apk"
    if not (dist / universal).is_file():
        sys.exit(f"{universal} is missing from {dist}")
    package["downloadUrlList"] = [f"{base}/{universal}"]
    package["downloadSize"] = (dist / universal).stat().st_size

    manifest = {"package": package}
    if args.notes_file:
        raw_lines = [plain(line.lstrip("-•* ").strip())
                     for line in pathlib.Path(args.notes_file).read_text(encoding="utf-8").splitlines()
                     if line.strip()]
        notes = [line for line in raw_lines if line][:MAX_LINES_PER_VERSION]
        if not notes:
            notes = [f"TubePrime {name} update with improvements and fixes."]
        manifest[name] = {"versionCode": code, "changelog": notes}
    else:
        english = parse_changelog(ROOT / "CHANGELOG.md")
        written = {key: parse_changelog(ROOT / f"CHANGELOG.{key}.md") for key in app_languages()
                   if (ROOT / f"CHANGELOG.{key}.md").is_file()}
        newest = next(iter(english), None)
        if newest != name:
            sys.exit(f"CHANGELOG.md starts at {newest}, not {name}")
        for version in list(english)[:args.versions]:
            entry = {"versionCode": version_code(version),
                     "changelog": english[version][:MAX_LINES_PER_VERSION]}
            if not args.no_translate:
                for key, target in app_languages().items():
                    lines = (written.get(key) or {}).get(version) or translate(entry["changelog"], target)
                    if lines:
                        entry["changelog_" + key] = lines[:MAX_LINES_PER_VERSION]
            manifest[version] = entry

    newest_entry = manifest[name]
    newest_entry["changelog"].append(SUPPORT_LINES["en"])
    if not args.no_translate:
        for field in [f for f in newest_entry if f.startswith("changelog_")]:
            key = field[len("changelog_"):]
            line = SUPPORT_LINES.get(key) or (translate([SUPPORT_LINES["en"]], app_languages()[key]) or [None])[0]
            if line:
                newest_entry[field].append(line)

    pathlib.Path(args.out).write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
