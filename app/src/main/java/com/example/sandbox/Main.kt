package com.example.sandbox

fun scoreMatch(buts: Int, passesReussies: Int, tirsCadres: Int): Int {
    return buts * 100 + passesReussies * 5 + tirsCadres * 15
}

fun main() {
    val equipe = "FC CodeScope SDK 37"
    println("Initialisation de " + equipe)

    var totalPoints = 0
    for (miTemps in 1..2) {
        val buts = miTemps + 1
        val note = scoreMatch(buts, 24, 6)
        totalPoints = totalPoints + note
        println("Mi-temps " + miTemps + " -> Note : " + note)
    }

    if (totalPoints >= 600) {
        println("Victoire éclatante ! Total = " + totalPoints)
    } else {
        println("Match serré. Total = " + totalPoints)
    }
}