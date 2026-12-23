package com.glasmio.music.update

/** Single source of truth for every GitHub URL used by the app. */
object GitHubSource {
    const val OWNER = "mhamad-code"
    const val REPO = "Glasmio-Music"
    const val BRANCH = "main"
    const val REPO_URL = "https://github.com/$OWNER/$REPO"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val PAGES_URL = "https://$OWNER.github.io/$REPO/"
    const val RELEASES_API = "https://api.github.com/repos/$OWNER/$REPO/releases"
    const val RAW_CONFIG_URL =
        "https://raw.githubusercontent.com/$OWNER/$REPO/$BRANCH/config/remote-config.json"
}
