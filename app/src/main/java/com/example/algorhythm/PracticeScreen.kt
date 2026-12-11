package com.example.algorhythm

import android.graphics.drawable.Icon
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialogDefaults.containerColor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

val chordArray: Array<String> = arrayOf("G", "D", "G", "G", "D", "G", "G","D", "G", "D", "G")

@Composable
fun PracticeScreen(newNav: NavController, songIndex: Int = 0) {
    //Which song we're playing (index into songArray) and its chords (Songs.kt)
    val song = songArray.getOrElse(songIndex) { songArray[0] }
    val chart = songCharts[song.name] ?: songCharts.getValue("Hot Cross Buns")
    val chords = chart.chords
    var songStarting by remember { mutableStateOf(false) }
    var startTimeDone by remember { mutableStateOf(false) }
    var currentChord by remember { mutableIntStateOf(0) }
    //Feedback state + placeholder scores
    var songDone by remember { mutableStateOf(false) }
    var notesScore by remember { mutableIntStateOf(placeholderScore()) }
    var techniqueScore by remember { mutableIntStateOf(placeholderScore()) }
    val songPlaying = startTimeDone && !songDone

    //Live camera behind everything (Patrick's fretboard tracking + finger dots, see SongCamera.kt)
    SongCamera(chords[currentChord], Modifier.fillMaxSize())

    if (!songStarting) {
        BeginHeader(newNav,
            onStartSong = { songStarting = true },
            title = song.name,
            subtitle = song.artist)
    }
    StartSong(songStarting, onTimerDone = { startTimeDone = true })
    DisplayChords(songPlaying,
        currentChord,
        onChordChange = { currentChord = it },
        onSongDone = { songDone = true },
        chords = chords,
        millisPerChord = chart.secondsPerChord * 1000L)
    ProgressBar(songPlaying, currentChord, chords.size)

    //Feedback card when the song ends (see FeedbackCard.kt)
    if (songDone) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FeedbackCard(
                notesScore = notesScore,
                techniqueScore = techniqueScore,
                onBackHome = { newNav.popBackStack("home", inclusive = false) },
                onRestart = {
                    //Reset everything and go back to the start card
                    songDone = false
                    startTimeDone = false
                    currentChord = 0
                    notesScore = placeholderScore()
                    techniqueScore = placeholderScore()
                    songStarting = false
                }
            )
        }
    }
}

@Composable
fun BeginHeader(
    newNav: NavController,
    onStartSong: () -> Unit,
    title: String = "Hot Cross Buns",
    subtitle: String = "Starter Song"
) {
    Row(modifier = Modifier
        .padding(20.dp, 40.dp)
        .clip(RoundedCornerShape(16.dp))
        .fillMaxWidth()
        .height(245.dp)
        .background(AlgoPurple)
    ) {
        Column() {
            Text(title,
                fontSize = 40.sp,
                fontFamily = JockeyOne,
                color = AlgoLightPurple,
                modifier = Modifier.padding(top = 20.dp, start = 25.dp, bottom = 0.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White)) {
                    append("$subtitle - ")
                }
                withStyle(SpanStyle(color = AlgoOrange)) {
                    append("Beginner")
                }
            },
                fontSize = 30.sp,
                fontFamily = JockeyOne,
                modifier = Modifier.padding(start = 25.dp))

            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White)) {
                    append("*Place your ")
                }
                withStyle(SpanStyle(color = AlgoOrange)) {
                    append("fingers ")
                }
                withStyle(SpanStyle(color = Color.White)) {
                    append("on the ")
                }
                withStyle(SpanStyle(color = AlgoOrange)) {
                    append("dots")
                }
                withStyle(SpanStyle(color = Color.White)) {
                    append("*")
                }
            }, fontSize = 20.sp,
                fontFamily = JockeyOne,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp))

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                BackHomeButton(newNav)
                StartSongButton(onStartSong)
            }
        }
    }
}

@Composable
fun BackHomeButton(newNav: NavController) {
    Button(onClick = {newNav.navigate("home")},
        modifier = Modifier
            .width(150.dp)
            .height(40.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back Arrow",
            tint = AlgoPurple,
            modifier = Modifier.size(18.dp))

        Spacer(modifier = Modifier.width(5.dp))
        Text("Back Home",
            fontSize = 20.sp,
            fontFamily = JockeyOne,
            color = AlgoPurple)
        }
    }
}
@Composable
fun StartSongButton(onStartSong: () -> Unit) {
    Row() {
        Button(onClick = onStartSong,
            modifier = Modifier
                .width(100.dp)
                .height(40.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple)) {
            Text("Start Song",
                fontSize = 20.sp,
                fontFamily = JockeyOne,
                color = AlgoPurple)
        }
    }
}

@Composable
fun StartSong(songStarting: Boolean, onTimerDone: () -> Unit) {
    var countdown by remember { mutableIntStateOf(3)}
    if (songStarting) {
        LaunchedEffect(songStarting) {
                var i = 3
                while (i > 0) {
                    countdown = i
                    delay(1000)
                    i--
                }
            countdown = 0
            onTimerDone()
        }
        if (countdown > 0) {
        Box(
            modifier =
                Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Starting in ${countdown.toString()}",
                fontSize = 80.sp,
                fontFamily = JockeyOne,
                color = AlgoOrange
            )
        }
        }
    }
}

@Composable
fun ProgressBar(startTimeDone: Boolean, num: Int, total: Int = chordArray.size) {
    val progress = ((num + 1).toFloat() / total).coerceIn(0f, 1f)

    if (startTimeDone) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 50.dp),
            contentAlignment = Alignment.Center
        ) {
                Box(
                    modifier = Modifier
                        .width(350.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AlgoPurple)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(AlgoOrange)
                    ) {}
                }

            }
        }
}
@Composable
fun DisplayChords(
    startTimeDone: Boolean,
    currChord: Int,
    onChordChange: (Int) -> Unit,
    onSongDone: () -> Unit = {},
    chords: Array<String> = chordArray,
    millisPerChord: Long = 5000
) {
        LaunchedEffect(startTimeDone) {
            if (!startTimeDone) return@LaunchedEffect //only run the chords once the countdown is done
            for (i in chords.indices) {
                onChordChange(i)
                delay(millisPerChord)
            }
            onSongDone() //tell PracticeScreen the song is over so it can show feedback
        }
        if (currChord < chords.size && startTimeDone) {
            //"Play X" sits top-left and the chord chart top-right, so the camera/guitar below is clear
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopStart
            ) {
                Row(
                    modifier = Modifier
                        .padding(start = 20.dp)
                        .width(170.dp)
                        .padding(top = 125.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .height(75.dp)
                        .background(AlgoOrange),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Play ${chords[currChord]}",
                        fontSize = 40.sp,
                        color = AlgoPurple,
                        fontFamily = JockeyOne
                    )
                }
            }
            Box(modifier = Modifier
                .fillMaxSize(),
                contentAlignment = Alignment.TopEnd) {
                Box(modifier = Modifier
                    .padding(top = 115.dp, end = 20.dp)
                    .width(130.dp)
                    .height(185.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AlgoOrange),
                    contentAlignment = Alignment.Center
                ) {
                    //Chart picture for the current chord (G, D, C or A, see Songs.kt)
                    chordChartImage(chords[currChord])?.let { image ->
                        Image(
                            painterResource(id = image),
                            contentDescription = "${chords[currChord]} Chord",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

        }
    }