package com.soniclabo.dofcam.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.soniclabo.dofcam.ui.SharedLabelViewModel
import com.soniclabo.dofcam.ui.camera.CameraScreen
import com.soniclabo.dofcam.ui.result.ResultScreen

@Composable
fun AppNavGraph(
    navController: NavHostController,
    sharedViewModel: SharedLabelViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Camera.route
    ) {
        composable(Screen.Camera.route) {
            CameraScreen(
                sharedViewModel = sharedViewModel,
                onNavigateToResult = {
                    navController.navigate(Screen.Result.route)
                }
            )
        }
        composable(Screen.Result.route) {
            ResultScreen(
                sharedViewModel = sharedViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
