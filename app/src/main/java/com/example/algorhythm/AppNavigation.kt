package com.example.algorhythm

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onSongSelect = { navController.navigate("songSelect") },
                onChordSelect = { navController.navigate("chordSelect") },
                onCameraTest = { navController.navigate("cameraTest") }
            )
        }
        composable("cameraTest") {
            CameraTestScreen(onBack = { navController.popBackStack() })
        }
        composable("songSelect") {
            SongSelection(navController)
        }
        composable("practiceScreen") {
            PracticeScreen(navController)
        }
        composable("chordSelect") {
            ChordLibrary(navController)
        }
        composable(
            route = "ChordPractice/{chord}",
            arguments = listOf(navArgument("chord") { type = NavType.StringType })
        ) { backStackEntry ->
            val chord = backStackEntry.arguments?.getString("chord") ?: "C"
            ChordPractice(navController, chord)
        }

    }
}
