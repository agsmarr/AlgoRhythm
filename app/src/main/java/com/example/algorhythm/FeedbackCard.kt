package com.example.algorhythm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne

//Generic feedback lines, best score first
private val feedbackLines = listOf(
    "You did great! That sounded awesome!",
    "Nice job! You're getting the hang of it.",
    "Good work! A little more practice and you've got it.",
    "Not bad! Let's get better together.",
    "Let's get better! Give it another try.",
)

//Pick a line based on the overall score
fun feedbackLine(score: Int): String = when {
    score >= 90 -> feedbackLines[0]
    score >= 75 -> feedbackLines[1]
    score >= 60 -> feedbackLines[2]
    score >= 40 -> feedbackLines[3]
    else -> feedbackLines[4]
}

//PLACEHOLDER: random score until real note (mic) and technique (camera) checks exist
fun placeholderScore(): Int = (40..100).random()

//"Your Score" card shown when a song or chord practice ends (matches the Feedback slide)
@Composable
fun FeedbackCard(
    notesScore: Int,
    techniqueScore: Int,
    onBackHome: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String = "Back to Home",
    restartLabel: String = "Restart Song"
) {
    Column(
        modifier = modifier
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AlgoPurple)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Your Score:", fontSize = 36.sp, fontFamily = JockeyOne, color = Color.White)

        //Two score rings
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ScoreRing(notesScore, "Notes")
            ScoreRing(techniqueScore, "Technique")
        }

        Text(feedbackLine((notesScore + techniqueScore) / 2),
            fontSize = 24.sp,
            fontFamily = JockeyOne,
            color = AlgoOrange,
            textAlign = TextAlign.Center
        )

        //Back to Home + Restart Song
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(
                onClick = onBackHome,
                modifier = Modifier.width(140.dp).height(44.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AlgoOrange)
            ) {
                Text(backLabel, fontSize = 20.sp, fontFamily = JockeyOne, color = Color.White)
            }
            Button(
                onClick = onRestart,
                modifier = Modifier.width(140.dp).height(44.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple)
            ) {
                Text(restartLabel, fontSize = 20.sp, fontFamily = JockeyOne, color = AlgoPurple)
            }
        }
    }
}

//Circle gauge: light purple track, orange progress, percent in the middle
@Composable
private fun ScoreRing(score: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(110.dp)) {
                val stroke = 12.dp.toPx()
                val topLeft = Offset(stroke / 2, stroke / 2)
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawCircle(Color.White, radius = size.minDimension / 2 - stroke)
                drawArc(AlgoLightPurple, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
                drawArc(AlgoOrange, -90f, 360f * score / 100f, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text("$score%", fontSize = 26.sp, fontFamily = JockeyOne, color = AlgoPurple)
        }
        Text(label, fontSize = 22.sp, fontFamily = JockeyOne, color = Color.White)
    }
}
