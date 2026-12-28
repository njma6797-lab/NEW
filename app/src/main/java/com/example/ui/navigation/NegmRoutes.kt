package com.example.ui.navigation

import android.net.Uri
import com.example.data.model.CUSTOM_SCHEME
import com.example.data.model.DEEP_LINK_HOST

object NegmRoutes {
    const val HOME = "home"
    const val LIVE = "live"
    const val LATEST = "latest"
    const val TODAY = "today"
    const val BREAKING = "breaking"
    const val POPULAR = "popular"
    const val CATEGORIES = "categories"
    const val CATEGORY_DETAIL = "category/{id}"
    const val NEWS_DETAIL = "news/{id}"
    const val SEARCH = "search"
    const val BOOKMARKS = "bookmarks"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val ADMIN_ADD = "admin/add"
    const val ADMIN_EDIT = "admin/edit/{id}"
    const val ABOUT = "about"
    const val CONTACT = "contact"
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val COMMERCIAL_PROFILE = "commercial_profile"
    const val STUDIO_TOOLS = "studio_tools"
    const val NEGM_API = "negm_api"
    const val REELS = "reels"
    const val MY_FEED = "my_feed"
    const val SERVICES = "services"
    const val INBOX = "inbox"
    const val ARCHIVE = "archive"
    const val EDITORIAL_POLICY = "editorial_policy"
    const val TOPIC_PAGE = "topic/{tag}"
    const val AUTHOR_PAGE = "author/{name}"
    const val MORE = "more"

    fun categoryDetail(id: String): String = "category/${Uri.encode(id)}"
    fun newsDetail(id: String): String = "news/${Uri.encode(id)}"
    fun adminEdit(id: String): String = "admin/edit/${Uri.encode(id)}"
    fun topicPage(tag: String): String = "topic/${Uri.encode(tag)}"
    fun authorPage(name: String): String = "author/${Uri.encode(name)}"

    fun resolveDeepLinkRoute(uri: Uri?): String? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        val path = uri.path.orEmpty()

        val normalizedPath = when {
            scheme == CUSTOM_SCHEME -> {
                val h = host.orEmpty()
                if (h.isBlank()) path else "/$h$path"
            }
            (scheme == "https" || scheme == "http") && (host == "negmnews.web.app" || host == "negmnews.app" || host == "negmnews.duckdns.org") -> {
                val qNews = uri.getQueryParameter("news")?.trim().orEmpty()
                val qCat = uri.getQueryParameter("cat")?.trim().orEmpty()
                val qTab = uri.getQueryParameter("tab")?.trim()?.lowercase().orEmpty()
                val qChannel = uri.getQueryParameter("channel")?.trim().orEmpty()
                val qVideo = uri.getQueryParameter("video")?.trim().orEmpty()
                val qSearch = uri.getQueryParameter("q")?.trim().orEmpty()
                val strippedPath = when {
                    path == "/docs" || path == "/docs/" -> "/"
                    path.startsWith("/docs/") -> path.removePrefix("/docs")
                    else -> path
                }
                when {
                    qNews.isNotBlank() -> "/news/$qNews"
                    qCat.isNotBlank() && qCat != "all" -> "/category/$qCat"
                    qChannel.isNotBlank() || qVideo.isNotBlank() -> "/live"
                    qTab == "live" || qTab == "videos" -> "/live"
                    qTab == "bookmarks" -> "/bookmarks"
                    qTab == "about" -> "/about"
                    qTab == "owner" -> "/admin"
                    qTab == "channel" || qTab == "commercial" -> "/channel"
                    qTab == "studio" || qTab == "tools" -> "/studio"
                    qTab == "api" || qTab == "negm_nes" -> "/api"
                    qTab == "reels" || qTab == "shorts" -> "/reels"
                    qSearch.isNotBlank() -> "/search"
                    else -> strippedPath
                }
            }
            else -> return null
        }.trimEnd('/')

