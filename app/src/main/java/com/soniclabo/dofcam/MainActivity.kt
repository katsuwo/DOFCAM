package com.soniclabo.dofcam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.navigation.compose.rememberNavController
import com.soniclabo.dofcam.navigation.AppNavGraph
import com.soniclabo.dofcam.ui.SharedLabelViewModel
import com.soniclabo.dofcam.ui.theme.DOFCAMTheme

class MainActivity : ComponentActivity() {

    private val sharedLabelViewModel: SharedLabelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DOFCAMTheme {
                val navController = rememberNavController()
                AppNavGraph(
                    navController = navController,
                    sharedViewModel = sharedLabelViewModel
                )
            }
        }
    }
}
