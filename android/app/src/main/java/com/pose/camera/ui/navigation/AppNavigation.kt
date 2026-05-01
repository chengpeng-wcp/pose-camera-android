package com.pose.camera.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pose.camera.ui.album.AlbumScreen
import com.pose.camera.ui.auth.LoginScreen
import com.pose.camera.ui.camera.CameraScreen

object Routes {
    const val CAMERA = "camera"
    const val LOGIN = "login"
    const val ALBUM = "album"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.CAMERA) {
        composable(Routes.CAMERA) {
            CameraScreen(
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToAlbum = { navController.navigate(Routes.ALBUM) },
            )
        }
        composable(Routes.ALBUM) {
            AlbumScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.CAMERA) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
            )
        }
    }
}
