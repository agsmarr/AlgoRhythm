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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.layout.fillMaxSize

@Composable
fun ChordLibrary(newNav: NavController) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BackButton(onBack = { newNav.popBackStack() }, modifier = Modifier.align(Alignment.Start))
        Header()
        ChordHeader()
        ChordList(newNav, Modifier.weight(1f))
    }
}

@Composable
fun ChordHeader() {
    Row(modifier = Modifier
        .padding(20.dp, 20.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(AlgoLightPurple)
        .height(150.dp)
        .width(350.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Text("Choose a Chord",
            fontSize = 50.sp,
            fontFamily = JockeyOne,
            color = AlgoPurple)
    }
}
class Chord(chord: String) {
    val c = chord
}

val ChordArray: Array<Chord> = arrayOf(
    Chord("C"),
    Chord("G"),
    Chord("D"),
    Chord("A")
)

@Composable
fun ChordList(newNav: NavController, modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    Box(modifier = modifier.padding(20.dp, 16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(lightGray)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ChordArray.forEach {
                val color = AlgoOrange
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(color)
                            .height(150.dp)
                            .clickable { newNav.navigate("ChordPractice/${it.c}") }
                            .padding(20.dp, 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                it.c,
                                fontSize = 28.sp,
                                fontFamily = PaytoneOne,
                                color = AlgoDarkPurple
                            )
                        }
                    }
                }
            }
        }
    }
}