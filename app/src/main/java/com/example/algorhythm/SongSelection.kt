package com.example.algorhythm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne
import com.example.algorhythm.ui.theme.lightGray

class Song(val started: Boolean, val n: String, val a: String) {
    val hasStarted = started
    val name = n
    val artist = a
}

val songArray: Array<Song> = arrayOf(
    Song(false, "Knocking on Heaven's Door","Bob Dylan"),
    Song(false, "Crazy Train", "Ozzy Osborne"),
    Song(false, "Going to California", "Led Zeppelin"),
    Song(false, "Eyes Without a Face", "Billy Idol"),
    Song(false, "Bags", "Clairo"),
    )
@Composable
fun SongSelection() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Header()
        SongHeader()
        SongList()
    }
}

@Composable
fun SongHeader() {
    Row(modifier = Modifier
        .padding(20.dp, 20.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(AlgoLightPurple)
        .height(150.dp)
        .width(350.dp),
        //.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Text("Song Library",
            fontSize = 50.sp,
            fontFamily = JockeyOne,
            color = AlgoPurple)
    }
}

@Composable
fun SongList() {
    val scrollState = rememberScrollState()
    Box(modifier = Modifier
        .padding(20.dp, 16.dp)) {
    Column (
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(lightGray)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
                songArray.forEach {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AlgoOrange)
                    .height(150.dp)
                    .padding(20.dp, 20.dp)
            ) {
                Text(it.name, fontSize = 20.sp)
            }
        }
    }
    }
}