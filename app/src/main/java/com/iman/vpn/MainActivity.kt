
package com.iman.vpn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iman.vpn.core.*
import com.iman.vpn.data.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ImanVpnApp(EncryptedProfileStore(this))
        }
    }
}

private val night = Color(0xFF080D18)
private val card = Color(0xFF121D30)
private val aqua = Color(0xFF62D8FF)

@Composable
private fun ImanVpnApp(store: EncryptedProfileStore) {

    val scope = rememberCoroutineScope()
    val repo = remember { SubscriptionRepository() }

    val initialLoad = remember {
        runCatching { store.load() }
    }

    var profiles by remember {
        mutableStateOf(initialLoad.getOrDefault(emptyList()))
    }

    var storageReady by remember {
        mutableStateOf(initialLoad.isSuccess)
    }

    var input by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    var engine by remember {
        mutableStateOf(EngineChoice.AUTO)
    }

    var selectedProfileId by remember {
        mutableStateOf<String?>(null)
    }

    var busy by remember { mutableStateOf(false) }
    var showSources by remember { mutableStateOf(false) }

    var status by remember {
        mutableStateOf(
            initialLoad.exceptionOrNull()?.message
                ?: "برنامه آماده مدیریت پروفایل‌ها است."
        )
    }

    val starterSources = remember {
        listOf(
            "https://raw.githubusercontent.com/VOID-Anonymity/V.O.I.D-VPN_Bypass/refs/heads/main/url_work.txt",
            "https://raw.githubusercontent.com/hello-world-1989/cn-news/main/end-gfw-together",
            "https://raw.githubusercontent.com/Leon406/SubCrawler/master/sub/share/vless",
            "https://raw.githubusercontent.com/Leon406/SubCrawler/main/sub/share/a11",
            "https://raw.githubusercontent.com/mheidari98/.proxy/main/all",
            "https://raw.githubusercontent.com/moneyfly1/collectSub/refs/heads/main/config_all_merged_nodes.txt",
            "https://raw.githubusercontent.com/itsyebekhe/PSG/main/config.txt",
            "https://raw.githubusercontent.com/AzadNetCH/Clash/main/AzadNet.txt",
            "https://raw.githubusercontent.com/LalatinaHub/Mineral/refs/heads/master/result/nodes"
        )
    }

    fun persist(updated: List<ProxyProfile>): Boolean {
        if (!storageReady) {
            status = "ذخیره‌سازی در دسترس نیست؛ اطلاعات قبلی حفظ شده است."
            return false
        }

        return try {
            store.save(updated)
            profiles = updated
            true
        } catch (e: Exception) {
            status = e.message ?: "ذخیره اطلاعات ناموفق بود."
            false
        }
    }

    fun addProfiles(text: String, source: String): Boolean {
        if (!storageReady) {
            status = "ابتدا باید مشکل ذخیره‌سازی برطرف شود."
            return false
        }

        val parsed = LinkParser.parseInput(text, source)

        if (parsed.isEmpty()) {
            status = "کانفیگ معتبر پشتیبانی‌شده پیدا نشد."
            return false
        }

        val known = profiles.map { it.uri }.toSet()
        val fresh = parsed.filterNot { it.uri in known }

        if (fresh.isEmpty()) {
            status = "همه کانفیگ‌ها قبلاً اضافه شده‌اند."
            return false
        }

        val updated = profiles + fresh

        if (persist(updated)) {
            status = "${fresh.size} پروفایل جدید اضافه شد."
            return true
        }

        return false
    }

    val visibleProfiles = profiles.filter { profile ->
        val query = searchQuery.trim()

        query.isEmpty() ||
            profile.safeLabel().contains(query, true) ||
            profile.protocol.contains(query, true) ||
            profile.source.contains(query, true)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = aqua,
            background = night,
            surface = card,
            onSurface = Color.White
        )
    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF14233D), night)
                    )
                ),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 24.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Text(
                    "IMAN VPN",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    "COMMUNITY • OPEN SOURCE • ANDROID",
                    color = aqua,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = card
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .background(
                                    Color(0xFF1A3550),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "I",
                                color = aqua,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            "مدیریت کانفیگ‌ها",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "${profiles.size} پروفایل ذخیره‌شده",
                            color = aqua
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            status,
                            color = Color(0xFFFFC979),
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                status = "موتور واقعی VPN هنوز نصب و راه‌اندازی نشده است."
                            },
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("اتصال VPN — در انتظار موتور")
                        }

                        Button(
                            onClick = {
                                val selected = profiles.firstOrNull {
                                    it.id == selectedProfileId
                                }

                                if (selected == null) {
                                    status = "ابتدا یک پروفایل انتخاب کن."
                                } else {
                                    try {
                                        val config =
                                            SingBoxConfigBuilder.build(selected)

                                        val error =
                                            SingBoxConfigValidator.validate(config)

                                        status = if (error == null) {
                                            "آزمایش موفق: کانفیگ معتبر است."
                                        } else {
                                            "کانفیگ نامعتبر است: $error"
                                        }
                                    } catch (e: Exception) {
                                        status = e.message
                                            ?: "آزمایش کانفیگ ناموفق بود."
                                    }
                                }
                            },
                            enabled = selectedProfileId != null && !busy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("آزمایش کانفیگ با sing-box")
                        }

                        Text(
                            "این آزمایش فقط اعتبار کانفیگ را بررسی می‌کند و VPN را وصل نمی‌کند.",
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )

                        Text(
                            "پس از اتصال موتور واقعی، دکمه اتصال فعال می‌شود.",
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            item {
                Text(
                    "موتور ترجیحی",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        EngineChoice.AUTO,
                        EngineChoice.XRAY,
                        EngineChoice.SING_BOX
                    ).forEach { choice ->

                        FilterChip(
                            selected = engine == choice,
                            onClick = { engine = choice },
                            label = {
                                Text(
                                    when (choice) {
                                        EngineChoice.AUTO -> "خودکار"
                                        EngineChoice.XRAY -> "Xray"
                                        EngineChoice.SING_BOX -> "sing-box"
                                    }
                                )
                            }
                        )
                    }
                }

                Text(
                    "انتخاب موتور فعلاً فقط یک ترجیح است و اتصال واقعی را تغییر نمی‌دهد.",
                    color = Color.LightGray,
                    fontSize = 10.sp
                )
            }

            item {
                Text(
                    "افزودن کانفیگ",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    enabled = storageReady && !busy,
                    placeholder = {
                        Text("VLESS / VMess / Trojan / SS")
                    }
                )

                Button(
                    onClick = {
                        if (addProfiles(input, "Manual")) {
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() &&
                        storageReady && !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("افزودن پروفایل")
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        showSources = !showSources
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (showSources) "بستن منابع HTTPS"
                        else "نمایش منابع اشتراک HTTPS"
                    )
                }
            }

            if (showSources) {
                item {
                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = { sourceUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = storageReady && !busy,
                        placeholder = {
                            Text("https://example.com/subscription")
                        }
                    )

                    Button(
                        enabled = sourceUrl.trim()
                            .startsWith("https://", true) &&
                            storageReady && !busy,
                        onClick = {
                            val url = sourceUrl.trim()

                            scope.launch {
                                busy = true

                                try {
                                    status = "در حال دریافت اشتراک..."

                                    val result = repo.fetch(url)

                                    result.fold(
                                        onSuccess = { body ->
                                            addProfiles(
                                                body,
                                                "Subscription"
                                            )
                                        },
                                        onFailure = {
                                            status = "دریافت اشتراک ناموفق بود."
                                        }
                                    )
                                } catch (e: Exception) {
                                    status = e.message
                                        ?: "خطا در دریافت اشتراک."
                                } finally {
                                    busy = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (busy) "در حال دریافت..."
                            else "دریافت و افزودن اشتراک"
                        )
                    }
                }
            }

            item {
                Button(
                    enabled = !busy && storageReady,
                    onClick = {
                        scope.launch {
                            busy = true

                            var imported = 0
                            var failed = 0

                            try {
                                for ((index, url) in starterSources.withIndex()) {
                                    status =
                                        "بررسی منبع ${index + 1} از ${starterSources.size}"

                                    val result = repo.fetch(url)

                                    result.fold(
                                        onSuccess = { body ->
                                            val parsed =
                                                LinkParser.parseInput(
                                                    body,
                                                    "Starter source"
                                                )

                                            val known =
                                                profiles.map { it.uri }.toSet()

                                            val fresh =
                                                parsed.filterNot {
                                                    it.uri in known
                                                }

                                            if (fresh.isNotEmpty()) {
                                                if (persist(profiles + fresh)) {
                                                    imported += fresh.size
                                                } else {
                                                    failed++
                                                }
                                            }
                                        },
                                        onFailure = {
                                            failed++
                                        }
                                    )
                                }

                                status =
                                    "پایان بررسی: $imported پروفایل جدید، $failed خطا. سلامت سرورها هنوز آزمایش نشده است."

                            } catch (e: Exception) {
                                status = e.message
                                    ?: "خطا هنگام بررسی منابع."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (busy) "در حال بررسی منابع..."
                        else "دریافت ۹ منبع اولیه"
                    )
                }
            }

            item {
                Text(
                    "پروفایل‌های من",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Text(
                    "${visibleProfiles.size} نتیجه",
                    color = aqua,
                    fontSize = 12.sp
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("جست‌وجوی نام یا پروتکل")
                    }
                )
            }

            if (visibleProfiles.isEmpty()) {
                item {
                    Text(
                        "هنوز پروفایلی برای نمایش وجود ندارد.",
                        color = Color.LightGray,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            items(
                visibleProfiles,
                key = { it.id }
            ) { profile ->

                val selected =
                    selectedProfileId == profile.id

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected)
                            Color(0xFF1B3855)
                        else
                            card
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = {
                                selectedProfileId = profile.id
                            }
                        )

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                profile.safeLabel(),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                "${profile.protocol} • ${profile.source}",
                                color = aqua,
                                fontSize = 11.sp
                            )
                        }

                        TextButton(
                            enabled = storageReady && !busy,
                            onClick = {
                                val updated = profiles.filterNot {
                                    it.id == profile.id
                                }

                                if (persist(updated)) {
                                    if (selectedProfileId == profile.id) {
                                        selectedProfileId = null
                                    }
                                    status = "پروفایل حذف شد."
                                }
                            }
                        ) {
                            Text("حذف")
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))

                Text(
                    "ذخیره‌سازی رمزگذاری‌شده با Android Keystore",
                    color = Color(0xFF9BAAC0),
                    fontSize = 10.sp
                )

                Text(
                    "IMAN VPN • Development Build",
                    color = Color(0xFF65758D),
                    fontSize = 10.sp
                )
            }
        }
    }
}
