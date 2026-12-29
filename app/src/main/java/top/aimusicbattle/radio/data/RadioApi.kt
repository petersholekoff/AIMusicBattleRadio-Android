package top.aimusicbattle.radio.data

import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface RadioApi {
    @GET("api/songs")
    suspend fun getSongs(
        @Query("sort") sort: String = "plays",
        @Query("limit") limit: Int = PAGE_SIZE,
        @Query("offset") offset: Int = 0
    ): SongsResponse

    /** Tells the platform a track started playing so its play counter is updated. */
    @POST("api/songs/{id}/play")
    suspend fun reportPlay(@Path("id") id: String): PlayResponse

    companion object {
        const val BASE_URL = "https://aimusicbattle.top/"
        const val PAGE_SIZE = 100

        fun create(context: Context): RadioApi {
            val client = OkHttpClient.Builder()
                .cookieJar(PersistentCookieJar(context.applicationContext))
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
