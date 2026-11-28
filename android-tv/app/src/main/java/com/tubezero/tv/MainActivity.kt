package com.tubezero.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tubezero.tv.player.PlayerActivity
import com.tubezero.tv.ui.BrowseScreen
import com.tubezero.tv.ui.BrowseViewModel
import com.tubezero.tv.ui.TubeZeroTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TubeZeroTheme {
                val vm: BrowseViewModel = viewModel()
                BrowseScreen(vm, onPlay = { startActivity(PlayerActivity.intent(this, it.url, it.title)) })
            }
        }
    }
}
