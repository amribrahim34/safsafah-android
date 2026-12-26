package com.example.core

import com.example.BuildConfig

/** Pages the app links to on the website, in the app's language. */
object Site {
    const val PRIVACY = "privacy-policy"
    const val SHIPPING = "shipping-policy"
    const val REFUND = "refund-policy"
    const val SOURCING = "how-we-choose-suppliers"
    const val BLOG = "blog"
    const val ABOUT = "about"
    const val CONTACT = "contact"
    const val COLLABORATOR_DASHBOARD = "collaborator"

    fun url(page: String): String = "${BuildConfig.SITE_URL}/${AppLanguage.code}/$page"

    /** The address of a product's page on the website, in the app's language. */
    fun productUrl(slug: String): String = url("product/$slug")

    /** The address of a routine's page on the website, in the app's language. */
    fun routineUrl(slug: String): String = url("routine/$slug")

    /** The address of a gift box's page on the website, in the app's language. */
    fun boxUrl(slug: String): String = url("boxes/$slug")
}