        return when {
            normalizedPath.isBlank() || normalizedPath == "/" -> HOME
            normalizedPath == "/live" -> LIVE
            normalizedPath == "/latest" -> LATEST
            normalizedPath == "/today" -> TODAY
            normalizedPath == "/breaking" -> BREAKING
            normalizedPath == "/popular" -> POPULAR
            normalizedPath == "/categories" -> CATEGORIES
            normalizedPath.startsWith("/category/") -> {
                val id = normalizedPath.removePrefix("/category/").substringBefore("/")
                if (id.isNotBlank()) categoryDetail(id) else CATEGORIES
            }
            normalizedPath.startsWith("/news/") -> {
                val id = normalizedPath.removePrefix("/news/").substringBefore("/")
                if (id.isNotBlank()) newsDetail(id) else HOME
            }
            normalizedPath == "/search" -> SEARCH
            normalizedPath == "/bookmarks" -> BOOKMARKS
            normalizedPath == "/notifications" -> NOTIFICATIONS
            normalizedPath == "/settings" -> SETTINGS
            normalizedPath == "/profile" -> PROFILE
            normalizedPath == "/channel" || normalizedPath == "/commercial" || normalizedPath == "/commercial_profile" -> COMMERCIAL_PROFILE
            normalizedPath == "/studio" || normalizedPath == "/tools" || normalizedPath == "/studio_tools" -> STUDIO_TOOLS
            normalizedPath == "/api" || normalizedPath == "/negm_nes" || normalizedPath == "/api.html" -> NEGM_API
            normalizedPath == "/reels" || normalizedPath == "/shorts" -> REELS
            normalizedPath == "/admin" -> ADMIN
            normalizedPath == "/admin/add" -> ADMIN_ADD
            normalizedPath.startsWith("/admin/edit/") -> {
                val id = normalizedPath.removePrefix("/admin/edit/").substringBefore("/")
                if (id.isNotBlank()) adminEdit(id) else ADMIN
            }
            normalizedPath == "/about" -> ABOUT
            normalizedPath == "/contact" -> CONTACT
            normalizedPath == "/privacy" -> PRIVACY
            normalizedPath == "/terms" -> TERMS
            normalizedPath == "/myfeed" || normalizedPath == "/my_feed" -> MY_FEED
            normalizedPath == "/services" || normalizedPath == "/markets" -> SERVICES
            normalizedPath == "/inbox" -> INBOX
            normalizedPath == "/archive" -> ARCHIVE
            normalizedPath == "/editorial" || normalizedPath == "/editorial-policy" -> EDITORIAL_POLICY
            normalizedPath == "/more" -> MORE
            normalizedPath.startsWith("/topic/") -> topicPage(normalizedPath.removePrefix("/topic/").substringBefore("/"))
            normalizedPath.startsWith("/author/") -> authorPage(normalizedPath.removePrefix("/author/").substringBefore("/"))
            else -> HOME
        }
    }

    val bottomNavRoutes = setOf(HOME, LIVE, BOOKMARKS, MORE, CATEGORIES, SETTINGS)

    fun canonicalPathForDeepLink(route: String): String = when {
        route == HOME -> "$DEEP_LINK_HOST/"
        route.startsWith("news/") -> "$DEEP_LINK_HOST/?news=${route.removePrefix("news/")}"
        route.startsWith("category/") -> "$DEEP_LINK_HOST/?cat=${route.removePrefix("category/")}"
        route == LIVE -> "$DEEP_LINK_HOST/?tab=live"
        route == BOOKMARKS -> "$DEEP_LINK_HOST/?tab=bookmarks"
        route == ABOUT -> "$DEEP_LINK_HOST/?tab=about"
        route == ADMIN -> "$DEEP_LINK_HOST/?tab=owner"
        route == COMMERCIAL_PROFILE -> "$DEEP_LINK_HOST/?tab=channel"
        route == STUDIO_TOOLS -> "$DEEP_LINK_HOST/?tab=studio"
        route == NEGM_API -> "$DEEP_LINK_HOST/api.html"
        route == REELS -> "$DEEP_LINK_HOST/?tab=reels"
        route == SEARCH -> "$DEEP_LINK_HOST/?tab=home&q="
        else -> "$DEEP_LINK_HOST/?tab=${Uri.encode(route)}"
    }
}
