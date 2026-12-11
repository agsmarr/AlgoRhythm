package com.example.algorhythm

//Chord charts for the songs you can play. Each chord stays on screen for `secondsPerChord`.
//Only uses chords the app has chart pictures for (G, D, C, A).
//Keyed by the song name in songArray (SongSelection.kt).
class SongChart(val chords: Array<String>, val secondsPerChord: Int)

val songCharts: Map<String, SongChart> = mapOf(
    "Hot Cross Buns" to SongChart(chordArray, 5),
    "Brown Eyed Girl" to SongChart(arrayOf("G", "C", "G", "D", "G"), 2),
)

//Chord chart picture for a chord, or null if we don't have one
fun chordChartImage(chord: String): Int? = when (chord) {
    "G" -> R.drawable.g_chord
    "D" -> R.drawable.d_chord
    "C" -> R.drawable.c_chord
    "A" -> R.drawable.a_chord
    else -> null
}
