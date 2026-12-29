package id.nggr.gratisin

internal object Config {
    /** Web app URL of relay/Code.gs, ending in /exec. Leave empty to run without the relay. */
    const val RELAY = "https://script.google.com/macros/s/AKfycbxLU98NWU4VsQWFW3Di7vgr7cMvfoRMBVyRvR6HaHWKoggsFEH1d_vVWe6Skm8ayOnMRA/exec"
    const val REPO = "https://github.com/enggarhakim/gratisin"
    private const val DATA = "https://raw.githubusercontent.com/enggarhakim/gratisin/data"
    /** Offers gathered by .github/workflows/data.yml. */
    const val FEED = "$DATA/feed.json"
    const val RELEASE = "https://api.github.com/repos/enggarhakim/gratisin/releases/latest"
    /** The same release, written by .github/workflows/data.yml. GitHub's API refuses busy shared addresses, this file does not. */
    const val UPDATE = "$DATA/update.json"
    const val MAIL = "enggar.hakim@gmail.com"
}
