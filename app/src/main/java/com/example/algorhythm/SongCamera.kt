package com.example.algorhythm

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne
import com.example.algorhythm.ui.theme.lightGray

//Live camera for playing through a song.
//The camera, fretboard tracking and finger dots all come from Patrick's FrontCameraPreview
//(CameraTestScreen.kt), so any change he makes there shows up here automatically.
@Composable
fun SongCamera(chord: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    fun hasCameraPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    //Ask for camera access the first time the screen opens
    var permissionGranted by remember { mutableStateOf(hasCameraPermission()) }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionGranted = it }
    LaunchedEffect(Unit) {
        if (!permissionGranted) requestPermission.launch(Manifest.permission.CAMERA)
    }

    if (permissionGranted) {
        FrontCameraPreview(chord, modifier)
    } else {
        //No camera yet: gray background with a button to ask again
        Box(modifier = modifier.background(lightGray), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Allow camera access to see your guitar",
                    fontSize = 22.sp,
                    fontFamily = JockeyOne,
                    color = AlgoPurple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Button(
                    onClick = { requestPermission.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple)
                ) {
                    Text("Allow camera", fontSize = 20.sp, fontFamily = JockeyOne, color = AlgoPurple)
                }
            }
        }
    }
}
