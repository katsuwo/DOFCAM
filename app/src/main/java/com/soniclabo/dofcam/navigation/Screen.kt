package com.soniclabo.dofcam.navigation

sealed class Screen(val route: String) {
    data object Camera : Screen("camera")
    data object Result : Screen("result")
}
