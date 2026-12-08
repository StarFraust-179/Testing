package com.example.browser

import com.example.model.BuiltInGameTitle

object WebBrowserCatalog {
    val builtInGames: List<BuiltInGameTitle> = listOf(
        BuiltInGameTitle(
            id = "neon_breaker",
            title = "Neon Brick Breaker",
            genre = "Arcade",
            description = "Bounce the energy ball with your cyan paddle and shatter all 24 bricks.",
            assetUrl = "file:///android_asset/games/neon_breaker.html",
            badgeText = "PADDLE"
        ),
        BuiltInGameTitle(
            id = "grid_2048",
            title = "Cyber Grid 2048",
            genre = "Puzzle",
            description = "Merge matching numbered cyber tiles up to 2048 via swipes or D-pad.",
            assetUrl = "file:///android_asset/games/grid_2048.html",
            badgeText = "STRATEGY"
        ),
        BuiltInGameTitle(
            id = "asteroid_dodge",
            title = "Starfighter Dodge",
            genre = "Action",
            description = "Weave across 3 orbital lanes to dodge meteors and collect golden cores.",
            assetUrl = "file:///android_asset/games/asteroid_dodge.html",
            badgeText = "REFLEX"
        ),
        BuiltInGameTitle(
            id = "rune_match",
            title = "Rune Target Blitz",
            genre = "Reaction",
            description = "Lock onto glowing green energy runes and avoid crimson hazards.",
            assetUrl = "file:///android_asset/games/rune_match.html",
            badgeText = "VISION"
        )
    )

    val quickWebSites: List<Pair<String, String>> = listOf(
        "Play 2048 Web" to "https://play2048.co/",
        "Itch.io HTML5" to "https://itch.io/games/html5",
        "Hextris Web" to "https://hextris.io/"
    )
}

object WebBrowserScripts {
    /**
     * Deep Under-Code & DOM Inspector script injected into any loaded web page.
     * Extracts page metadata, <canvas> bounds, interactive controls with normalized screen coordinates,
     * visible instructions, and script source clues so Ollama Local AI can auto-learn how to play without manual teaching.
     */
    const val UNDER_CODE_SCAN_JS = """
        (function() {
            try {
                const vw = Math.max(window.innerWidth || 1, 1);
                const vh = Math.max(window.innerHeight || 1, 1);
                const canvases = Array.from(document.querySelectorAll('canvas')).map((c, idx) => {
                    const r = c.getBoundingClientRect();
                    return {
                        index: idx,
                        id: c.id || '',
                        left: Number((r.left / vw).toFixed(3)),
                        top: Number((r.top / vh).toFixed(3)),
                        right: Number((r.right / vw).toFixed(3)),
                        bottom: Number((r.bottom / vh).toFixed(3)),
                        width: Math.round(r.width),
                        height: Math.round(r.height)
                    };
                });
                const interactive = Array.from(document.querySelectorAll('button, a, [role="button"], input[type="button"], input[type="submit"], [data-action], [data-tile-index]'))
                    .slice(0, 35)
                    .map(el => {
                        const r = el.getBoundingClientRect();
                        return {
                            tag: el.tagName.toLowerCase(),
                            id: el.id || '',
                            text: (el.innerText || el.value || el.getAttribute('aria-label') || '').trim().slice(0, 40),
                            role: el.getAttribute('data-role') || el.getAttribute('data-action') || el.getAttribute('data-dir') || '',
                            cx: Number((((r.left + r.right) / 2) / vw).toFixed(3)),
                            cy: Number((((r.top + r.bottom) / 2) / vh).toFixed(3)),
                            left: Number((r.left / vw).toFixed(3)),
                            top: Number((r.top / vh).toFixed(3)),
                            right: Number((r.right / vw).toFixed(3)),
                            bottom: Number((r.bottom / vh).toFixed(3))
                        };
                    })
                    .filter(item => item.right > item.left && item.bottom > item.top);
                const scripts = Array.from(document.querySelectorAll('script'))
                    .map(s => (s.textContent || '').trim())
                    .filter(t => t.length > 0)
                    .join('\n')
                    .slice(0, 3500);
                const visibleText = (document.body ? document.body.innerText : '').replace(/\s+/g, ' ').trim().slice(0, 1200);
                const telemetry = window.__GAME_TELEMETRY__ || null;
                return JSON.stringify({
                    title: document.title || '',
                    url: location.href || '',
                    viewport: { width: vw, height: vh },
                    canvasCount: canvases.length,
                    canvases: canvases,
                    interactiveCount: interactive.length,
                    interactive: interactive,
                    visibleText: visibleText,
                    telemetry: telemetry,
                    inlineScriptSample: scripts
                });
            } catch (e) {
                return JSON.stringify({ error: String(e) });
            }
        })();
    """

    /**
     * Lightweight per-tick telemetry probe for Auto-Pilot loop.
     */
    const val TELEMETRY_PROBE_JS = """
        (function() {
            try {
                const vw = Math.max(window.innerWidth || 1, 1);
                const vh = Math.max(window.innerHeight || 1, 1);
                const interactive = Array.from(document.querySelectorAll('button, [role="button"], [data-role="ENERGY_TARGET"]'))
                    .slice(0, 20)
                    .map(el => {
                        const r = el.getBoundingClientRect();
                        return {
                            id: el.id || '',
                            text: (el.innerText || '').trim().slice(0, 25),
                            role: el.getAttribute('data-role') || el.getAttribute('data-dir') || el.getAttribute('data-action') || '',
                            cx: Number((((r.left + r.right) / 2) / vw).toFixed(3)),
                            cy: Number((((r.top + r.bottom) / 2) / vh).toFixed(3))
                        };
                    });
                return JSON.stringify({
                    title: document.title || '',
                    telemetry: window.__GAME_TELEMETRY__ || null,
                    buttons: interactive
                });
            } catch (e) {
                return JSON.stringify({ error: String(e) });
            }
        })();
    """

    fun dispatchKeyEventJs(keyName: String): String {
        val safeKey = keyName.replace("\"", "").replace("'", "").take(24)
        return """
            (function() {
                const evDown = new KeyboardEvent('keydown', { key: '$safeKey', code: '$safeKey', bubbles: true });
                const evUp = new KeyboardEvent('keyup', { key: '$safeKey', code: '$safeKey', bubbles: true });
                window.dispatchEvent(evDown);
                document.dispatchEvent(evDown);
                setTimeout(() => {
                    window.dispatchEvent(evUp);
                    document.dispatchEvent(evUp);
                }, 60);
            })();
        """.trimIndent()
    }
}
