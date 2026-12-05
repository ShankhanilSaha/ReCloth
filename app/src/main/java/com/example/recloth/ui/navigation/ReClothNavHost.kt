package com.example.recloth.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.recloth.data.auth.AuthRepository
import com.example.recloth.ui.home.HomeScreen
import com.example.recloth.ui.login.LoginScreen
import com.example.recloth.ui.recycle.RecycleScreen
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object HomeRoute

@Serializable
data object RecycleRoute

@Composable
fun ReClothNavHost(
    auth: AuthRepository,
    navController: NavHostController = rememberNavController(),
) {
    // Returning users skip the login screen. Only read once: the back stack is the source of
    // truth after that (and is restored by NavController across process death).
    val startDestination: Any = remember { if (auth.currentUser.value != null) HomeRoute else LoginRoute }

    NavHost(navController = navController, startDestination = startDestination) {
        composable<LoginRoute> {
            LoginScreen(
                onSignedIn = {
                    navController.navigate(HomeRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<HomeRoute> {
            HomeScreen(
                onRecycleClick = dropUnlessResumed { navController.navigate(RecycleRoute) },
                onSignedOut = {
                    navController.navigate(LoginRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }
        composable<RecycleRoute> {
            RecycleScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}
