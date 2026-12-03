package io.freemytv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The teams on the scoreboard, from `teams=` in config.properties (Config.TEAMS). Entries are separated by `;`, each
 * one `feed|Full Name|Short|ABBR|#RRGGBB`:
 *   feed = `sport/league/teamId` for ESPN (soccer/usa.1/9727, hockey/nhl/22), or `cfl/squadId` (cfl/93775) or just
 *   `cfl` (matched by name) for the CFL's own feed.
 * `python3 tools/espn_teams.py <sport> <league>` prints ready-made entries for any ESPN league.
 * Empty or unreadable: the four Vancouver/Toronto defaults below.
 */
final class Teams {
    static final int MAX = 4;   // the drawer's scoreboard card fits four rows

    static final class Team {
        final String sport, league, id, name, key, abbr;
        final int color;

        Team(String sport, String league, String id, String name, String key, String abbr, int color) {
            this.sport = sport;
            this.league = league;
            this.id = id;
            this.name = name;
            this.key = key;
            this.abbr = abbr;
            this.color = color;
        }

        boolean cfl() { return sport.equals("cfl"); }

        /** The Odds API sport key for this league, or "" when it isn't covered. */
        String oddsSport() {
            if (cfl()) return "americanfootball_cfl";
            switch (league) {
                case "nba": return "basketball_nba";
                case "wnba": return "basketball_wnba";
                case "mens-college-basketball": return "basketball_ncaab";
                case "nhl": return "icehockey_nhl";
                case "nfl": return "americanfootball_nfl";
                case "college-football": return "americanfootball_ncaaf";
                case "mlb": return "baseball_mlb";
                case "usa.1": return "soccer_usa_mls";
                case "eng.1": return "soccer_epl";
                case "esp.1": return "soccer_spain_la_liga";
                case "ger.1": return "soccer_germany_bundesliga";
                case "ita.1": return "soccer_italy_serie_a";
                case "fra.1": return "soccer_france_ligue_one";
                case "mex.1": return "soccer_mexico_ligamx";
                case "uefa.champions": return "soccer_uefa_champs_league";
                default: return "";
            }
        }
    }

    private static final String DEFAULTS =
            "soccer/usa.1/9727|Vancouver Whitecaps|Whitecaps|VAN|#56B4E9;"
            + "cfl/93775|BC Lions|BC Lions|BC|#F36F21;"
            + "basketball/nba/28|Toronto Raptors|Raptors|TOR|#CE1141;"
            + "hockey/nhl/22|Vancouver Canucks|Canucks|VAN|#00843D";

    private static List<Team> list;

    private Teams() {}

    static synchronized List<Team> list() {
        if (list == null) {
            List<Team> parsed = parse(Config.TEAMS);
            list = Collections.unmodifiableList(parsed.isEmpty() ? parse(DEFAULTS) : parsed);
        }
        return list;
    }

    static Team byKey(String key) {
        for (Team t : list()) if (t.key.equalsIgnoreCase(key)) return t;
        return null;
    }

    private static List<Team> parse(String spec) {
        List<Team> out = new ArrayList<>();
        if (spec == null) return out;
        for (String entry : spec.split(";")) {
            String[] f = entry.trim().split("\\|");
            if (f.length < 3 || out.size() >= MAX) continue;
            String feed = f[0].trim(), name = f[1].trim(), key = f[2].trim();
            String abbr = f.length > 3 && !f[3].trim().isEmpty() ? f[3].trim() : key.toUpperCase(Locale.ROOT);
            int color = 0xFF7FD6C8;
            if (f.length > 4) {
                try { color = 0xFF000000 | Integer.parseInt(f[4].trim().replace("#", ""), 16); } catch (NumberFormatException ignored) {}
            }
            if (name.isEmpty() || key.isEmpty()) continue;
            if (feed.toLowerCase(Locale.ROOT).startsWith("cfl")) {
                String squad = feed.contains("/") ? feed.substring(feed.indexOf('/') + 1).trim() : "";
                out.add(new Team("cfl", "cfl", squad, name, key, abbr, color));
                continue;
            }
            String[] p = feed.split("/");
            if (p.length != 3) continue;
            out.add(new Team(p[0], p[1], p[2], name, key, abbr, color));
        }
        return out;
    }
}
