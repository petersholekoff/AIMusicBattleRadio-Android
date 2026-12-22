package top.aimusicbattle.radio.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface RadioApi {
    @GET("api/songs")
    suspend fun getSongs(
        @Query("sort") sort: String = "plays",
        @Query("limit") limit: Int = 100
    ): SongsResponse

    companion object {
        fun create(): RadioApi {
            return Retrofit.Builder()
                .baseUrl("https://aimusicbattle.top/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(RadioApi::class.java)
        }
    }
}
