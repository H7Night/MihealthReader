package com.jhon.mihealthreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.jhon.mihealthreader.backup.SnapshotCleanupWorker
import com.jhon.mihealthreader.ui.AppNav
import com.jhon.mihealthreader.ui.ExtractionViewModel
import com.jhon.mihealthreader.ui.theme.AppearanceTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val extractionViewModel: ExtractionViewModel by viewModels()

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.jhon.mihealthreader.ui.theme.languageContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SnapshotCleanupWorker.schedule(applicationContext)
        setContent {
            AppearanceTheme {
                AppNav(extractionViewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        extractionViewModel.onForeground()
    }
}
