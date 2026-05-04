package com.pose.camera.ui.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pose.camera.ui.album.AlbumScreen
import com.pose.camera.ui.auth.LoginScreen
import com.pose.camera.ui.camera.CameraScreen
import com.pose.camera.ui.membership.MembershipScreen
import com.pose.camera.ui.menu.MenuScreen
import com.pose.camera.ui.pose_library.PoseLibraryScreen
import com.pose.camera.ui.settings.FaqScreen
import com.pose.camera.ui.settings.LanguageScreen
import com.pose.camera.ui.settings.PrivacyScreen
import com.pose.camera.ui.settings.TermsScreen

object Routes {
    const val CAMERA = "camera"
    const val LOGIN = "login"
    const val ALBUM = "album"
    const val POSE_LIBRARY = "pose_library"
    const val MENU = "menu"
    const val MEMBERSHIP = "membership"
    const val LANGUAGE = "language"
    const val FAQ = "faq"
    const val TERMS = "terms"
    const val PRIVACY = "privacy"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current

    NavHost(navController = navController, startDestination = Routes.CAMERA) {
        composable(Routes.CAMERA) {
            CameraScreen(
                onNavigateToLogin = { navController.navigate(Routes.LOGIN) },
                onNavigateToAlbum = { navController.navigate(Routes.ALBUM) },
                onNavigateToPoseLibrary = { navController.navigate(Routes.POSE_LIBRARY) },
                onOpenMenu = { navController.navigate(Routes.MENU) },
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
                onBack = { navController.popBackStack() },
                onNavigateToPrivacy = { navController.navigate(Routes.PRIVACY) },
                onNavigateToTerms = { navController.navigate(Routes.TERMS) },
            )
        }
        composable(Routes.MENU) {
            MenuScreen(
                isLoggedIn = false,
                onBack = { navController.popBackStack() },
                onNavigateToMembership = { navController.navigate(Routes.MEMBERSHIP) },
                onNavigateToLanguage = { navController.navigate(Routes.LANGUAGE) },
                onNavigateToTerms = { navController.navigate(Routes.TERMS) },
                onNavigateToPrivacy = { navController.navigate(Routes.PRIVACY) },
                onNavigateToFaq = { navController.navigate(Routes.FAQ) },
                onShareApp = {
                    Toast.makeText(context, "分享功能即将上线", Toast.LENGTH_SHORT).show()
                },
            )
        }
        composable(Routes.MEMBERSHIP) {
            MembershipScreen(
                onClose = { navController.popBackStack() },
                onNavigateToPrivacy = { navController.navigate(Routes.PRIVACY) },
                onNavigateToTerms = { navController.navigate(Routes.TERMS) },
            )
        }
        composable(Routes.LANGUAGE) {
            LanguageScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.FAQ) {
            FaqScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.TERMS) {
            TermsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.PRIVACY) {
            PrivacyScreen(onBack = { navController.popBackStack() })
        }
    }
}
