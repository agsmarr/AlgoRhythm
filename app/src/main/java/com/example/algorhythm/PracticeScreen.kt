package com.example.algorhythm

import android.graphics.drawable.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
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

var songStarting = false
@Composable
fun PracticeScreen(newNav: NavController) {
    if (!songStarting) {
        BeginHeader(newNav)
    }
}

@Composable
fun BeginHeader(newNav: NavController) {
    Row(modifier = Modifier
        .padding(20.dp, 40.dp)
        .clip(RoundedCornerShape(16.dp))
        .fillMaxWidth()
        .height(245.dp)
        .background(AlgoPurple)
    ) {
        Column() {
            Text("Hot Cross Buns",
                fontSize = 40.sp,
                fontFamily = JockeyOne,
                color = AlgoLightPurple,
                modifier = Modifier.padding(top = 20.dp, start = 25.dp, bottom = 0.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White)) {
                    append("Starter Song - ")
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
                StartSongButton()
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
fun StartSongButton() {
    Row() {
        Button(onClick = {songStarting = true},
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