package com.alirahimi.flashcard.core.domain.model

enum class DistributionFlavor {
    FOSS,
    PLAY
}

enum class SupportProduct(val productId: String) {
    REMOVE_ADS_PRO("flashcard_remove_ads_pro"),
    TIP_COFFEE_SMALL("flashcard_tip_coffee_small"),
    TIP_COFFEE_LARGE("flashcard_tip_coffee_large")
}

data class PurchaseEntitlements(
    val isPro: Boolean = false,
    val tipsGivenCount: Int = 0,
    val proPriceLabel: String? = null,
    val smallCoffeePriceLabel: String? = null,
    val largeCoffeePriceLabel: String? = null
)

data class SupportLinks(
    val buyMeACoffeeUrl: String = "https://buymeacoffee.com/aliiiw",
    val githubSponsorsUrl: String? = null,
    val githubRepoUrl: String = "https://github.com/Aliiiw/FlashCard-Learning",
    val privacyPolicyUrl: String = "https://flashcard.alirahimi.dev/privacy-policy.html",
    val webPwaUrl: String = "https://flashcard.alirahimi.dev/"
)
