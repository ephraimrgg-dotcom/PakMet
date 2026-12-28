package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object NetworkModule {

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "PakMet-Android/1.0 (Pakistan Meteorological Intelligence)")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(TransientRetryInterceptor(maxRetries = 1))
            .build()
    }

    private fun buildRetrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    val openMeteoService: OpenMeteoService by lazy {
        buildRetrofit("https://api.open-meteo.com/").create(OpenMeteoService::class.java)
    }

    val geocodingService: OpenMeteoGeocodingService by lazy {
        buildRetrofit("https://geocoding-api.open-meteo.com/").create(OpenMeteoGeocodingService::class.java)
    }

    val aviationWeatherService: AviationWeatherService by lazy {
        buildRetrofit("https://aviationweather.gov/").create(AviationWeatherService::class.java)
    }

    val rainViewerService: RainViewerService by lazy {
        buildRetrofit("https://api.rainviewer.com/").create(RainViewerService::class.java)
    }

    val eumetsatWmsClient: EumetsatWmsClient by lazy {
        EumetsatWmsClient(okHttpClient)
    }
}

private class TransientRetryInterceptor(private val maxRetries: Int) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var attempt = 0
        var lastException: IOException? = null
        while (attempt <= maxRetries) {
            try {
                val response = chain.proceed(chain.request())
                if (response.isSuccessful || response.code !in listOf(429, 502, 503, 504) || attempt == maxRetries) {
                    return response
                }
                response.close()
            } catch (e: IOException) {
                lastException = e
                if (attempt == maxRetries) throw e
            }
            attempt++
            try {
                Thread.sleep(350L * attempt)
            } catch (_: InterruptedException) {
                break
            }
        }
        throw lastException ?: IOException("Network request failed after retries")
    }
}
