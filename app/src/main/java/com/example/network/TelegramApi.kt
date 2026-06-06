package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

// --- Telegram API Data Classes ---

@JsonClass(generateAdapter = true)
data class TelegramUser(
    val id: Long,
    @Json(name = "is_bot") val isBot: Boolean,
    @Json(name = "first_name") val firstName: String,
    val username: String?
)

@JsonClass(generateAdapter = true)
data class TelegramChat(
    val id: Long,
    val type: String,
    val title: String?,
    val username: String?
)

@JsonClass(generateAdapter = true)
data class TelegramMessage(
    @Json(name = "message_id") val messageId: Long,
    val from: TelegramUser?,
    val chat: TelegramChat,
    val text: String?,
    val date: Long
)

@JsonClass(generateAdapter = true)
data class TelegramCallbackQuery(
    val id: String,
    val from: TelegramUser,
    val message: TelegramMessage?,
    val data: String?
)

@JsonClass(generateAdapter = true)
data class TelegramUpdate(
    @Json(name = "update_id") val updateId: Long,
    val message: TelegramMessage?,
    @Json(name = "callback_query") val callbackQuery: TelegramCallbackQuery?
)

@JsonClass(generateAdapter = true)
data class TelegramUpdatesResponse(
    val ok: Boolean,
    val result: List<TelegramUpdate>?
)

@JsonClass(generateAdapter = true)
data class TelegramGetMeResponse(
    val ok: Boolean,
    val result: TelegramUser?
)

@JsonClass(generateAdapter = true)
data class TelegramChatMember(
    val status: String // "creator", "administrator", "member", "restricted", "left", "kicked"
)

@JsonClass(generateAdapter = true)
data class TelegramGetChatMemberResponse(
    val ok: Boolean,
    val result: TelegramChatMember?
)

// --- Request Keys and Keyboards ---

@JsonClass(generateAdapter = true)
data class InlineKeyboardButton(
    val text: String,
    @Json(name = "url") val url: String? = null,
    @Json(name = "callback_data") val callbackData: String? = null
)

@JsonClass(generateAdapter = true)
data class InlineKeyboardMarkup(
    @Json(name = "inline_keyboard") val inlineKeyboard: List<List<InlineKeyboardButton>>
)

@JsonClass(generateAdapter = true)
data class KeyboardButton(
    val text: String
)

@JsonClass(generateAdapter = true)
data class ReplyKeyboardMarkup(
    val keyboard: List<List<KeyboardButton>>,
    @Json(name = "resize_keyboard") val resizeKeyboard: Boolean = true,
    @Json(name = "one_time_keyboard") val oneTimeKeyboard: Boolean = false
)

// --- Telegram Retrofit Service ---

interface TelegramApiService {
    @GET("bot{token}/getMe")
    suspend fun getMe(@Path("token") token: String): TelegramGetMeResponse

    @GET("bot{token}/getUpdates")
    suspend fun getUpdates(
        @Path("token") token: String,
        @Query("offset") offset: Long?,
        @Query("limit") limit: Int?,
        @Query("timeout") timeout: Int?
    ): TelegramUpdatesResponse

    @FormUrlEncoded
    @POST("bot{token}/sendMessage")
    suspend fun sendMessage(
        @Path("token") token: String,
        @Field("chat_id") chatId: Long,
        @Field("text") text: String,
        @Field("reply_markup") replyMarkupJson: String? = null,
        @Field("parse_mode") parseMode: String? = "HTML"
    ): okhttp3.ResponseBody

    @FormUrlEncoded
    @POST("bot{token}/answerCallbackQuery")
    suspend fun answerCallbackQuery(
        @Path("token") token: String,
        @Field("callback_query_id") callbackQueryId: String,
        @Field("text") text: String? = null,
        @Field("show_alert") showAlert: Boolean = false
    ): okhttp3.ResponseBody

    @GET("bot{token}/getChatMember")
    suspend fun getChatMember(
        @Path("token") token: String,
        @Query("chat_id") chatId: String, // e.g., "@mychannel"
        @Query("user_id") userId: Long
    ): TelegramGetChatMemberResponse
}

// --- Retrofit Client ---

object TelegramRetrofitClient {
    private const val BASE_URL = "https://api.telegram.org/"

    private val interceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(interceptor)
        .build()

    val service: TelegramApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(TelegramApiService::class.java)
    }
}
