package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.network.GeminiContent
import com.example.network.GeminiPart
import com.example.network.GeminiRequest
import com.example.network.GeminiRetrofitClient
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

@JsonClass(generateAdapter = true)
data class AiBotConfig(
    val name: String,
    val buttons: List<AiButtonConfig>,
    val channels: List<AiChannelConfig>
)

@JsonClass(generateAdapter = true)
data class AiButtonConfig(
    val buttonText: String,
    val buttonType: String, // "Reply", "Inline", "URL"
    val actionValue: String
)

@JsonClass(generateAdapter = true)
data class AiChannelConfig(
    val channelUsername: String,
    val name: String
)

object AiBotCreatorHelper {
    private const val TAG = "AiBotCreatorHelper"
    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(AiBotConfig::class.java)

    suspend fun generateBotStructure(prompt: String): AiBotConfig {
        try {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                Log.w(TAG, "Gemini API Key is placeholder. Using robust offline default generators.")
                return getFallbackTemplate(prompt)
            }

            val systemPrompt = "Siz daxshatli va mukammal Telegram Bot dizayneri va professional Telegram Bot muhandisisiz. " +
                    "Foydalanuvchi qanday bot yaratishni xohlayotganini yozadi. Siz unga mos keladigan professional, emoji rasmlari bilan " +
                    "chiroyli va qulay tugmalar (kamida 3-5 ta tugma) hamda uning o'ziga xos avtomatik korrelyatsion javob berish qiymatlarini shakllantirishingiz shart. " +
                    "Javobni faqat va faqat JSON formatida quyidagi ko'rinishda qaytaring, boshqa hech qanday matn qo'shmang:\n" +
                    "{\n" +
                    "  \"name\": \"Botning qisqacha o'zbekcha yorqin va aniq nomi (masalan: Musiqa Izlovchi Bot)\",\n" +
                    "  \"buttons\": [\n" +
                    "    { \"buttonText\": \"🎵 Musiqa qidirish\", \"buttonType\": \"Reply\", \"actionValue\": \"Ushbu bo'limdan milliy va jahon xit taronalarini qidirib topishingiz mumkin. Qo'shiq qidirish uchun uning nomini yozib yuboring!\" },\n" +
                    "    { \"buttonText\": \"📁 Playlistlar\", \"buttonType\": \"Reply\", \"actionValue\": \"Foydali playlistlar ro'yxati: pop, rep, klassik, retro janridagi eng yaxshi to'plamlar tayyorlandi!\" },\n" +
                    "    { \"buttonText\": \"🔗 Rasmiy Sayt\", \"buttonType\": \"URL\", \"actionValue\": \"https://example.com\" }\n" +
                    "  ],\n" +
                    "  \"channels\": [\n" +
                    "    { \"channelUsername\": \"@homiy_kanal\", \"name\": \"Bot Homiy Kanali\" }\n" +
                    "  ]\n" +
                    "}"

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = "Foydalanuvchi so'rovi: $prompt"))
                    )
                ),
                systemInstruction = GeminiContent(
                    parts = listOf(GeminiPart(text = systemPrompt))
                )
            )

            val response = GeminiRetrofitClient.service.generateContent(apiKey, request)
            val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            
            // Clean markdown blocks if Gemini returns them
            var cleanedJson = rawText.trim()
            if (cleanedJson.contains("```json")) {
                cleanedJson = cleanedJson.substringAfter("```json").substringBefore("```")
            } else if (cleanedJson.contains("```")) {
                cleanedJson = cleanedJson.substringAfter("```").substringBefore("```")
            }
            cleanedJson = cleanedJson.trim()

            Log.d(TAG, "Gemini Cleaned Response: $cleanedJson")
            return adapter.fromJson(cleanedJson) ?: getFallbackTemplate(prompt)

        } catch (e: Exception) {
            Log.e(TAG, "Gemini API call or JSON parser error: ${e.message}. Using robust offline template.")
            return getFallbackTemplate(prompt)
        }
    }

    private fun getFallbackTemplate(prompt: String): AiBotConfig {
        val promptClean = prompt.lowercase()

        return if (promptClean.contains("musiqa") || promptClean.contains("music") || promptClean.contains("shazam") || promptClean.contains("ashula") || promptClean.contains("qo'shiq")) {
            AiBotConfig(
                name = "Best Music Shazam Bot",
                buttons = listOf(
                    AiButtonConfig("🎵 Musiqa qidirish", "Reply", "Musiqa qidirish bo'limi faollashdi. Qidirish uchun qo'shiq nomini yozing!"),
                    AiButtonConfig("🔥 Trend music", "Reply", "Trenddagi eng so'nggi qo'shiqlar: Benom, Ummon, Hamdam Sobirov taronalari tayyor!"),
                    AiButtonConfig("📁 Playlist", "Reply", "Xit qo'shiqlar to'plami va milliy taronalar playlisti yuklandi!"),
                    AiButtonConfig("ℹ️ Yordam", "Reply", "Bizning botimiz orqali Telegramda eng tezkor musiqalarni toping va yuklab oling.")
                ),
                channels = listOf(
                    AiChannelConfig("@music_homiy_uz", "Shazam Musiqa Homiy Kanali")
                )
            )
        } else if (promptClean.contains("video") || promptClean.contains("yuklovchi") || promptClean.contains("download") || promptClean.contains("tiktok") || promptClean.contains("insta") || promptClean.contains("youtube")) {
            AiBotConfig(
                name = "Video Downloader Bot",
                buttons = listOf(
                    AiButtonConfig("📹 YouTube", "Reply", "Menga YouTube yoki YouTube Shorts video havolasini jo'nating. Premium sifatda yuklab beraman!"),
                    AiButtonConfig("📸 Instagram", "Reply", "Instagram Reels yoki Story yuklash uchun havolasini yuboring. Suv belgisiz yuklayman!"),
                    AiButtonConfig("📱 TikTok", "Reply", "TikTok videolarni 4K va suv belgisiz tezkor yuklab berish xizmati faollashtirildi!"),
                    AiButtonConfig("ℹ️ Bot Haqida", "Reply", "Ushbu bot ijtimoiy tarmoqlardagi videolarni yuklashni osonlashtiradi!")
                ),
                channels = listOf(
                    AiChannelConfig("@video_downloader_uz", "Video Yuklovchi Homiy Kanali")
                )
            )
        } else if (promptClean.contains("kino") || promptClean.contains("film") || promptClean.contains("movie") || promptClean.contains("serial")) {
            AiBotConfig(
                name = "Kino va Seriallar Olami Bot",
                buttons = listOf(
                    AiButtonConfig("🎬 Tarjima Kinolar", "Reply", "Kinolar bo'limi yuklandi! O'zbek tilidagi eng xit va so'nggi tarjima kinolar ro'yxati."),
                    AiButtonConfig("🍿 Yangi Seriallar", "Reply", "Jahon seriallari, turk, koreys va o'zbek seriallarini birgalikda eng yuqori sifatda ko'ring!"),
                    AiButtonConfig("⭐ Saralanganlar", "Reply", "Eng yuqori reytingli taronalar va barcha davrlarning shoh asari bo'lgan kinolar to'plami!"),
                    AiButtonConfig("📱 Bizning Kanal", "URL", "https://t.me/kino_seriallar_uz")
                ),
                channels = listOf(
                    AiChannelConfig("@kino_ seriallar_uz", "Kino Olami Obuna Kanali")
                )
            )
        } else {
            // General multi-purpose bot template
            AiBotConfig(
                name = "Universal Bot Builder",
                buttons = listOf(
                    AiButtonConfig("💡 Xizmatlar", "Reply", "Bizning universal xizmatlarimiz siz uchun muntazam tayyor holatda!"),
                    AiButtonConfig("📞 Bog'lanish", "Reply", "Bot administratori: @builder_admin_uz bilan bog'lanib, savollaringizni bering."),
                    AiButtonConfig("📍 Manzilimiz", "Reply", "Bizning rasmiy ofisimiz Toshkent shahrida joylashgan. Xaritadan foydalaning."),
                    AiButtonConfig("💬 Chat", "Inline", "Hamjamiyat chatiga qo'shiling va fikr almashing!")
                ),
                channels = listOf(
                    AiChannelConfig("@universal_homiy_uz", "Universal Birlashgan Kanal")
                )
            )
        }
    }
}
