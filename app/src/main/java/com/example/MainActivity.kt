package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TgPrimary
import com.example.ui.theme.TgSuccess
import com.example.ui.theme.TgOnSurfaceVariantDark
import com.example.ui.theme.TgBackgroundDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen() {
    val viewModel: BotViewModel = viewModel()
    val context = LocalContext.current

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val allBots by viewModel.allBots.collectAsStateWithLifecycle()
    val runningBotIds by viewModel.runningBotIds.collectAsStateWithLifecycle()
    val selectedBotId by viewModel.selectedBotId.collectAsStateWithLifecycle()
    val selectedBot by viewModel.selectedBot.collectAsStateWithLifecycle()

    val botButtons by viewModel.botButtons.collectAsStateWithLifecycle()
    val botChannels by viewModel.botChannels.collectAsStateWithLifecycle()
    val botUsers by viewModel.botUsers.collectAsStateWithLifecycle()
    val botLogs by viewModel.botLogs.collectAsStateWithLifecycle()
    val userSearchQuery by viewModel.userSearchQuery.collectAsStateWithLifecycle()

    val addBotLoading by viewModel.addBotLoading.collectAsStateWithLifecycle()
    val addBotError by viewModel.addBotError.collectAsStateWithLifecycle()

    val aiGenLoading by viewModel.aiGenerationLoading.collectAsStateWithLifecycle()
    val aiGenError by viewModel.aiGenerationError.collectAsStateWithLifecycle()

    // Dialog state
    var showAddBotDialog by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavigationItem(
                        selected = currentTab == Tab.DASHBOARD && selectedBotId == null,
                        icon = Icons.Outlined.Dashboard,
                        label = "Asosiy",
                        onClick = {
                            viewModel.selectBot(null)
                            viewModel.selectTab(Tab.DASHBOARD)
                        },
                        testTag = "nav_dashboard"
                    )
                    NavigationItem(
                        selected = currentTab == Tab.MY_BOTS || selectedBotId != null,
                        icon = Icons.Outlined.SmartToy,
                        label = "Botlarim",
                        onClick = { viewModel.selectTab(Tab.MY_BOTS) },
                        testTag = "nav_bots"
                    )
                    NavigationItem(
                        selected = currentTab == Tab.AI_CREATOR,
                        icon = Icons.Outlined.AutoAwesome,
                        label = "AI Creator",
                        onClick = { viewModel.selectTab(Tab.AI_CREATOR) },
                        testTag = "nav_ai_creator"
                    )
                    NavigationItem(
                        selected = currentTab == Tab.STATISTICS && selectedBotId == null,
                        icon = Icons.Outlined.Analytics,
                        label = "Statistika",
                        onClick = {
                            viewModel.selectBot(null)
                            viewModel.selectTab(Tab.STATISTICS)
                        },
                        testTag = "nav_statistics"
                    )
                    NavigationItem(
                        selected = currentTab == Tab.SETTINGS,
                        icon = Icons.Outlined.Settings,
                        label = "Sozlamalar",
                        onClick = { viewModel.selectTab(Tab.SETTINGS) },
                        testTag = "nav_settings"
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main views navigation container
            AnimatedContent(
                targetState = if (selectedBotId != null) "bot_details" else currentTab.name,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "tab_fade"
            ) { target ->
                when (target) {
                    "DASHBOARD" -> DashboardScreen(
                        allBots = allBots,
                        runningBotIds = runningBotIds,
                        onAddBotClick = { showAddBotDialog = true },
                        onBotClick = { viewModel.selectBot(it.id) },
                        onToggleActive = { viewModel.toggleBotActive(it) }
                    )
                    "MY_BOTS" -> MyBotsScreen(
                        allBots = allBots,
                        runningBotIds = runningBotIds,
                        onAddBotClick = { showAddBotDialog = true },
                        onBotClick = { viewModel.selectBot(it.id) },
                        onToggleActive = { viewModel.toggleBotActive(it) }
                    )
                    "AI_CREATOR" -> AiCreatorScreen(
                        allBots = allBots,
                        selectedBot = selectedBot,
                        aiGenLoading = aiGenLoading,
                        aiGenError = aiGenError,
                        onSelectBot = { viewModel.selectBot(it) },
                        onGenerate = { botId, prompt ->
                            viewModel.runAiBotCreator(botId, prompt) { success ->
                                if (success) {
                                    Toast.makeText(context, "AI orqali bot muvaffaqiyatli sozlandi!", Toast.LENGTH_SHORT).show()
                                    viewModel.selectTab(Tab.MY_BOTS)
                                } else {
                                    Toast.makeText(context, "Xatolik: AI javobida xato yuz berdi.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                    "STATISTICS" -> StatisticsScreen(
                        allBots = allBots
                    )
                    "SETTINGS" -> SettingsScreen(
                        onCreateDemo = {
                            viewModel.createDemoBot()
                            Toast.makeText(context, "Musiqiy namoyish boti qo'shildi!", Toast.LENGTH_SHORT).show()
                        }
                    )
                    "bot_details" -> BotDetailsScreen(
                        bot = selectedBot,
                        buttons = botButtons,
                        channels = botChannels,
                        users = botUsers,
                        logs = botLogs,
                        searchQuery = userSearchQuery,
                        aiGenLoading = aiGenLoading,
                        onSearchQueryChange = { viewModel.setUserSearchQuery(it) },
                        onAddButton = { text, type, action -> viewModel.addButton(text, type, action) },
                        onDeleteButton = { viewModel.deleteButton(it) },
                        onAddChannel = { username, name -> viewModel.addChannel(username, name) },
                        onDeleteChannel = { viewModel.deleteChannel(it) },
                        onToggleActive = { selectedBot?.let { viewModel.toggleBotActive(it) } },
                        onRunAi = { prompt ->
                            selectedBot?.let {
                                viewModel.runAiBotCreator(it.id, prompt) { success ->
                                    if (success) {
                                        Toast.makeText(context, "AI tugmalarni o'zgartirdi!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        onDeleteBot = {
                            selectedBot?.let {
                                viewModel.deleteBot(it.id)
                                Toast.makeText(context, "Bot o'chirildi", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onBack = { viewModel.selectBot(null) }
                    )
                }
            }

            // --- Connect Telegram Bot Dialog ---
            if (showAddBotDialog) {
                AlertDialog(
                    onDismissRequest = {
                        if (!addBotLoading) {
                            showAddBotDialog = false
                            tokenInput = ""
                        }
                    },
                    title = {
                        Text(
                            text = "Telegram Bot Ulash",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    },
                    text = {
                        Column {
                            Text(
                                text = "Bot tokeningizni kiriting (BotFather orqali olingan):",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TgOnSurfaceVariantDark,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            OutlinedTextField(
                                value = tokenInput,
                                onValueChange = { tokenInput = it },
                                label = { Text("Bot Token") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bot_token_input"),
                                singleLine = true,
                                isError = addBotError != null,
                                placeholder = { Text("e.g. 123456:ABC-DEF...") }
                            )
                            if (addBotError != null) {
                                Text(
                                    text = when (addBotError) {
                                        "token_invalid" -> "Token noto'g'ri! BotFather dan to'g'ri token oling."
                                        "token_empty" -> "Token kiritish shart!"
                                        else -> "Xatolik: Ulanib bo'lmadi. Internetni tekshiring."
                                    },
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.connectBot(tokenInput) { success ->
                                    if (success) {
                                        showAddBotDialog = false
                                        tokenInput = ""
                                        Toast.makeText(context, "Bot muvaffaqiyatli ulandi va ishga tushirildi! 🎉", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !addBotLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                            modifier = Modifier.testTag("bot_token_submit_btn")
                        ) {
                            if (addBotLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Ulash")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showAddBotDialog = false
                                tokenInput = ""
                            },
                            enabled = !addBotLoading
                        ) {
                            Text("Bekor qilish")
                        }
                    }
                )
            }
        }
    }
}

// ----------------------------------------------------
// 1. DASHBOARD SCREEN
// ----------------------------------------------------
@Composable
fun DashboardScreen(
    allBots: List<BotEntity>,
    runningBotIds: Set<Int>,
    onAddBotClick: () -> Unit,
    onBotClick: (BotEntity) -> Unit,
    onToggleActive: (BotEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Bot Builder",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "Cloud Engine Active",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TgPrimary
                    )
                }
                IconButton(
                    onClick = onAddBotClick,
                    modifier = Modifier
                        .size(40.dp)
                        .background(TgPrimary.copy(alpha = 0.18f), CircleShape)
                        .border(1.dp, TgPrimary.copy(alpha = 0.35f), CircleShape)
                        .testTag("dashboard_add_bot_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add, 
                        contentDescription = "Add Bot", 
                        tint = TgPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Jami Botlar",
                    value = "${allBots.size}",
                    icon = Icons.Default.SmartToy,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Faol Botlar",
                    value = "${allBots.count { it.isActive }}",
                    icon = Icons.Default.Power,
                    iconColor = TgSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Jami Userlar",
                    value = "${allBots.sumOf { it.totalUsers }}",
                    icon = Icons.Default.PeopleOutline,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                title = "Botlar Ro'yxati",
                trailing = {
                    TextButton(onClick = onAddBotClick) {
                        Text("Yangi Qo'shish")
                    }
                }
            )
        }

        if (allBots.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudQueue,
                            contentDescription = null,
                            tint = TgOnSurfaceVariantDark,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Hozircha hech qanday bot yo'q",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Birinchi botni ishga tushirish uchun pastdagi yoki burchakdagi tugmani bosing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TgOnSurfaceVariantDark,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onAddBotClick,
                            colors = ButtonDefaults.buttonColors(containerColor = TgPrimary)
                        ) {
                            Text("Bot Ulash 🔌")
                        }
                    }
                }
            }
        } else {
            items(allBots) { bot ->
                BotItemCard(
                    bot = bot,
                    isPolling = runningBotIds.contains(bot.id),
                    onClick = { onBotClick(bot) },
                    onToggleActive = { onToggleActive(bot) }
                )
            }
        }
    }
}

// ----------------------------------------------------
// 2. MY BOTS SCREEN (ROBUST FILTERABLE LIST)
// ----------------------------------------------------
@Composable
fun MyBotsScreen(
    allBots: List<BotEntity>,
    runningBotIds: Set<Int>,
    onAddBotClick: () -> Unit,
    onBotClick: (BotEntity) -> Unit,
    onToggleActive: (BotEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Botlarim",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White
                )
                Text(
                    text = "Yaratilgan faol telegram botlaringiz",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TgOnSurfaceVariantDark
                )
            }

            IconButton(
                onClick = onAddBotClick,
                modifier = Modifier
                    .size(40.dp)
                    .background(TgPrimary.copy(alpha = 0.18f), CircleShape)
                    .border(1.dp, TgPrimary.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = TgPrimary, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (allBots.isEmpty()) {
            EmptyStateView(
                title = "Hech qanday bot ulanmagan",
                description = "Yaratilgan botlarni tahrirlash, tugmalar qo'shish va majburiy obuna o'rnatish uchun avval bot father tokenini kiriting.",
                icon = Icons.Default.SmartToy,
                actionButton = {
                    Button(onClick = onAddBotClick, colors = ButtonDefaults.buttonColors(containerColor = TgPrimary)) {
                        Text("Bot Token Kiritish")
                    }
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(allBots) { bot ->
                    BotItemCard(
                        bot = bot,
                        isPolling = runningBotIds.contains(bot.id),
                        onClick = { onBotClick(bot) },
                        onToggleActive = { onToggleActive(bot) }
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. AI BOT CREATOR SCREEN
// ----------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCreatorScreen(
    allBots: List<BotEntity>,
    selectedBot: BotEntity?,
    aiGenLoading: Boolean,
    aiGenError: String?,
    onSelectBot: (Int) -> Unit,
    onGenerate: (Int, String) -> Unit
) {
    var promptInput by remember { mutableStateOf("") }
    var expandedDropdown by remember { mutableStateOf(false) }

    val presets = listOf(
        "Musiqa qidiruvchi shazam bot yarat",
        "Video Downloader (Youtube, TikTok, Insta) bot yarat",
        "Kino va seriallar tarjima qiluvchi bot",
        "O'quv markazi ma'lumotlar boti"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "AI Bot Creator",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Sun'iy intellekt yordamida botingiz menyusi va tugmalarini soniyada yarating!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TgOnSurfaceVariantDark
                )
            }
        }

        if (allBots.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Botlar mavjud emas!",
                    description = "AI orqali bot strukturasini yaratish uchun avval bitta bot ulanishi kerak.",
                    icon = Icons.Default.SmartToy
                )
            }
            return@LazyColumn
        }

        // Dropdown selection for which bot to update with AI
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Qaysi botni AI orqali sozlamoqchisiz?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { expandedDropdown = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedBot?.let { "${it.name} (${it.username})" } ?: "Botni tanlang..."
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false }
                        ) {
                            allBots.forEach { bot ->
                                DropdownMenuItem(
                                    text = { Text("${bot.name} (${bot.username})") },
                                    onClick = {
                                        onSelectBot(bot.id)
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    TgPrimary.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF1E1B4B).copy(alpha = 0.6f), // indigo-950
                                    Color(0xFF0F172A).copy(alpha = 0.8f)  // slate-900
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TgPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "AI Smart Creator",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("ai_prompt_input"),
                        placeholder = { Text("Qanday bot yaratmoqchisiz (Masalan: video yuklovchi...)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = TgPrimary,
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0xFF0F172A).copy(alpha = 0.8f),
                            unfocusedContainerColor = Color(0xFF0F172A).copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 4
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Tayyor namunalardan tanlang:",
                        fontSize = 11.sp,
                        color = TgOnSurfaceVariantDark.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        presets.forEach { text ->
                            SuggestionChip(
                                onClick = { promptInput = text },
                                label = { Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            selectedBot?.let { onGenerate(it.id, promptInput) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                        enabled = selectedBot != null && promptInput.isNotBlank() && !aiGenLoading,
                        shape = RoundedCornerShape(14.dp), // rounded-2xl
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_generate_btn")
                    ) {
                        if (aiGenLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI o'ylamoqda...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Avtomatik sozlash", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 4. STATISTICS SCREEN
// ----------------------------------------------------
@Composable
fun StatisticsScreen(
    allBots: List<BotEntity>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Statistika",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Birlashgan analitika paneli",
                    style = MaterialTheme.typography.bodySmall,
                    color = TgOnSurfaceVariantDark
                )
            }
        }

        if (allBots.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Ma'lumotlar mavjud emas",
                    description = "Statistikalarni ko'rish uchun avval bot qo'shing va foydalanuvchilar obuna bo'lishishini boshlashini kuting.",
                    icon = Icons.Default.Analytics
                )
            }
            return@LazyColumn
        }

        // Summary cards
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricCard(
                    title = "Obunachilar",
                    value = "${allBots.sumOf { it.totalUsers }}",
                    icon = Icons.Default.PeopleOutline,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Kunlik faoliyat",
                    value = "${allBots.sumOf { it.dailyUsers }}",
                    icon = Icons.Default.TrendingUp,
                    iconColor = TgSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "Botlar bo'yicha taqsimot",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(allBots) { bot ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bot.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(TgPrimary.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Total: ${bot.totalUsers}",
                                fontSize = 11.sp,
                                color = TgPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.2f))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Kunlik faol", fontSize = 11.sp, color = TgOnSurfaceVariantDark)
                            Text("${bot.dailyUsers} users", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Oylik faol (Active)", fontSize = 11.sp, color = TgOnSurfaceVariantDark)
                            Text("${bot.activeUsers} users", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column {
                            Text("Ishlash holati", fontSize = 11.sp, color = TgOnSurfaceVariantDark)
                            Text(
                                text = if (bot.isActive) "Running ✅" else "Stopped ⚠️",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (bot.isActive) TgSuccess else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 5. SETTINGS SCREEN
// ----------------------------------------------------
@Composable
fun SettingsScreen(
    onCreateDemo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Sozlamalar",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Ilovani va tizimlarni boshqarish",
                style = MaterialTheme.typography.bodySmall,
                color = TgOnSurfaceVariantDark
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Sinov rejimi (Demo Mode)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Agar bot tokeningiz bo'lmasa yoki real telegram API ololmayotgan bo'lsangiz, ushbu tugma orqali tayyor namuna va simulated interaktiv musiqiy shazam botini ilovaga qo'shishingiz mumkin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TgOnSurfaceVariantDark
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCreateDemo,
                    colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Namuna Musiqa Botni Qo'shish ⭐")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "Ilova Haqida",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Telegram Bot Builder - Bu sizga real ishlaydigan telegram botlarni kod yozmasdan, mobil telefonda chiroyli visual tugmalar, majburiy obuna joriy etish orqali boshqarish tizimini beradi. Gemini AI esa matn orqali botni birda sozlashi mumkin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TgOnSurfaceVariantDark
                )
            }
        }
    }
}

// ----------------------------------------------------
// 6. BOT DETAILS SCREEN (BIG CORE EDITOR VIEW)
// ----------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotDetailsScreen(
    bot: BotEntity?,
    buttons: List<BotButtonEntity>,
    channels: List<ChannelEntity>,
    users: List<BotUserEntity>,
    logs: List<BotLogEntity>,
    searchQuery: String,
    aiGenLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onAddButton: (String, String, String) -> Unit,
    onDeleteButton: (Int) -> Unit,
    onAddChannel: (String, String) -> Unit,
    onDeleteChannel: (Int) -> Unit,
    onToggleActive: () -> Unit,
    onRunAi: (String) -> Unit,
    onDeleteBot: () -> Unit,
    onBack: () -> Unit
) {
    if (bot == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Bot topilmadi.")
        }
        return
    }

    var detailsTab by remember { mutableStateOf(0) } // 0: Buttons, 1: Channels, 2: Users, 3: Logs

    // Dialog sheets for additions
    var showBtnDialog by remember { mutableStateOf(false) }
    var btnText by remember { mutableStateOf("") }
    var btnType by remember { mutableStateOf("Reply") }
    var btnValue by remember { mutableStateOf("") }

    var showChDialog by remember { mutableStateOf(false) }
    var chUsername by remember { mutableStateOf("") }
    var chName by remember { mutableStateOf("") }

    var showPromptInBotDialog by remember { mutableStateOf(false) }
    var localPromptInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // App header with Back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("bot_details_back_btn")
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Orqaga")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bot.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bot.username,
                    fontSize = 12.sp,
                    color = TgOnSurfaceVariantDark,
                    maxLines = 1
                )
            }
            
            // Delete Bot button
            IconButton(
                onClick = onDeleteBot,
                modifier = Modifier.testTag("delete_bot_btn")
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Botni o'chirish", tint = MaterialTheme.colorScheme.error)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bot general control and AI fast generator callout
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (bot.isActive) TgSuccess else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (bot.isActive) "Bot Polling Faol" else "Bot To'xtatilgan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Row {
                    Button(
                        onClick = { showPromptInBotDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp).padding(horizontal = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI", fontSize = 11.sp)
                    }

                    Button(
                        onClick = onToggleActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (bot.isActive) MaterialTheme.colorScheme.error else TgSuccess
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp).padding(horizontal = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(if (bot.isActive) "To'xtatish" else "Yoqish", fontSize = 11.sp, color = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dynamic metrics panel for this particular bot
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Jami userlar", fontSize = 10.sp, color = TgOnSurfaceVariantDark)
                    Text("${bot.totalUsers}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Faol", fontSize = 10.sp, color = TgOnSurfaceVariantDark)
                    Text("${bot.activeUsers}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(1f)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Bugun", fontSize = 10.sp, color = TgOnSurfaceVariantDark)
                    Text("${bot.dailyUsers}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Editor sub tabs
        TabRow(
            selectedTabIndex = detailsTab,
            containerColor = Color.Transparent,
            divider = {}
        ) {
            Tab(selected = detailsTab == 0, onClick = { detailsTab = 0 }) {
                Text("Tugmalar", fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = detailsTab == 1, onClick = { detailsTab = 1 }) {
                Text("Majburiy Obuna", fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = detailsTab == 2, onClick = { detailsTab = 2 }) {
                Text("Userlar", fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = detailsTab == 3, onClick = { detailsTab = 3 }) {
                Text("Logs", fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Detail pages switcher
        Box(modifier = Modifier.weight(1f)) {
            when (detailsTab) {
                0 -> {
                    // --- BUTTONS SYSTEM ---
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Tugmalar Ro'rqati", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Button(
                                onClick = { showBtnDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("add_button_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tugma Qo'shish", fontSize = 11.sp)
                            }
                        }

                        if (buttons.isEmpty()) {
                            EmptyStateView(
                                title = "Tugmalar mavjud emas!",
                                description = "Tugmalar yaratilsa, ular Start bosilganda Telegram menyusi sifatida ko'rinadi. O'zingiz yoki sun'iy intellekt orqali qo'shing.",
                                icon = Icons.Default.BorderOuter
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                items(buttons) { button ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = button.buttonText,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { onDeleteButton(button.id) },
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .testTag("delete_button_${button.id}")
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Action: ${button.buttonType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TgPrimary
                                            )
                                            Text(
                                                text = button.actionValue,
                                                fontSize = 11.sp,
                                                color = TgOnSurfaceVariantDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // --- FORCE SUBSCRIPTION ---
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hamkor Kanallar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Button(
                                onClick = { showChDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("add_channel_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Kanal Qo'shish", fontSize = 11.sp)
                            }
                        }

                        if (channels.isEmpty()) {
                            EmptyStateView(
                                title = "Hamkorlik kanallari qo'shilmagan",
                                description = "Majburiy a'zolik o'rnating. User botdan foydalanishdan avval shu kanallarni a'zo bo'lishga majbur etiladi.",
                                icon = Icons.Default.Campaign
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                items(channels) { channel ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(channel.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(channel.channelUsername, fontSize = 12.sp, color = TgPrimary)
                                            }
                                            IconButton(
                                                onClick = { onDeleteChannel(channel.id) },
                                                modifier = Modifier.testTag("delete_channel_${channel.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // --- USER LIST SYSTEM ---
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("user_search_input"),
                            placeholder = { Text("Foydalanuvchilarni izlash...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true
                        )

                        if (users.isEmpty()) {
                            EmptyStateView(
                                title = "Foydalanuvchilar mavjud emas",
                                description = "Botni ishga tushirgan foydalanuvchilar bu yerda ismlari va Telegram IDlari bilan taqdim etiladi.",
                                icon = Icons.Default.PeopleOutline
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(users) { usr ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(TgPrimary.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (usr.firstName ?: "U").take(1).uppercase(),
                                                    fontWeight = FontWeight.Bold,
                                                    color = TgPrimary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(usr.firstName ?: "No name", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(
                                                    text = usr.username?.let { "@$it" } ?: "Telegram ID: ${usr.telegramId}",
                                                    fontSize = 11.sp,
                                                    color = TgOnSurfaceVariantDark
                                                )
                                                val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                                                Text(
                                                    text = "Qatnashgan: ${dateFormat.format(Date(usr.firstJoinTime))}",
                                                    fontSize = 10.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // --- LIVE POLL LOGS STREAM ---
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Jonli Polling Faoliyat jurnali (Logs)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        
                        if (logs.isEmpty()) {
                            EmptyStateView(
                                title = "Tarix bo'sh",
                                description = "Telegramdagi foydalanuvchilar har qanday buyruq kiritsa, real jurnallar bu yerda jonli chiqadi.",
                                icon = Icons.Default.LiveTv
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                items(logs) { log ->
                                    LogItemView(log)
                                    Divider(color = Color.Gray.copy(alpha = 0.1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal popup to configure buttons and actions
    if (showBtnDialog) {
        AlertDialog(
            onDismissRequest = { showBtnDialog = false },
            title = { Text("Tugma Qo'shish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = btnText,
                        onValueChange = { btnText = it },
                        label = { Text("Tugma nomi (Masalan: 📁 Playlist, ℹ️ Yordam)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_btn_text"),
                        singleLine = true
                    )

                    // Type Selector Buttons
                    Column {
                        Text("Tugma turi:", fontSize = 11.sp, color = TgOnSurfaceVariantDark)
                        listOf("Reply", "URL", "Inline").forEach { type ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { btnType = type }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(selected = btnType == type, onClick = { btnType = type })
                                Text(
                                    text = when (type) {
                                        "Reply" -> "Reply Keyboard (Mobil ekranda pastda chiqadigan menyu)"
                                        "URL" -> "Inilne havola (URL manzilga havola qiluvchi inline)"
                                        else -> "Inline callback tugma (Maxsus xabar yuboruvchi)"
                                    },
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = btnValue,
                        onValueChange = { btnValue = it },
                        label = {
                            Text(
                                when (btnType) {
                                    "URL" -> "Havola URL manzili (Masalan: https://t.me/...)"
                                    else -> "Bosilganda bot yuboradigan javob matni"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_btn_action_val"),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (btnText.isNotBlank()) {
                            onAddButton(btnText, btnType, btnValue)
                            showBtnDialog = false
                            btnText = ""
                            btnValue = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                    modifier = Modifier.testTag("add_btn_confirm")
                ) {
                    Text("Qo'shish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBtnDialog = false }) { Text("Bekor qilish") }
            }
        )
    }

    // Modal popup to configure channels obuna
    if (showChDialog) {
        AlertDialog(
            onDismissRequest = { showChDialog = false },
            title = { Text("Majburiy Obuna Kanalini Qo'shish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Eslatma: Bot muloqot boshlashda a'zolar obunasini tekshirishi uchun, shu bot kanalga Administrator qilib tayinlangan bo'lishi kerak!",
                        color = TgPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = chUsername,
                        onValueChange = { chUsername = it },
                        label = { Text("Kanal username (Masalan: @shazam_musiqa)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_channel_user"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = chName,
                        onValueChange = { chName = it },
                        label = { Text("Kanal nomi (Masalan: Shazam Music)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_channel_name"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (chUsername.isNotBlank()) {
                            onAddChannel(chUsername, chName)
                            showChDialog = false
                            chUsername = ""
                            chName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                    modifier = Modifier.testTag("add_channel_confirm")
                ) {
                    Text("Qo'shish")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChDialog = false }) { Text("Bekor qilish") }
            }
        )
    }

    // Fast Prompt Editor inside Bot
    if (showPromptInBotDialog) {
        AlertDialog(
            onDismissRequest = { showPromptInBotDialog = false },
            title = { Text("Gemini AI orqali bot sozlash") },
            text = {
                Column {
                    Text(
                        text = "Promptingiz asosida ushbu bot tugmalari, homiy kanallari, avtomatik reply menyulari Gemini AI tomonidan darhol o'rnatiladi.",
                        fontSize = 12.sp,
                        color = TgOnSurfaceVariantDark,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = localPromptInput,
                        onValueChange = { localPromptInput = it },
                        placeholder = { Text("kino bot yarat, homiy kanali @uz_kino bo'lsin...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (localPromptInput.isNotBlank()) {
                            onRunAi(localPromptInput)
                            showPromptInBotDialog = false
                            localPromptInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TgPrimary),
                    enabled = !aiGenLoading
                ) {
                    if (aiGenLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                    } else {
                        Text("Avtomatlashtirish ✨")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPromptInBotDialog = false }) { Text("Bekor qilish") }
            }
        )
    }
}
