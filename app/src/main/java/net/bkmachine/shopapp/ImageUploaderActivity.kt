package net.bkmachine.shopapp

import android.app.Application
import android.os.Bundle
import android.os.Process
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import net.bkmachine.shopapp.ui.ImageUploaderScreen
import net.bkmachine.shopapp.ui.releaseCamera
import net.bkmachine.shopapp.ui.theme.ShopAppTheme
import net.bkmachine.shopapp.ui.theme.ImageBluePrimary

class ImageUploaderActivity : ComponentActivity() {
    private val viewModel = MyViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize viewmodel if needed (it's a singleton in this project)
        viewModel.init(this)

        setContent {
            ShopAppTheme(darkTheme = viewModel.isDarkTheme, primaryOverride = ImageBluePrimary) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = viewModel.backgroundColor
                ) {
                    ImageUploaderScreen(viewModel)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (isFinishing) {
            // onPause runs before the scanner screen resumes, so free the camera now
            // instead of waiting for onStop/onDestroy, which Android can delay.
            releaseCamera(this)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // This activity runs alone in :camera_process (see the manifest). Ending that
        // process drops every connection to the camera service, so nothing is left
        // holding the camera that the barcode engine needs. Skip it while an upload
        // or print is still running so it can finish.
        if (isFinishing && !viewModel.isUploadingImage && !viewModel.isPrinting &&
            Application.getProcessName().endsWith(":camera_process")
        ) {
            Log.d("ImageUploaderActivity", "Ending camera process")
            Process.killProcess(Process.myPid())
        }
    }
}
