package com.example.algorhythm
import android.R.attr.onClick
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.IrishGrover
import com.example.algorhythm.ui.theme.JockeyOne

@Composable
fun HomeScreen(onSongSelect: () -> Unit, onChordSelect: () -> Unit, onCameraTest: () -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Header()
        ButtonInterface(onGoSongSelect = onSongSelect, onGoChordSelect = onChordSelect)
        FilledTonalButton(onClick = onCameraTest, modifier = Modifier.padding(bottom = 20.dp)) {
            Text("Camera Test")
        }
    }
}
//App Header
@Composable
fun Header() {
    Row(modifier = Modifier
        .padding(20.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(AlgoPurple)
        .height(150.dp)
        .fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Algo-Rhythm",
            fontSize = 50.sp,
            fontFamily = IrishGrover,
            color = AlgoOrange
        )
    }
}
//Button Interface
@Composable
fun ButtonInterface(onGoSongSelect: () -> Unit, onGoChordSelect: () -> Unit) {
    Column (
        modifier = Modifier
            .padding(0.dp, 50.dp)
            .height(550.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly

    ){
        FilledTonalButton(
            onClick = onGoChordSelect,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = AlgoLightPurple),
            modifier = Modifier
                .height(175.dp)
                .width(350.dp)
        ) {
            Text("Practice Chords",
                fontSize = 48.sp,
                fontFamily = JockeyOne,
                color = AlgoPurple
            )
        }
        //Or placeholder
        Row {
            Text("or",
                fontSize = 48.sp,
                fontFamily = JockeyOne,
                color = AlgoPurple
            )
        }
        FilledTonalButton(
            onClick = onGoSongSelect,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = AlgoLightPurple),
            modifier = Modifier
                .height(175.dp)
                .width(350.dp)
        ) {
            Text("Learn a Song",
                fontSize = 48.sp,
                fontFamily = JockeyOne,
                color = AlgoPurple
            )
        }
    }
}
