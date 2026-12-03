#!/usr/bin/env python3
"""Find teams for the scoreboard (`teams=` in config.properties) from ESPN's public feeds.

  python3 tools/espn_teams.py --sports                 # the sports ESPN covers
  python3 tools/espn_teams.py --leagues soccer         # a sport's leagues, with the slug to use
  python3 tools/espn_teams.py hockey nhl               # every team in a league, as ready-made entries
  python3 tools/espn_teams.py soccer usa.1 vancouver   # only teams whose name contains "vancouver"

Paste the entries you want into `teams=`, separated by ";" (up to 4). The CFL comes from the league's own feed:
`cfl/93775|BC Lions|BC Lions|BC|#F36F21` (or just `cfl|Toronto Argonauts|Argonauts|TOR|#6F263D`, matched by name).
"""
import json
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor

SITE = "https://site.api.espn.com/apis/site/v2/sports/"
CORE = "https://sports.core.api.espn.com/v2/sports/"


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "FreeMyTV/1.0"})
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.load(r)


def refs(url):
    """All `$ref` links of a paged core list."""
    out, page = [], 1
    while True:
        data = get(f"{url}{'&' if '?' in url else '?'}limit=200&page={page}")
        out += [i["$ref"] for i in data.get("items", [])]
        if page >= data.get("pageCount", 1):
            return out
        page += 1


def resolve(urls, fields):
    def one(u):
        try:
            d = get(u)
            return tuple(d.get(f, "") for f in fields)
        except Exception:
            return None
    with ThreadPoolExecutor(8) as pool:
        return [r for r in pool.map(one, urls) if r]


def main(argv):
    if not argv or argv[0] in ("-h", "--help"):
        print(__doc__)
        return 0
    if argv[0] == "--sports":
        for slug, name in sorted(resolve(refs(CORE.rstrip("/")), ("slug", "name"))):
            print(f"{slug:24} {name}")
        return 0
    if argv[0] == "--leagues":
        if len(argv) < 2:
            print("Usage: --leagues <sport>")
            return 1
        rows = resolve(refs(f"{CORE}{argv[1]}/leagues"), ("slug", "name"))
        for slug, name in sorted(rows):
            print(f"{slug:28} {name}")
        return 0
    if len(argv) < 2:
        print(__doc__)
        return 1
    sport, league = argv[0], argv[1]
    want = " ".join(argv[2:]).lower()
    data = get(f"{SITE}{sport}/{league}/teams?limit=500")
    teams = [t["team"] for s in data.get("sports", []) for lg in s.get("leagues", []) for t in lg.get("teams", [])]
    if not teams:
        print(f"No teams for {sport}/{league}. Check the slug with --leagues {sport}.")
        return 1
    for t in sorted(teams, key=lambda t: t.get("displayName", "")):
        name = t.get("displayName", "")
        if want and want not in name.lower():
            continue
        short = t.get("shortDisplayName") or t.get("name") or name
        abbr = t.get("abbreviation", "")
        color = "#" + (t.get("color") or "7FD6C8").upper()
        print(f"{sport}/{league}/{t['id']}|{name}|{short}|{abbr}|{color}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
