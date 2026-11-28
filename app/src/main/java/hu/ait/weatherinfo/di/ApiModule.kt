package hu.ait.weatherinfo.di

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import hu.ait.weatherinfo.BuildConfig
import hu.ait.weatherinfo.network.WeatherAPI
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import javax.inject.Singleton


private val json = Json { ignoreUnknownKeys = true }

@Module
@InstallIn(SingletonComponent::class)
class APIModule {

    @Provides
    @Singleton
    fun provideWeatherAPIRetrofit(): Retrofit {
        val client = OkHttpClient.Builder()
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.WEATHER_API_BASE_URL)
            .addConverterFactory(
                json.asConverterFactory(
                    "application/json".toMediaType()) )
            .client(client)
            .build()
    }


    @Provides
    @Singleton
    fun provideWeatherAPI(retrofit: Retrofit):
            WeatherAPI {
        return retrofit.create(WeatherAPI::class.java)
    }

}