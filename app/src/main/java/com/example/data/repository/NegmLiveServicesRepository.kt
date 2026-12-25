package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class WeatherSnapshot(
    val cityName: String,
    val tempC: Double,
    val windKmh: Double,
    val code: Int,
    val sourceName: String = "Open-Meteo"
) {
    fun formattedTemp(unit: String): String =
        if (unit.equals("F", ignoreCase = true)) {
            val f = tempC * 9.0 / 5.0 + 32.0
            "${f.toInt()}°F"
        } else {
            "${tempC.toInt()}°C"
        }
}

data class CurrencySnapshot(
    val base: String = "USD",
    val ratesToEgp: Map<String, Double>,
    val updatedAt: String,
    val sourceName: String = "ExchangeRate-API (open.er-api.com)"
)

data class GoldSnapshot(
    val ounceUsd: Double,
    val gram24Egp: Double,
    val gram21Egp: Double,
    val gram18Egp: Double,
    val updatedAt: String,
    val sourceName: String = "open.er-api.com (XAU/USD & EGP)"
)

data class PrayerTimesSnapshot(
    val city: String,
    val dateReadable: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val sourceName: String = "AlAdhan API (api.aladhan.com)"
)

data class MatchScoreItem(
    val id: String,
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String,
    val awayScore: String,
    val statusText: String,
    val sourceName: String = "ESPN Public Scoreboard"
)

data class HistoricalEventItem(
    val year: String,
    val title: String,
    val sourceUrl: String,
    val sourceName: String = "Wikipedia On This Day"
)

object NegmLiveServicesRepository {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    val supportedCities = listOf(
        Triple("القاهرة", "Cairo", 30.0444 to 31.2357),
        Triple("الإسكندرية", "Alexandria", 31.2001 to 29.9187),
        Triple("الرياض", "Riyadh", 24.7136 to 46.6753),
        Triple("دبي", "Dubai", 25.2048 to 55.2708),
        Triple("القدس", "Jerusalem", 31.7683 to 35.2137),
        Triple("عمان", "Amman", 31.9454 to 35.9284),
        Triple("الدوحة", "Doha", 25.2854 to 51.5310),
        Triple("الرباط", "Rabat", 34.0209 to -6.8416),
        Triple("لندن", "London", 51.5072 to -0.1276),
        Triple("نيويورك", "New York", 40.7128 to -74.0060)
    )

    private fun getString(url: String): String? = runCatching {
        val req = Request.Builder().url(url).header("User-Agent", "NEGM-NEWS-Android/1.0").build()
        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    suspend fun fetchWeather(cityEn: String): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val match = supportedCities.firstOrNull {
            it.second.equals(cityEn, ignoreCase = true) || it.first == cityEn
        } ?: supportedCities.first()
        val (lat, lon) = match.third
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true"
        val raw = getString(url) ?: return@withContext null
        runCatching {
            val cw = JSONObject(raw).getJSONObject("current_weather")
            WeatherSnapshot(
                cityName = match.first,
                tempC = cw.getDouble("temperature"),
                windKmh = cw.optDouble("windspeed", 0.0),
                code = cw.optInt("weathercode", 0)
            )
        }.getOrNull()
    }

    suspend fun fetchCurrencyRates(): CurrencySnapshot? = withContext(Dispatchers.IO) {
        val raw = getString("https://open.er-api.com/v6/latest/USD") ?: return@withContext null
        runCatching {
            val root = JSONObject(raw)
            val rates = root.getJSONObject("rates")
            val egpPerUsd = rates.optDouble("EGP", 0.0)
            if (egpPerUsd <= 0.0) return@runCatching null
            val eurPerUsd = rates.optDouble("EUR", 0.0)
            val gbpPerUsd = rates.optDouble("GBP", 0.0)
            val sarPerUsd = rates.optDouble("SAR", 0.0)
            val aedPerUsd = rates.optDouble("AED", 0.0)
            val kwdPerUsd = rates.optDouble("KWD", 0.0)
            val map = linkedMapOf(
                "USD" to egpPerUsd,
                "EUR" to (if (eurPerUsd > 0) egpPerUsd / eurPerUsd else 0.0),
                "GBP" to (if (gbpPerUsd > 0) egpPerUsd / gbpPerUsd else 0.0),
                "SAR" to (if (sarPerUsd > 0) egpPerUsd / sarPerUsd else 0.0),
                "AED" to (if (aedPerUsd > 0) egpPerUsd / aedPerUsd else 0.0),
                "KWD" to (if (kwdPerUsd > 0) egpPerUsd / kwdPerUsd else 0.0)
            ).filterValues { it > 0.0 }
            CurrencySnapshot(
                ratesToEgp = map,
                updatedAt = root.optString("time_last_update_utc", "").take(25)
            )
        }.getOrNull()
    }

