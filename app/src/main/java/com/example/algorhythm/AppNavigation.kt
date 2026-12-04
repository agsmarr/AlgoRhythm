package com.example.algorhythm

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onSongSelect = {navController.navigate("songSelect")})
        }
        composable("songSelect") {
            SongSelection(navController)
        }
        composable("practiceScreen") {
            PracticeScreen(navController)
        }
    }
}