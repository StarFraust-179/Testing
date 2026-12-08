package com.example.data

import com.example.browser.WebBrowserCatalog
import com.example.model.GameBookmark
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PlaybookSourceMode
import com.example.model.RuleActionType

object StarterPlaybooks {
    data class StarterBundle(
        val playbook: Playbook,
        val rules: List<PlaybookRule>
    )

    fun defaultBookmarks(): List<GameBookmark> = listOf(
        GameBookmark(
            title = "Neon Brick Breaker",
            url = WebBrowserCatalog.builtInGames[0].assetUrl,
            category = "Arcade"
        ),
        GameBookmark(
            title = "Cyber Grid 2048",
            url = WebBrowserCatalog.builtInGames[1].assetUrl,
            category = "Puzzle"
        ),
        GameBookmark(
            title = "Starfighter Dodge",
            url = WebBrowserCatalog.builtInGames[2].assetUrl,
            category = "Action"
        ),
        GameBookmark(
            title = "Play 2048 Web",
            url = "https://play2048.co/",
            category = "Web"
        )
    )

    fun defaultPlaybooks(): List<StarterBundle> = listOf(
        StarterBundle(
            playbook = Playbook(
                title = "Neon Brick Breaker",
                urlPattern = WebBrowserCatalog.builtInGames[0].assetUrl,
                genre = "Arcade",
                sourceMode = PlaybookSourceMode.UNDER_CODE_SCAN.name,
                winCondition = "Clear all 24 neon bricks before losing 3 lives.",
                strategySummary = "Track the amber ball X-coordinate and keep the cyan paddle centered beneath its trajectory.",
                controlsSummary = "Tap left/right half or use ArrowLeft/ArrowRight."
            ),
            rules = listOf(
                PlaybookRule(
                    label = "Steer Paddle Left",
                    triggerCondition = "Ball X < Paddle Center X",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.22,
                    targetY = 0.90,
                    priority = 90L,
                    enabled = true
                ),
                PlaybookRule(
                    label = "Steer Paddle Right",
                    triggerCondition = "Ball X > Paddle Center X",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.78,
                    targetY = 0.90,
                    priority = 90L,
                    enabled = true
                )
            )
        ),
        StarterBundle(
            playbook = Playbook(
                title = "Cyber Grid 2048",
                urlPattern = WebBrowserCatalog.builtInGames[1].assetUrl,
                genre = "Puzzle",
                sourceMode = PlaybookSourceMode.UNDER_CODE_SCAN.name,
                winCondition = "Merge matching numbered tiles up to 2048.",
                strategySummary = "Stack highest-value tiles into the bottom-left corner using ArrowDown and ArrowLeft priority.",
                controlsSummary = "Swipe or ArrowUp/ArrowDown/ArrowLeft/ArrowRight."
            ),
            rules = listOf(
                PlaybookRule(
                    label = "Corner Stack Down",
                    triggerCondition = "Vertical merge available or board open",
                    actionType = RuleActionType.KEY_PRESS.name,
                    targetX = 0.50,
                    targetY = 0.90,
                    keyCode = "ArrowDown",
                    priority = 85L,
                    enabled = true
                ),
                PlaybookRule(
                    label = "Corner Stack Left",
                    triggerCondition = "Horizontal merge toward bottom-left",
                    actionType = RuleActionType.KEY_PRESS.name,
                    targetX = 0.22,
                    targetY = 0.90,
                    keyCode = "ArrowLeft",
                    priority = 80L,
                    enabled = true
                )
            )
        ),
        StarterBundle(
            playbook = Playbook(
                title = "Starfighter Dodge",
                urlPattern = WebBrowserCatalog.builtInGames[2].assetUrl,
                genre = "Action",
                sourceMode = PlaybookSourceMode.UNDER_CODE_SCAN.name,
                winCondition = "Dodge crimson meteors and collect golden energy cores.",
                strategySummary = "Evaluate all 3 lanes each tick; evade descending meteors and steer into golden energy cores.",
                controlsSummary = "Tap Lane 1 / Lane 2 / Lane 3 buttons or ArrowLeft/ArrowRight."
            ),
            rules = listOf(
                PlaybookRule(
                    label = "Evade to Safe Lane",
                    triggerCondition = "Meteor approaching current lane",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.50,
                    targetY = 0.91,
                    priority = 95L,
                    enabled = true
                )
            )
        ),
        StarterBundle(
            playbook = Playbook(
                title = "Rune Target Blitz",
                urlPattern = WebBrowserCatalog.builtInGames[3].assetUrl,
                genre = "Reaction",
                sourceMode = PlaybookSourceMode.UNDER_CODE_SCAN.name,
                winCondition = "Tap glowing green ENERGY runes to build x10 combo; avoid red hazards.",
                strategySummary = "Scan the 3x3 rune grid for ENERGY_TARGET bounding boxes and tap immediately.",
                controlsSummary = "Direct tile tap on glowing green rune."
            ),
            rules = listOf(
                PlaybookRule(
                    label = "Lock Green Energy Rune",
                    triggerCondition = "Tile has ENERGY_TARGET role",
                    actionType = RuleActionType.TAP.name,
                    targetX = 0.50,
                    targetY = 0.50,
                    priority = 95L,
                    enabled = true
                )
            )
        )
    )
}
