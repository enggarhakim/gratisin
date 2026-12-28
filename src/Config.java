package id.nggr.gratisin;

final class Config {
    /** Web app URL of relay/Code.gs, ending in /exec. Leave empty to run without the relay. */
    static final String RELAY = "https://script.google.com/macros/s/AKfycbxLU98NWU4VsQWFW3Di7vgr7cMvfoRMBVyRvR6HaHWKoggsFEH1d_vVWe6Skm8ayOnMRA/exec";
    /** Offers gathered by .github/workflows/data.yml. */
    static final String FEED = "https://raw.githubusercontent.com/enggarhakim/%s/data/feed.json";
    static final String RELEASE = "https://api.github.com/repos/enggarhakim/%s/releases/latest";
    /** The same release, written by .github/workflows/data.yml. GitHub's API refuses busy shared addresses, this file does not. */
    static final String UPDATE = "https://raw.githubusercontent.com/enggarhakim/%s/data/update.json";
    static final String REPO = "https://github.com/enggarhakim/%s";
    static final String[] NAMES = {"gratisin"};
    private Config() {}
}
