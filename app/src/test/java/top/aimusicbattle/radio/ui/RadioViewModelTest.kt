package top.aimusicbattle.radio.ui

import com.google.gson.JsonSyntaxException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class RadioViewModelTest {
    @Test
    fun friendlyLoadError_mapsNetworkErrors() {
        val expected = "No internet connection. Check your network and try again."
        assertEquals(expected, friendlyLoadError(UnknownHostException("aimusicbattle.top")))
        assertEquals(expected, friendlyLoadError(SocketTimeoutException()))
        assertEquals(expected, friendlyLoadError(IOException("boom")))
    }

    @Test
    fun friendlyLoadError_mapsHttpErrors() {
        val error = HttpException(Response.error<Any>(503, "".toResponseBody(null)))
        assertEquals(
            "The radio server returned an error (HTTP 503). Please try again later.",
            friendlyLoadError(error)
        )
    }

    @Test
    fun friendlyLoadError_mapsParsingErrors() {
        assertEquals(
            "The radio server sent an unexpected response. Please try again later.",
            friendlyLoadError(JsonSyntaxException("bad json"))
        )
    }

    @Test
    fun friendlyLoadError_hidesUnknownTechnicalDetails() {
        assertEquals(
            "Couldn't load the playlist. Please try again.",
            friendlyLoadError(IllegalStateException("internal detail"))
        )
    }
}
