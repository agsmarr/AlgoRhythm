package com.example.algorhythm

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.navigation.NavController
import com.example.algorhythm.ui.theme.PaytoneOne
import com.example.algorhythm.ui.theme.AlgoDarkPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

@Composable
fun ChordPractice(newNav: NavController, chord: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BackButton(onBack = { newNav.popBackStack() }, modifier = Modifier.align(Alignment.Start))
        Header()
        Text(
            text = chord,
            fontSize = 80.sp,
            fontFamily = PaytoneOne,
            color = AlgoDarkPurple
        )
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.BottomStart
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 20.dp, bottom = 20.dp)
                    .width(175.dp)
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AlgoOrange),
                contentAlignment = Alignment.Center
            ) {
                if (chord == "C"){
                    Image(
                        painterResource(id = R.drawable.c_chord),
                        contentDescription = "C Chord",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }//end to c
                if (chord == "A"){
                    Image(
                        painterResource(id = R.drawable.a_chord),
                        contentDescription = "A Chord",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }//end to a
                if (chord == "D"){
                    Image(
                        painterResource(id = R.drawable.d_chord),
                        contentDescription = "D Chord",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }//end to d
                if (chord == "G"){
                    Image(
                        painterResource(id = R.drawable.g_chord),
                        contentDescription = "G Chord",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }//end to g
            }//end to inner box
        }//end to outer box
    }//end to col
}//end to chordpractice