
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

    var profiles by remember {
        mutableStateOf(store.load())
    }

    var input by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var engine by remember { mutableStateOf(EngineChoice.AUTO) }

    var status by remember {
        mutableStateOf("موتور اتصال هنوز به نسخه عملیاتی متصل نشده است")
    }

    var busy by remember { mutableStateOf(false) }
    var sourceUrl by remember { mutableStateOf("") }
    var showSources by remember { mutableStateOf(false) }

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

    fun add(text: String, source: String) {
        val parsed = LinkParser.parseInput(text, source)

        if (parsed.isEmpty()) {
            status = "لینک معتبر پشتیبانی‌شده پیدا نشد"
            return
        }

        val known = profiles.map { it.uri }.toSet()
        val fresh = parsed.filterNot { it.uri in known }

        if (fresh.isEmpty()) {
            status = "همه کانفیگ‌ها قبلاً اضافه شده‌اند"
            return
        }

        val updated = profiles + fresh

        try {
            store.save(updated)
            profiles = updated
            status = "${fresh.size} کانفیگ جدید اضافه شد؛ ${parsed.size - fresh.size} مورد تکراری بود"
        } catch (_: Exception) {
            status = "ذخیره ناموفق بود؛ اطلاعات قبلی حفظ شد"
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = aqua,
            background = night,
            surface = card,
            onSurface = Color.White
        )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF14233D), night)
                    )
                )
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(24.dp))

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

            Spacer(Modifier.height(18.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = card),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .size(74.dp)
                            .background(Color(0xFF1A3550), CircleShape),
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
                        color = aqua,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        status,
                        color = Color(0xFFFFC979),
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            status = "اتصال غیرفعال است: موتور VPN هنوز یکپارچه نشده است."
                        },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("اتصال VPN — در انتظار موتور واقعی")
                    }

                    Text(
                        "اتصال تا زمان آماده‌شدن موتور واقعی غیرفعال است.",
                        color = Color.LightGray,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "موتور ترجیحی",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Spacer(Modifier.height(12.dp))

            Text(
                "افزودن کانفیگ یا اشتراک",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                placeholder = {
                    Text("VLESS / VMess / Trojan / SS یا متن اشتراک")
                }
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        add(input, "Manual")
                        input = ""
                    },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("افزودن لینک")
                }

                OutlinedButton(
                    onClick = { showSources = !showSources },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("منابع HTTPS")
                }
            }

            OutlinedButton(
                enabled = !busy,
                onClick = {
                    busy = true

                    scope.launch {
                        var imported = 0
                        var failed = 0
                        var currentProfiles = profiles

                        starterSources.forEachIndexed { index, url ->
                            status = "بررسی منبع ${index + 1} از ${starterSources.size}…"

                            val result = repo.fetch(url)

                            result.onSuccess { body ->
                                val parsed = LinkParser.parseInput(body, url)
                                val known = currentProfiles.map { it.uri }.toSet()
                                val fresh = parsed.filterNot { it.uri in known }

                                if (fresh.isNotEmpty()) {
                                    val updated = currentProfiles + fresh

                                    try {
                                        store.save(updated)
                                        currentProfiles = updated
                                        imported += fresh.size
                                        profiles = updated
                                    } catch (_: Exception) {
                                        failed++
                                    }
                                }
                            }.onFailure {
                                failed++
                            }
                        }

                        status = "بررسی تمام شد؛ $imported کانفیگ جدید، $failed خطا. سلامت سرورها هنوز تست نشده است."
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (busy) "در حال بررسی منابع…"
                    else "دریافت ۹ منبع اولیه"
                )
            }

            if (showSources) {
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("https://example.com/subscription")
                    }
                )

                Button(
                    enabled = sourceUrl.trim().startsWith("https://") && !busy,
                    onClick = {
                        busy = true
                        val url = sourceUrl.trim()

                        scope.launch {
                            val result = repo.fetch(url)

                            result.onSuccess {
                                add(it, url)
                            }.onFailure {
                                status = "دریافت اشتراک ناموفق بود"
                            }

                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (busy) "در حال دریافت…"
                        else "دریافت و افزودن اشتراک"
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "پروفایل‌ها",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${profiles.size}",
                    color = aqua
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text("جست‌وجوی نام، پروتکل یا منبع")
                }
            )

            val visibleProfiles = profiles.filter { profile ->
                val query = searchQuery.trim()

                query.isEmpty() ||
                    profile.safeLabel().contains(query, ignoreCase = true) ||
                    profile.protocol.contains(query, ignoreCase = true) ||
                    profile.source.contains(query, ignoreCase = true)
            }

            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(visibleProfiles, key = { it.id }) { profile ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = card
                        )
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    profile.safeLabel(),
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    "${profile.protocol} • ${profile.source.take(30)}",
                                    color = aqua,
                                    fontSize = 10.sp
                                )
                            }

                            TextButton(
                                onClick = {
                                    val updated = profiles.filterNot {
                                        it.id == profile.id
                                    }

                                    try {
                                        store.save(updated)
                                        profiles = updated
                                        status = "پروفایل حذف شد"
                                    } catch (_: Exception) {
                                        status = "حذف ذخیره نشد؛ اطلاعات قبلی حفظ شد"
                                    }
                                }
                            ) {
                                Text("حذف")
                            }
                        }
                    }
                }
            }

            Text(
                "پروفایل‌ها در حافظه خصوصی برنامه رمزگذاری می‌شوند.",
                color = Color(0xFF9BAAC0),
                fontSize = 10.sp
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}
