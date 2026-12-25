package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.NewsArticle
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Modular panel rendered inside SettingsScreen delivering Batches 1–6 real persisted controls:
 * - Separate Headline/Body Arabic & English fonts, weight, headline scale, alignment, numerals, live preview, reset
 * - Home layout mode (BROADSHEET/MAGAZINE/COMPACT) & home blocks visibility
 * - Warm Paper, High Contrast, Reduce Motion
 * - Notification daily max cap, follow-only toggle, digest prefs, in-app inbox
 * - Wi-Fi only video autoplay & offline auto-download, exact cache size readout
 * - Biometric lock toggle, active devices manager, Export My Data (JSON)
 * - Quick hubs: My Feed, Live Services (Weather/FX/Gold/Prayer/Scores), Archive, Editorial Policy
 * - Admin diagnostics: Missing-source/Duplicate checker, Audit log, Articles JSON backup, PII-free crash log
 */
@Composable
fun AdvancedSettingsPanels(
    prefs: UserPreferences,
    prefsStore: PreferencesStore,
    extrasStore: NegmLocalExtrasStore,
    articles: List<NewsArticle>,
    isOwnerStaff: Boolean,
    onOpenMyFeed: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenEditorialPolicy: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = prefs.appLanguage == AppLanguage.EN

    val cacheBytes = remember(ctx) {
        fun dirSize(f: File?): Long = when {
            f == null || !f.exists() -> 0L
            f.isDirectory -> f.listFiles()?.sumOf(::dirSize) ?: 0L
            else -> f.length()
        }
        dirSize(ctx.cacheDir)
    }
    var displayedCacheMb by remember(cacheBytes) { mutableStateOf(String.format("%.2f MB", cacheBytes / (1024.0 * 1024.0))) }
    var devices by remember { mutableStateOf(extrasStore.registerCurrentDevice()) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showCrashDialog by remember { mutableStateOf(false) }
    var showQualityAuditDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Advanced Typography Studio (Batch 1 #1–19, #25)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isEn) "Typography & Numerals Studio" else "استوديو الخطوط والأرقام المتقدم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(if (isEn) "Arabic Font (Headlines)" else "خط العربي — العناوين", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArabicFontOption.arabicChoices.forEach { opt ->
                        FilterChip(
                            selected = prefs.headlineFontStyle == opt,
                            onClick = { scope.launch { prefsStore.setHeadlineFontStyle(opt) } },
                            label = { Text(opt.arabicName, fontFamily = opt.fontFamily, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("ar_head_font_${opt.name}")
                        )
                    }
                }

                Text(if (isEn) "Arabic Font (Body)" else "خط العربي — النص", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArabicFontOption.arabicChoices.forEach { opt ->
                        FilterChip(
                            selected = prefs.fontStyle == opt,
                            onClick = { scope.launch { prefsStore.setFontStyle(opt) } },
                            label = { Text(opt.arabicName, fontFamily = opt.fontFamily) },
                            modifier = Modifier.testTag("ar_body_font_${opt.name}")
                        )
                    }
                }

                Text(if (isEn) "English Font (Headlines)" else "خط الإنجليزي — العناوين", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArabicFontOption.englishChoices.forEach { opt ->
                        FilterChip(
                            selected = prefs.englishHeadlineFont == opt,
                            onClick = { scope.launch { prefsStore.setEnglishFonts(opt, prefs.englishBodyFont) } },
                            label = { Text(opt.arabicName, fontFamily = opt.fontFamily, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("en_head_font_${opt.name}")
                        )
                    }
                }

                Text(if (isEn) "English Font (Body)" else "خط الإنجليزي — النص", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArabicFontOption.englishChoices.forEach { opt ->
                        FilterChip(
                            selected = prefs.englishBodyFont == opt,
                            onClick = { scope.launch { prefsStore.setEnglishFonts(prefs.englishHeadlineFont, opt) } },
                            label = { Text(opt.arabicName, fontFamily = opt.fontFamily) },
                            modifier = Modifier.testTag("en_body_font_${opt.name}")
                        )
                    }
                }

                Text(if (isEn) "Font Weight" else "سمك الخط", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontWeightOption.entries.forEach { w ->
                        FilterChip(
                            selected = prefs.fontWeightOption == w,
                            onClick = { scope.launch { prefsStore.setFontWeightOption(w) } },
                            label = { Text(if (isEn) w.labelEn else w.label) }
                        )
                    }
                }

                Text(if (isEn) "Headline Size (Independent)" else "حجم العناوين (منفصل عن النص)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontScaleOption.entries.forEach { sc ->
                        FilterChip(
                            selected = prefs.headlineFontScale == sc,
                            onClick = { scope.launch { prefsStore.setHeadlineFontScale(sc) } },
                            label = { Text(if (isEn) sc.labelEn else sc.label) }
                        )
                    }
                }

                Text(if (isEn) "Text Alignment" else "محاذاة النص", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextAlignOption.entries.forEach { al ->
                        FilterChip(
                            selected = prefs.textAlignOption == al,
                            onClick = { scope.launch { prefsStore.setTextAlignOption(al) } },
                            label = { Text(if (isEn) al.labelEn else al.label) }
                        )
                    }
                }

                Text(if (isEn) "Numeral Style" else "شكل الأرقام", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumeralStyleOption.entries.forEach { ns ->
                        FilterChip(
                            selected = prefs.numeralStyle == ns,
                            onClick = { scope.launch { prefsStore.setNumeralStyle(ns) } },
                            label = { Text(if (isEn) ns.labelEn else ns.label) }
                        )
                    }
                }

                // Live Preview (#18)
                Surface(tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            (if (isEn) "Live Preview: Breaking News 2026" else "معاينة حية: تغطية نجم نيوز 2026").formatNumerals(prefs.numeralStyle),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            (if (isEn) "Updated 15 minutes ago — 12,450 views." else "آخر تحديث منذ 15 دقيقة — 12,450 مشاهدة.").formatNumerals(prefs.numeralStyle),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                OutlinedButton(
                    onClick = { scope.launch { prefsStore.resetFontsToDefaults() } },
                    modifier = Modifier.fillMaxWidth().testTag("reset_fonts_default_btn")
                ) {
                    Text(if (isEn) "Reset Fonts to Defaults" else "رجوع للخط الافتراضي (Alexandria / IBM Plex)")
                }
            }
        }

        // 2. Home Layout & Visual Surfaces (Batch 2 #26–31, #46, #48–50)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isEn) "Home Layout & Reading Surfaces" else "تخطيط الرئيسية وأوضاع القراءة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "BROADSHEET" to (if (isEn) "Broadsheet" else "جريدة"),
                        "MAGAZINE" to (if (isEn) "Magazine" else "مجلة"),
                        "COMPACT" to (if (isEn) "Compact" else "مختصر")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = prefs.homeLayoutMode == key,
                            onClick = { scope.launch { prefsStore.setHomeLayoutMode(key) } },
                            label = { Text(label) },
                            modifier = Modifier.testTag("layout_mode_$key")
                        )
                    }
                }

                val hiddenSet = remember(prefs.hiddenHomeBlocksCsv) {
                    prefs.hiddenHomeBlocksCsv.split(",").filter { it.isNotBlank() }.toSet()
                }
                Text(if (isEn) "Show / Hide Home Blocks" else "إظهار وإخفاء بلوكات الرئيسية", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "hero" to (if (isEn) "Lead" else "الرئيسي"),
                        "today_file" to (if (isEn) "Today File" else "ملف اليوم"),
                        "editors_picks" to (if (isEn) "Picks" else "اختيارات المحرر"),
                        "photo_day" to (if (isEn) "Photos" else "صور اليوم"),
                        "opinions" to (if (isEn) "Opinions" else "رأي ومقالات"),
                        "on_this_day" to (if (isEn) "History" else "مثل هذا اليوم")
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = id !in hiddenSet,
                            onClick = { scope.launch { prefsStore.toggleHiddenHomeBlock(id) } },
                            label = { Text(label) }
                        )
                    }
                }

                SettingSwitchRow(if (isEn) "Warm Paper Mode" else "وضع ورقي دافئ للقراءة", prefs.warmPaperMode) {
                    scope.launch { prefsStore.setWarmPaperMode(it) }
                }
                SettingSwitchRow(if (isEn) "High Contrast Mode" else "وضع تباين عالي", prefs.highContrastMode) {
                    scope.launch { prefsStore.setHighContrastMode(it) }
                }
                SettingSwitchRow(if (isEn) "Reduce Motion" else "تقليل الحركة والانتقالات", prefs.reduceMotionEnabled) {
                    scope.launch { prefsStore.setReduceMotionEnabled(it) }
                }
            }
        }

        // 3. Notifications Cap, Digests & Offline (Batch 4 #86–89, Batch 5 #102–109)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isEn) "Digests, Alerts & Storage" else "النشرات والتنبيهات والتخزين",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                SettingSwitchRow(if (isEn) "Follow-Only Notifications" else "إشعارات المتابعات فقط", prefs.followOnlyNotifications) {
                    scope.launch { prefsStore.setFollowOnlyNotifications(it) }
                }
                Text(
                    if (isEn) "Daily Max Notifications: ${prefs.dailyMaxNotifications}" else "الحد الأقصى للإشعارات يوميًا: ${prefs.dailyMaxNotifications}",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = prefs.dailyMaxNotifications.toFloat(),
                    onValueChange = { scope.launch { prefsStore.setDailyMaxNotifications(it.toInt()) } },
                    valueRange = 1f..40f
                )
                SettingSwitchRow(if (isEn) "Wi-Fi Only Video Autoplay" else "تشغيل الفيديو على الواي فاي فقط", prefs.wifiOnlyVideoAutoplay) {
                    scope.launch { prefsStore.setWifiOnlyVideoAutoplay(it) }
                }
                SettingSwitchRow(if (isEn) "Wi-Fi Only Auto-Download" else "تنزيل تلقائي للأخبار على الواي فاي", prefs.autoDownloadWifiOnly) {
                    scope.launch { prefsStore.setAutoDownloadWifiOnly(it) }
                }
                SettingSwitchRow(if (isEn) "Morning Edition" else "النشرة الصباحية", prefs.morningDigestEnabled) {
                    scope.launch { prefsStore.setDigestPrefs(it, prefs.eveningDigestEnabled, prefs.weeklyDigestEnabled) }
                }
                SettingSwitchRow(if (isEn) "Evening Edition" else "النشرة المسائية", prefs.eveningDigestEnabled) {
                    scope.launch { prefsStore.setDigestPrefs(prefs.morningDigestEnabled, it, prefs.weeklyDigestEnabled) }
                }
                SettingSwitchRow(if (isEn) "Weekly Digest" else "الملخص الأسبوعي", prefs.weeklyDigestEnabled) {
                    scope.launch { prefsStore.setDigestPrefs(prefs.morningDigestEnabled, prefs.eveningDigestEnabled, it) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEn) "Cache Size: $displayedCacheMb" else "حجم الملفات المؤقتة: $displayedCacheMb", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        runCatching { ctx.cacheDir?.deleteRecursively() }
                        displayedCacheMb = "0.00 MB"
                    }) { Text(if (isEn) "Clear" else "مسح") }
                }
                OutlinedButton(onClick = onOpenInbox, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isEn) "Open Notification Inbox (${extrasStore.getInbox().size})" else "صندوق الإشعارات (${extrasStore.getInbox().size})")
                }
            }
        }

        // 4. Security, Devices, Export & Hubs (Batch 5 #120–122 & Quick Links)
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isEn) "Security, Devices & Hubs" else "الأمان والأجهزة والخدمات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                SettingSwitchRow(if (isEn) "Biometric / Device Lock" else "قفل الحساب ببصمة / رمز الجهاز", prefs.biometricLockEnabled) {
                    scope.launch { prefsStore.setBiometricLockEnabled(it) }
                }
                Text(
                    if (isEn) "Signed-in Devices: ${devices.size}" else "الأجهزة المسجلة: ${devices.size}",
                    style = MaterialTheme.typography.bodySmall
                )
                devices.forEach { d ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${d.model} (${d.osVersion})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { extrasStore.revokeDevice(d.deviceId); devices = extrasStore.getDevices() }) {
                            Text(if (isEn) "Remove" else "إزالة")
                        }
                    }
                }
                Button(onClick = {
                    val json = extrasStore.exportAllAsJson()
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_TEXT, json)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(Intent.createChooser(share, if (isEn) "Export My Data" else "تصدير بياناتي"))
                }, modifier = Modifier.fillMaxWidth().testTag("export_my_data_btn")) {
                    Text(if (isEn) "Export My Data (JSON)" else "تصدير بياناتي (JSON)")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenMyFeed, modifier = Modifier.weight(1f)) { Text(if (isEn) "My Feed" else "خلاصتي") }
                    OutlinedButton(onClick = onOpenServices, modifier = Modifier.weight(1f)) { Text(if (isEn) "Services" else "الخدمات") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenArchive, modifier = Modifier.weight(1f)) { Text(if (isEn) "Archive" else "الأرشيف") }
                    OutlinedButton(onClick = onOpenEditorialPolicy, modifier = Modifier.weight(1f)) { Text(if (isEn) "Editorial Policy" else "سياسة التحرير") }
                }
            }
        }

        // 5. Editorial Quality, Backup & Diagnostics (Batch 6 #142–149)
        if (isOwnerStaff) {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isEn) "Owner Diagnostics & Backup" else "تشخيص التحرير والنسخ الاحتياطي للمدير",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val topKw = extrasStore.getTopSearchKeywords(5)
                    if (topKw.isNotEmpty()) {
                        Text(
                            "${if (isEn) "Top Searches:" else "أكثر كلمات البحث:"} ${topKw.joinToString(" • ") { "${it.first} (${it.second})" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showQualityAuditDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (isEn) "Source Check" else "فحص المصادر والتكرار")
                        }
                        OutlinedButton(onClick = { showAuditDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (isEn) "Audit Log" else "سجل التعديلات")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val arr = JSONArray()
                            articles.take(200).forEach { a ->
                                arr.put(JSONObject().apply {
                                    put("id", a.id); put("title", a.title); put("summary", a.summary)
                                    put("category", a.categoryId); put("source", a.sourceName)
                                    put("author", a.authorName); put("views", a.viewsCount)
                                })
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_TEXT, arr.toString(2))
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            ctx.startActivity(Intent.createChooser(share, "نسخ احتياطي للأخبار JSON"))
                        }, modifier = Modifier.weight(1f)) {
                            Text(if (isEn) "Backup JSON" else "نسخ احتياطي للأخبار")
                        }
                        OutlinedButton(onClick = { showCrashDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (isEn) "Error Log" else "سجل الأعطال")
                        }
                    }
                }
            }
        }
    }

    if (showQualityAuditDialog) {
        val noSource = articles.filter { it.sourceName.isBlank() }
        val dupes = articles.groupBy { it.title.trim().lowercase() }.filter { it.value.size > 1 }
        AlertDialog(
            onDismissRequest = { showQualityAuditDialog = false },
            title = { Text(if (isEn) "Editorial Quality Audit" else "فحص المصادر والعناوين المكررة") },
            text = {
                Text(
                    if (isEn) "Missing Source: ${noSource.size}\nDuplicate Headlines: ${dupes.size}"
                    else "أخبار بدون مصدر: ${noSource.size}\nعناوين مكررة: ${dupes.size}\n" +
                        dupes.keys.take(5).joinToString("\n") { "• $it" }
                )
            },
            confirmButton = { TextButton(onClick = { showQualityAuditDialog = false }) { Text("OK") } }
        )
    }

    if (showAuditDialog) {
        val logs = extrasStore.getAuditLog()
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text(if (isEn) "Editorial Audit Log" else "سجل من عدّل ماذا") },
            text = {
                Text(
                    if (logs.isEmpty()) (if (isEn) "No audit entries yet." else "لا توجد تعديلات مسجلة بعد.")
                    else logs.take(15).joinToString("\n") { "${it.actor}: ${it.action} — ${it.targetTitle}" }
                )
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("OK") } }
        )
    }

    if (showCrashDialog) {
        val logs = extrasStore.getCrashLogs()
        AlertDialog(
            onDismissRequest = { showCrashDialog = false },
            title = { Text(if (isEn) "PII-Free Error Log" else "سجل الأعطال (بدون بيانات شخصية)") },
            text = {
                Text(
                    if (logs.isEmpty()) (if (isEn) "No errors recorded." else "لا توجد أعطال مسجلة.")
                    else logs.take(15).joinToString("\n") { "[${it.screen}] ${it.message}" }
                )
            },
            confirmButton = {
                TextButton(onClick = { extrasStore.clearCrashLogs(); showCrashDialog = false }) {
                    Text(if (isEn) "Clear" else "مسح")
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
