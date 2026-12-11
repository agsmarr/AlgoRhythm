package com.example.algorhythm

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.algorhythm.ui.theme.AlgoDarkPurple
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne
import com.example.algorhythm.ui.theme.PaytoneOne
import com.example.algorhythm.ui.theme.lightGray


class Song(val started: Boolean, val n: String, val a: String, val l: Boolean) {
    val hasStarted = started
    val name = n
    val artist = a
    val locked = l
}

val songArray: Array<Song> = arrayOf(
    Song(false, "Hot Cross Buns","Starter Song", false),
    Song(false, "Brown Eyed Girl", "Van Morrison", false),
    Song(false, "Crazy Train", "Ozzy Osborne", true),
    Song(false, "Going to California", "Led Zeppelin", true),
    Song(false, "Eyes Without a Face", "Billy Idol", true),
    Song(false, "Bags", "Clairo", true),
    )
@Composable
fun SongSelection(newNav: NavController) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BackButton(onBack = { newNav.popBackStack() }, modifier = Modifier.align(Alignment.Start))
        Header()
        SongHeader()
        SongList(newNav)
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
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Text("Song Library",
            fontSize = 50.sp,
            fontFamily = JockeyOne,
            color = AlgoPurple)
    }
}

@Composable
fun SongList(newNav: NavController) {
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
                songArray.forEachIndexed { index, it ->
                    var color = AlgoOrange
                    if (it.locked) {
                        color = Color(0xFFC77240)
                    }
                    Box(modifier = Modifier.fillMaxWidth(),) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(color)
                                .height(150.dp)
                                .padding(20.dp, 20.dp)
                                .clickable(enabled = !it.locked) {
                                    newNav.navigate("practiceScreen/$index") },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Stars,
                                contentDescription = "Star with circle",
                                tint = AlgoPurple,
                                modifier = Modifier.size(30.dp))

                            Spacer(modifier = Modifier.width(20.dp))

                            Column() {
                                Text(it.name, fontSize = 28.sp, fontFamily = PaytoneOne, color = AlgoDarkPurple)
                                Text(it.artist, fontSize = 18.sp, fontFamily = PaytoneOne, color = AlgoDarkPurple)
                            }

                            Spacer(modifier = Modifier.width(35.dp))

                            Icon(imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play button",
                                tint = AlgoPurple,
                                modifier = Modifier.size(35.dp))
                        }
                            if (it.locked) {
                                Column(modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(40.dp)
                                    )
                                    Text(
                                        "Locked",
                                        fontSize = 24.sp,
                                        fontFamily = PaytoneOne,
                                        color = Color.White,
                                        modifier = Modifier.padding(top = 30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
    }
}