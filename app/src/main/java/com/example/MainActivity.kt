package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.remote.NetworkModule
import com.example.ui.MainViewModel
import com.example.ui.screens.PakMetApp
import com.example.ui.theme.PakMetTheme

class MainActivity : ComponentActivity(), ImageLoaderFactory {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PakMetTheme {
                PakMetApp(viewModel = viewModel)
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(NetworkModule.okHttpClient)
            .crossfade(true)
            .build()
    }
}
