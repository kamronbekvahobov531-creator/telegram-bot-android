package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.TelegramRetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BotViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "BotViewModel"

    init {
        // Initialize the Bot Manager database poller core
        BotManager.init(application)
    }

    private val botDao = BotManager.getDatabase().botDao()

    // Screen State / Tab Management
    private val _currentTab = MutableStateFlow(Tab.DASHBOARD)
    val currentTab = _currentTab.asStateFlow()

    // Selected Bot ID for edit/stats views
    private val _selectedBotId = MutableStateFlow<Int?>(null)
    val selectedBotId = _selectedBotId.asStateFlow()

    // Stream list of all bots
    val allBots: StateFlow<List<BotEntity>> = botDao.getAllBotsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stream list of polling bot IDs from manager
    val runningBotIds = BotManager.runningBotIds

    // State for selected bot details
    val selectedBot: StateFlow<BotEntity?> = _selectedBotId
        .flatMapLatest { id ->
            if (id != null) botDao.getBotByIdFlow(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Stream bot buttons
    val botButtons: StateFlow<List<BotButtonEntity>> = _selectedBotId
        .flatMapLatest { id ->
            if (id != null) botDao.getBotButtonsFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stream bot channels
    val botChannels: StateFlow<List<ChannelEntity>> = _selectedBotId
        .flatMapLatest { id ->
            if (id != null) botDao.getChannelsFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query for bot users
    private val _userSearchQuery = MutableStateFlow("")
    val userSearchQuery = _userSearchQuery.asStateFlow()

    // Stream bot users
    val botUsers: StateFlow<List<BotUserEntity>> = combine(_selectedBotId, _userSearchQuery) { id, query ->
        Pair(id, query)
    }.flatMapLatest { (id, query) ->
        if (id == null) {
            flowOf(emptyList())
        } else if (query.isBlank()) {
            botDao.getBotUsersFlow(id)
        } else {
            botDao.searchBotUsersFlow(id, "%$query%")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stream recent interaction logs
    val botLogs: StateFlow<List<BotLogEntity>> = _selectedBotId
        .flatMapLatest { id ->
            if (id != null) botDao.getRecentLogsFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI Operation states (Add bot loading, errors)
    private val _addBotError = MutableStateFlow<String?>(null)
    val addBotError = _addBotError.asStateFlow()

    private val _addBotLoading = MutableStateFlow(false)
    val addBotLoading = _addBotLoading.asStateFlow()

    private val _aiGenerationLoading = MutableStateFlow(false)
    val aiGenerationLoading = _aiGenerationLoading.asStateFlow()

    private val _aiGenerationError = MutableStateFlow<String?>(null)
    val aiGenerationError = _aiGenerationError.asStateFlow()

    fun selectTab(tab: Tab) {
        _currentTab.value = tab
    }

    fun selectBot(botId: Int?) {
        _selectedBotId.value = botId
        _userSearchQuery.value = "" // clear search
    }

    fun setUserSearchQuery(query: String) {
        _userSearchQuery.value = query
    }

    // Connect and validate Telegram Bot Token
    fun connectBot(token: String, onCompletion: (Boolean) -> Unit) {
        val trimmedToken = token.trim()
        if (trimmedToken.isBlank()) {
            _addBotError.value = "token_empty"
            onCompletion(false)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _addBotLoading.value = true
            _addBotError.value = null

            try {
                // Call Telegram getMe
                val response = TelegramRetrofitClient.service.getMe(trimmedToken)
                if (response.ok && response.result != null) {
                    val user = response.result
                    val botEntity = BotEntity(
                        token = trimmedToken,
                        username = "@${user.username ?: "bot"}",
                        name = user.firstName,
                        avatarUrl = null, // placeholder
                        isActive = true
                    )

                    // Insert or overwrite bot
                    val existing = botDao.getBotByToken(trimmedToken)
                    val id = if (existing != null) {
                        botDao.updateBot(botEntity.copy(id = existing.id))
                        existing.id
                    } else {
                        botDao.insertBot(botEntity).toInt()
                    }

                    // Start polling immediately via manager
                    BotManager.startBotPoller(id)

                    withContext(Dispatchers.Main) {
                        _addBotLoading.value = false
                        _addBotError.value = null
                        selectBot(id)
                        onCompletion(true)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        _addBotLoading.value = false
                        _addBotError.value = "token_invalid"
                        onCompletion(false)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect bot: ${e.message}")
                withContext(Dispatchers.Main) {
                    _addBotLoading.value = false
                    _addBotError.value = e.message ?: "network_error"
                    onCompletion(false)
                }
            }
        }
    }

    // Toggle bot active state on off
    fun toggleBotActive(bot: BotEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = bot.copy(isActive = !bot.isActive)
            botDao.updateBot(updated)

            if (updated.isActive) {
                BotManager.startBotPoller(updated.id)
            } else {
                BotManager.stopBotPoller(updated.id)
            }
        }
    }

    // Create a demo mockup bot with valid structures for user presentation in case of no token
    fun createDemoBot() {
        viewModelScope.launch(Dispatchers.IO) {
            val demoToken = "123456789:AAFDemoTokenMockupForPresentation"
            val demoUser = BotEntity(
                token = demoToken,
                username = "@shazam_musiqa_bot",
                name = "🎵 Musiqa Izlovchi Real Bot",
                avatarUrl = null,
                isActive = false, // starts off for demo
                totalUsers = 1420,
                activeUsers = 852,
                dailyUsers = 124
            )

            val id = botDao.insertBot(demoUser).toInt()

            // Pre-add custom demo buttons
            botDao.insertButton(BotButtonEntity(botId = id, buttonText = "🎵 Musiqa qidirish", buttonType = "Reply", actionValue = "Musiqa qidirish uchun qo'shiq yoki xonanda nomini yozib yuboring! 👇", row = 0))
            botDao.insertButton(BotButtonEntity(botId = id, buttonText = "🔥 Trend music", buttonType = "Reply", actionValue = "Siz uchun bugungi eng trend qo'shiqlar toplami: \nGulinur - Yuragim, Benom - Eslamaysan.", row = 0))
            botDao.insertButton(BotButtonEntity(botId = id, buttonText = "📁 Playlistlar", buttonType = "Reply", actionValue = "Playlistlaringiz: \n- Milliy Xitlar 🇺🇿\n- Jahon Pop taronalari 🎵\n- Mashina uchun maxsus bolar 🍿", row = 1))
            botDao.insertButton(BotButtonEntity(botId = id, buttonText = "🌐 Bizning Sayt", buttonType = "URL", actionValue = "https://example.com/music", row = 2))

            // Pre-add forced channels
            botDao.insertChannel(ChannelEntity(botId = id, channelUsername = "@shazam_musiqa", name = "🎵 Shazam Music Homiy"))
            botDao.insertChannel(ChannelEntity(botId = id, channelUsername = "@kino_films_uz", name = "🍿 Kino Olami Homiy"))

            // Pre-add sample users for beautiful demo statistics
            botDao.insertBotUser(BotUserEntity(botId = id, telegramId = 987654321, username = "anvar_01", firstName = "Anvarbek", firstJoinTime = System.currentTimeMillis() - 86400000))
            botDao.insertBotUser(BotUserEntity(botId = id, telegramId = 246813579, username = "sarvinoz_sweet", firstName = "Sarvinoz", firstJoinTime = System.currentTimeMillis() - 172800000))
            botDao.insertBotUser(BotUserEntity(botId = id, telegramId = 135792468, username = "shohruh_coder", firstName = "Shohruh", firstJoinTime = System.currentTimeMillis() - 259200000))

            // Pre-add interaction logs
            botDao.insertLog(BotLogEntity(botId = id, telegramId = 987654321, username = "anvar_01", actionType = "START", detail = "/start", timestamp = System.currentTimeMillis() - 1200000))
            botDao.insertLog(BotLogEntity(botId = id, telegramId = 987654321, username = "anvar_01", actionType = "BUTTON_CLICK", detail = "🎵 Musiqa qidirish", timestamp = System.currentTimeMillis() - 1100000))
            botDao.insertLog(BotLogEntity(botId = id, telegramId = 246813579, username = "sarvinoz_sweet", actionType = "START", detail = "/start", timestamp = System.currentTimeMillis() - 3600000))

            withContext(Dispatchers.Main) {
                selectBot(id)
                selectTab(Tab.MY_BOTS)
            }
        }
    }

    // Delete bot of ID
    fun deleteBot(botId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            // Stop polling
            BotManager.stopBotPoller(botId)
            // Clean DB items
            botDao.deleteBotById(botId)
            botDao.deleteButtonsForBot(botId)
            // Clear selections if deleted bot is currently selected
            if (_selectedBotId.value == botId) {
                _selectedBotId.value = null
            }
        }
    }

    // Add button to selected bot
    fun addButton(text: String, type: String, value: String) {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            botDao.insertButton(
                BotButtonEntity(
                    botId = botId,
                    buttonText = text.trim(),
                    buttonType = type,
                    actionValue = value.trim()
                )
            )
        }
    }

    // Delete button
    fun deleteButton(buttonId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            botDao.deleteButtonById(buttonId)
        }
    }

    // Add channel to selected bot for force subscribe
    fun addChannel(channelUsername: String, name: String) {
        val botId = _selectedBotId.value ?: return
        val normalizedUsername = if (channelUsername.startsWith("@")) channelUsername.trim() else "@${channelUsername.trim()}"
        viewModelScope.launch(Dispatchers.IO) {
            botDao.insertChannel(
                ChannelEntity(
                    botId = botId,
                    channelUsername = normalizedUsername,
                    name = name.trim().ifBlank { normalizedUsername }
                )
            )
        }
    }

    // Delete channel
    fun deleteChannel(channelId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            botDao.deleteChannelById(channelId)
        }
    }

    // AI automatic bot creation system
    fun runAiBotCreator(botId: Int, prompt: String, onCompletion: (Boolean) -> Unit) {
        if (prompt.isBlank()) {
            _aiGenerationError.value = "prompt_empty"
            onCompletion(false)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _aiGenerationLoading.value = true
            _aiGenerationError.value = null

            try {
                // Call Gemini to generate structures
                val config = AiBotCreatorHelper.generateBotStructure(prompt)

                // Update Bot Name if it isn't utilizing custom token
                val bot = botDao.getBotById(botId)
                if (bot != null) {
                    botDao.updateBot(
                        bot.copy(
                            name = config.name,
                            targetType = prompt.trim()
                        )
                    )

                    // Clear old buttons & channels and inject newly generated AI objects!
                    botDao.deleteButtonsForBot(botId)
                    
                    for ((index, aiBtn) in config.buttons.withIndex()) {
                        botDao.insertButton(
                            BotButtonEntity(
                                botId = botId,
                                buttonText = aiBtn.buttonText,
                                buttonType = aiBtn.buttonType,
                                actionValue = aiBtn.actionValue,
                                row = index / 2
                            )
                        )
                    }

                    // Delete old channels and inject new homiy channels
                    for (ch in botDao.getChannels(botId)) {
                        botDao.deleteChannelById(ch.id)
                    }
                    for (aiCh in config.channels) {
                        botDao.insertChannel(
                            ChannelEntity(
                                botId = botId,
                                channelUsername = aiCh.channelUsername,
                                name = aiCh.name
                            )
                        )
                    }
                }

                withContext(Dispatchers.Main) {
                    _aiGenerationLoading.value = false
                    _aiGenerationError.value = null
                    onCompletion(true)
                }

            } catch (e: Exception) {
                Log.e(TAG, "AI Generation failed: ${e.message}")
                withContext(Dispatchers.Main) {
                    _aiGenerationLoading.value = false
                    _aiGenerationError.value = e.message ?: "ai_error"
                    onCompletion(false)
                }
            }
        }
    }
}

enum class Tab {
    LOGIN,
    DASHBOARD,
    MY_BOTS,
    STATISTICS,
    AI_CREATOR,
    SETTINGS
}
