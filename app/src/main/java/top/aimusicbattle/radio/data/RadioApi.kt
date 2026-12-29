package top.aimusicbattle.radio.data

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface RadioApi {
    @GET("api/songs")
    suspend fun getSongs(
        @Query("sort") sort: String = "plays",
        @Query("limit") limit: Int = 100
    ): SongsResponse

    companion object {
        const val BASE_URL = "https://aimusicbattle.top/"

        fun create(): RadioApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(RadioApi::class.java)
        }
    }
}
