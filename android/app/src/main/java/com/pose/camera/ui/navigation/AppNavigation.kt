package com.pose.camera.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pose.camera.ui.album.AlbumScreen
import com.pose.camera.ui.auth.LoginScreen
import com.pose.camera.ui.camera.CameraScreen
import com.pose.camera.ui.pose_library.PoseLibraryScreen

object Routes {
    const val CAMERA = "camera"
    const val LOGIN = "login"
    const val ALBUM = "album"
    const val POSE_LIBRARY = "pose_library"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.CAMERA) {
        composable(Routes.CAMERA) {
            CameraScreen(
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToAlbum = { navController.navigate(Routes.ALBUM) },
                onNavigateToPoseLibrary = { navController.navigate(Routes.POSE_LIBRARY) },
            )
        }
        composable(Routes.POSE_LIBRARY) {
            PoseLibraryScreen(
                navController = navController,
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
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
