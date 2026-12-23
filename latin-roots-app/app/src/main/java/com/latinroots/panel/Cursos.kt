package com.latinroots.panel

import java.time.LocalDate

data class Curso(
    val id: String,
    val d: Int,          // 0 = lunes ... 6 = domingo
    val n: String,       // nombre
    val h: String,       // horario
    val m: String,       // maestro
    val suc: String? = null,
    val f: LocalDate? = null, // fecha inicial (solo talleres con fecha)
    val g: LocalDate? = null, // fecha final
    val ini: LocalDate? = null, // fecha de inicio cambiada con el lápiz (solo cursos)
    val d0: Int = d // día de la semana original (0 = lunes)
)

object Cursos {
    private const val A = "8:00 a 10:00 pm"
    private const val B = "6:30 a 8:00 pm"

    val BASE = listOf(
        Curso("b0", 0, "Cumbia, Rancheras y más", A, "Alberto Soto"),
        Curso("b1", 0, "Salsa", B, "Miguel Medina"),
        Curso("b2", 1, "Cumbia Moderna", A, "Ever Padilla", "SUC DANCERS"),
        Curso("b3", 1, "Bachata", A, "Jesús Ortiz"),
        Curso("b4", 2, "Cumbia Moderna", A, "Ever Padilla"),
        Curso("b5", 2, "Bachata & Cumbia", B, "Miguel Medina"),
        Curso("b6", 3, "Baile para Posadas", A, "Bere Sandoval"),
        Curso("b7", 3, "Salsa/Bachata", A, "Jesús Ortiz"),
        Curso("b8", 5, "Salsa/Bachata", "12:00 a 2:00 pm", "Jesús Ortiz"),
        Curso("b9", 5, "Cumbia, Rancheras", "2:00 a 4:00 pm", "Bere Sandoval"),
        Curso("b10", 5, "Heels/Bachata", "2:00 a 4:00 pm", "Morena Narciso"),
        Curso("b11", 5, "Cumbia Moderna", "4:00 a 6:00 pm", "Ever Padilla"),
        Curso("b12", 6, "Cumbia, Rancheras", "11:00 am a 1:00 pm", "Rodrigo García"),
        Curso("b13", 6, "Rancheras, Pasito Satevo y cumbia", "1:00 a 3:00 pm", "Morena Narciso")
    )
}
