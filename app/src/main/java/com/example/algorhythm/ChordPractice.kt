package com.example.algorhythm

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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

//How long you hold the chord before getting feedback
private const val HOLD_SECONDS = 8

//Practice one chord from the chord library: the camera guide shows the finger dots on your
//guitar, you hold the chord for a few seconds, then you get the same feedback card as songs
@Composable
fun ChordPractice(newNav: NavController, chord: String) {
    var started by remember { mutableStateOf(false) }   //pressed Start (countdown running)
    var holding by remember { mutableStateOf(false) }   //countdown done, holding the chord
    var done by remember { mutableStateOf(false) }      //time's up, show feedback
    var progress by remember { mutableFloatStateOf(0f) }
    var notesScore by remember { mutableIntStateOf(placeholderScore()) }
    var techniqueScore by remember { mutableIntStateOf(placeholderScore()) }

    //Hold timer: fills the progress bar, then shows feedback
    LaunchedEffect(holding) {
        if (!holding) return@LaunchedEffect
        val steps = HOLD_SECONDS * 10
        for (i in 1..steps) {
            delay(100)
            progress = i / steps.toFloat()
        }
        holding = false
        done = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        //Live camera with the neck guide + finger dots for this chord (SongCamera.kt)
        SongCamera(chord, Modifier.fillMaxSize())

        if (!started) {
            ChordStartCard(chord, onBack = { newNav.popBackStack() }, onStart = { started = true })
        }

        //3-2-1 countdown (same one songs use, PracticeScreen.kt)
        StartSong(started && !holding && !done, onTimerDone = { holding = true })

        if (holding) {
            HoldBar(progress)
            //"Hold C" top-left and the chord chart top-right, same spots as the song screen
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
                Row(
                    modifier = Modifier
                        .padding(start = 20.dp, top = 125.dp)
                        .width(170.dp)
                        .height(75.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AlgoOrange),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hold $chord", fontSize = 40.sp, color = AlgoPurple, fontFamily = JockeyOne)
                }
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .padding(top = 115.dp, end = 20.dp)
                        .width(130.dp)
                        .height(185.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AlgoOrange),
                    contentAlignment = Alignment.Center
                ) {
                    chordChartImage(chord)?.let { image ->
                        Image(
                            painterResource(id = image),
                            contentDescription = "$chord Chord",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }

        //Feedback card when time's up (FeedbackCard.kt)
        if (done) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FeedbackCard(
                    notesScore = notesScore,
                    techniqueScore = techniqueScore,
                    onBackHome = { newNav.popBackStack() },
                    onRestart = {
                        //Reset everything and go back to the start card
                        done = false
                        progress = 0f
                        notesScore = placeholderScore()
                        techniqueScore = placeholderScore()
                        started = false
                    },
                    backLabel = "Back to Chords",
                    restartLabel = "Try Again"
                )
            }
        }
    }
}

//Purple card at the top before starting: chord name, instructions, Back / Start
@Composable
private fun ChordStartCard(chord: String, onBack: () -> Unit, onStart: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(20.dp, 40.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AlgoPurple)
            .padding(horizontal = 25.dp, vertical = 20.dp)
    ) {
        Text("$chord Chord", fontSize = 40.sp, fontFamily = JockeyOne, color = AlgoLightPurple)
        Text(buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append("Chord Practice - ") }
            withStyle(SpanStyle(color = AlgoOrange)) { append("Hold for $HOLD_SECONDS seconds") }
        }, fontSize = 24.sp, fontFamily = JockeyOne)
        Text(buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) { append("*Place your ") }
            withStyle(SpanStyle(color = AlgoOrange)) { append("fingers ") }
            withStyle(SpanStyle(color = Color.White)) { append("on the ") }
            withStyle(SpanStyle(color = AlgoOrange)) { append("dots") }
            withStyle(SpanStyle(color = Color.White)) { append("*") }
        },
            fontSize = 20.sp,
            fontFamily = JockeyOne,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 15.dp))
        Spacer(modifier = Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            CardButton("← Back", onBack)
            CardButton("Start", onStart)
        }
    }
}

@Composable
private fun CardButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .width(130.dp)
            .height(40.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple)
    ) {
        Text(label, fontSize = 20.sp, fontFamily = JockeyOne, color = AlgoPurple)
    }
}

//Progress bar across the top while holding the chord (same look as the song progress bar)
@Composable
private fun HoldBar(progress: Float) {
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
            )
        }
    }
}