    suspend fun fetchGoldPrices(): GoldSnapshot? = withContext(Dispatchers.IO) {
        val fx = fetchCurrencyRates() ?: return@withContext null
        val egpPerUsd = fx.ratesToEgp["USD"] ?: return@withContext null
        // Attempt free gold spot JSON; return null cleanly if unreachable (never fake numbers!)
        val rawSpot = getString("https://api.gold-api.com/price/XAU") ?: return@withContext null
        runCatching {
            val obj = JSONObject(rawSpot)
            val ounceUsd = obj.optDouble("price", 0.0)
            if (ounceUsd <= 0.0) return@runCatching null
            val gram24Usd = ounceUsd / 31.1034768
            val gram24Egp = gram24Usd * egpPerUsd
            GoldSnapshot(
                ounceUsd = ounceUsd,
                gram24Egp = gram24Egp,
                gram21Egp = gram24Egp * (21.0 / 24.0),
                gram18Egp = gram24Egp * (18.0 / 24.0),
                updatedAt = obj.optString("updatedAt", fx.updatedAt).take(25),
                sourceName = "api.gold-api.com & open.er-api.com"
            )
        }.getOrNull()
    }

    suspend fun fetchPrayerTimes(cityEn: String): PrayerTimesSnapshot? = withContext(Dispatchers.IO) {
        val cleanCity = cityEn.ifBlank { "Cairo" }
        val enc = URLEncoder.encode(cleanCity, "UTF-8")
        val country = when (cleanCity.lowercase()) {
            "riyadh" -> "Saudi+Arabia"
            "dubai" -> "UAE"
            "doha" -> "Qatar"
            "amman" -> "Jordan"
            "rabat" -> "Morocco"
            "london" -> "UK"
            "new york" -> "USA"
            "jerusalem" -> "Palestine"
            else -> "Egypt"
        }
        val raw = getString("https://api.aladhan.com/v1/timingsByCity?city=$enc&country=$country&method=5") ?: return@withContext null
        runCatching {
            val data = JSONObject(raw).getJSONObject("data")
            val t = data.getJSONObject("timings")
            val d = data.getJSONObject("date").optString("readable", "")
            PrayerTimesSnapshot(
                city = cleanCity,
                dateReadable = d,
                fajr = t.optString("Fajr"),
                sunrise = t.optString("Sunrise"),
                dhuhr = t.optString("Dhuhr"),
                asr = t.optString("Asr"),
                maghrib = t.optString("Maghrib"),
                isha = t.optString("Isha")
            )
        }.getOrNull()
    }

    suspend fun fetchLiveMatches(): List<MatchScoreItem> = withContext(Dispatchers.IO) {
        val endpoints = listOf(
            "UEFA Champions League" to "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard",
            "Premier League" to "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard",
            "La Liga" to "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard"
        )
        val out = mutableListOf<MatchScoreItem>()
        for ((league, url) in endpoints) {
            val raw = getString(url) ?: continue
            runCatching {
                val events = JSONObject(raw).optJSONArray("events") ?: return@runCatching
                for (i in 0 until minOf(events.length(), 4)) {
                    val ev = events.getJSONObject(i)
                    val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                    val competitors = comp.optJSONArray("competitors") ?: continue
                    if (competitors.length() < 2) continue
                    val home = competitors.getJSONObject(0)
                    val away = competitors.getJSONObject(1)
                    val status = ev.optJSONObject("status")?.optJSONObject("type")?.optString("shortDetail", "") ?: ""
                    out.add(
                        MatchScoreItem(
                            id = ev.optString("id"),
                            league = league,
                            homeTeam = home.optJSONObject("team")?.optString("shortDisplayName", "Home") ?: "Home",
                            awayTeam = away.optJSONObject("team")?.optString("shortDisplayName", "Away") ?: "Away",
                            homeScore = home.optString("score", "0"),
                            awayScore = away.optString("score", "0"),
                            statusText = status
                        )
                    )
                }
            }
        }
        out
    }

    suspend fun fetchOnThisDay(month: Int, day: Int, lang: String): List<HistoricalEventItem> = withContext(Dispatchers.IO) {
        val code = if (lang == "en") "en" else "ar"
        val mm = month.toString().padStart(2, '0')
        val dd = day.toString().padStart(2, '0')
        val raw = getString("https://$code.wikipedia.org/api/rest_v1/feed/onthisday/events/$mm/$dd") ?: return@withContext emptyList()
        runCatching {
            val events = JSONObject(raw).optJSONArray("events") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until minOf(events.length(), 5)) {
                    val e = events.getJSONObject(i)
                    val pages = e.optJSONArray("pages")
                    val firstUrl = pages?.optJSONObject(0)?.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
                        ?: "https://$code.wikipedia.org"
                    add(
                        HistoricalEventItem(
                            year = e.optInt("year", 0).takeIf { it != 0 }?.toString() ?: "",
                            title = e.optString("text"),
                            sourceUrl = firstUrl,
                            sourceName = if (code == "en") "Wikipedia" else "ويكيبيديا"
                        )
                    )
                }
            }.filter { it.title.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
