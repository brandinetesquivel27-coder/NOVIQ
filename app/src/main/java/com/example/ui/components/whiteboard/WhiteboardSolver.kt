package com.example.ui.components.whiteboard

import com.example.data.model.PizarraSubject
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class SolverFieldSpec(
    val key: String,
    val label: String,
    val unit: String = "",
    val defaultValue: String = "1"
)

data class FormulaSolverPreset(
    val id: String,
    val subject: PizarraSubject,
    val title: String,
    val formulaExpression: String,
    val fields: List<SolverFieldSpec>,
    val solveFn: (Map<String, Double>) -> SolverResult
)

data class SolverResult(
    val formulaTitle: String,
    val originalFormula: String,
    val substitutedExpression: String,
    val steps: List<String>,
    val finalAnswer: String
)

object WhiteboardSolverCatalog {

    private fun fmt(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Indefinido"
        val rounded = kotlin.math.round(v * 1000.0) / 1000.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 1e-6) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.3f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    val presets: List<FormulaSolverPreset> = listOf(
        // ==================== MATEMÁTICA ====================
        FormulaSolverPreset(
            id = "math_linear",
            subject = PizarraSubject.MATEMATICA,
            title = "Ecuación lineal (ax + b = c)",
            formulaExpression = "ax + b = c  ⇒  x = (c - b) / a",
            fields = listOf(
                SolverFieldSpec("a", "Coeficiente a", "", "2"),
                SolverFieldSpec("b", "Término b", "", "5"),
                SolverFieldSpec("c", "Resultado c", "", "17")
            )
        ) { vals ->
            val a = vals["a"] ?: 2.0
            val b = vals["b"] ?: 5.0
            val c = vals["c"] ?: 17.0
            if (abs(a) < 1e-9) {
                SolverResult(
                    formulaTitle = "Ecuación lineal",
                    originalFormula = "ax + b = c",
                    substitutedExpression = "0·x + ${fmt(b)} = ${fmt(c)}",
                    steps = listOf(
                        "1. Sustituimos a = 0, b = ${fmt(b)}, c = ${fmt(c)}.",
                        "2. Como a = 0 no se puede dividir entre cero."
                    ),
                    finalAnswer = if (abs(b - c) < 1e-9) "Infinitas soluciones" else "Sin solución real"
                )
            } else {
                val rhs = c - b
                val x = rhs / a
                SolverResult(
                    formulaTitle = "Ecuación lineal",
                    originalFormula = "ax + b = c",
                    substitutedExpression = "${fmt(a)}x + ${fmt(b)} = ${fmt(c)}",
                    steps = listOf(
                        "1. Sustituimos valores: ${fmt(a)}x + ${fmt(b)} = ${fmt(c)}",
                        "2. Pasamos b al segundo miembro: ${fmt(a)}x = ${fmt(c)} - (${fmt(b)}) = ${fmt(rhs)}",
                        "3. Dividimos entre a: x = ${fmt(rhs)} / ${fmt(a)} = ${fmt(x)}"
                    ),
                    finalAnswer = "x = ${fmt(x)}"
                )
            }
        },
        FormulaSolverPreset(
            id = "math_quadratic",
            subject = PizarraSubject.MATEMATICA,
            title = "Ecuación cuadrática (ax² + bx + c = 0)",
            formulaExpression = "x = (-b ± √(b² - 4ac)) / (2a)",
            fields = listOf(
                SolverFieldSpec("a", "a", "", "1"),
                SolverFieldSpec("b", "b", "", "-5"),
                SolverFieldSpec("c", "c", "", "6")
            )
        ) { vals ->
            val a = (vals["a"] ?: 1.0).let { if (abs(it) < 1e-9) 1.0 else it }
            val b = vals["b"] ?: -5.0
            val c = vals["c"] ?: 6.0
            val disc = b * b - 4.0 * a * c
            val vx = -b / (2.0 * a)
            val vy = a * vx * vx + b * vx + c
            val steps = mutableListOf(
                "1. Identificamos: a = ${fmt(a)}, b = ${fmt(b)}, c = ${fmt(c)}",
                "2. Discriminante: Δ = (${fmt(b)})² - 4(${fmt(a)})(${fmt(c)}) = ${fmt(disc)}",
                "3. Vértice de la parábola: V(${fmt(vx)}, ${fmt(vy)})"
            )
            val ans = if (disc >= 0) {
                val root = sqrt(disc)
                val x1 = (-b + root) / (2.0 * a)
                val x2 = (-b - root) / (2.0 * a)
                steps.add("4. Aplicamos fórmula general: x = (${fmt(-b)} ± ${fmt(root)}) / ${fmt(2.0 * a)}")
                "x₁ = ${fmt(x1)},  x₂ = ${fmt(x2)}"
            } else {
                val realPart = -b / (2.0 * a)
                val imagPart = sqrt(-disc) / abs(2.0 * a)
                steps.add("4. Δ < 0: las raíces son complejas conjugadas.")
                "x = ${fmt(realPart)} ± ${fmt(imagPart)}i"
            }
            SolverResult(
                formulaTitle = "Ecuación cuadrática",
                originalFormula = "ax² + bx + c = 0",
                substitutedExpression = "${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0",
                steps = steps,
                finalAnswer = ans
            )
        },
        FormulaSolverPreset(
            id = "math_pythagoras",
            subject = PizarraSubject.MATEMATICA,
            title = "Teorema de Pitágoras (c = √(a² + b²))",
            formulaExpression = "c = √(a² + b²)",
            fields = listOf(
                SolverFieldSpec("a", "Cateto a", "u", "3"),
                SolverFieldSpec("b", "Cateto b", "u", "4")
            )
        ) { vals ->
            val a = abs(vals["a"] ?: 3.0)
            val b = abs(vals["b"] ?: 4.0)
            val sumSq = a * a + b * b
            val c = sqrt(sumSq)
            SolverResult(
                formulaTitle = "Teorema de Pitágoras",
                originalFormula = "c = √(a² + b²)",
                substitutedExpression = "c = √(${fmt(a)}² + ${fmt(b)}²)",
                steps = listOf(
                    "1. Elevamos cada cateto al cuadrado: ${fmt(a)}² = ${fmt(a * a)} y ${fmt(b)}² = ${fmt(b * b)}",
                    "2. Sumamos los cuadrados: ${fmt(a * a)} + ${fmt(b * b)} = ${fmt(sumSq)}",
                    "3. Extraemos la raíz cuadrada: c = √${fmt(sumSq)} = ${fmt(c)}"
                ),
                finalAnswer = "c = ${fmt(c)} u"
            )
        },
        FormulaSolverPreset(
            id = "math_arithmetic_prog",
            subject = PizarraSubject.MATEMATICA,
            title = "Progresión aritmética (aₙ y Sₙ)",
            formulaExpression = "aₙ = a₁ + (n - 1)·d  ;  Sₙ = n·(a₁ + aₙ)/2",
            fields = listOf(
                SolverFieldSpec("a1", "Primer término a₁", "", "4"),
                SolverFieldSpec("d", "Diferencia d", "", "3"),
                SolverFieldSpec("n", "Posición n", "", "10")
            )
        ) { vals ->
            val a1 = vals["a1"] ?: 4.0
            val d = vals["d"] ?: 3.0
            val n = (vals["n"] ?: 10.0).coerceAtLeast(1.0)
            val an = a1 + (n - 1.0) * d
            val sn = n * (a1 + an) / 2.0
            SolverResult(
                formulaTitle = "Progresión aritmética",
                originalFormula = "aₙ = a₁ + (n - 1)·d",
                substitutedExpression = "aₙ = ${fmt(a1)} + (${fmt(n)} - 1)·(${fmt(d)})",
                steps = listOf(
                    "1. Calculamos el término general: (${fmt(n)} - 1)·(${fmt(d)}) = ${fmt((n - 1.0) * d)}",
                    "2. Sumamos al primer término: aₙ = ${fmt(a1)} + ${fmt((n - 1.0) * d)} = ${fmt(an)}",
                    "3. Suma de los n términos: Sₙ = ${fmt(n)}·(${fmt(a1)} + ${fmt(an)}) / 2 = ${fmt(sn)}"
                ),
                finalAnswer = "aₙ = ${fmt(an)}  |  Sₙ = ${fmt(sn)}"
            )
        },
        FormulaSolverPreset(
            id = "math_trig_triangle",
            subject = PizarraSubject.MATEMATICA,
            title = "Trigonometría en triángulo rectángulo",
            formulaExpression = "CO = h·sen(θ)  ;  CA = h·cos(θ)",
            fields = listOf(
                SolverFieldSpec("h", "Hipotenusa h", "u", "10"),
                SolverFieldSpec("deg", "Ángulo θ", "°", "37")
            )
        ) { vals ->
            val h = abs(vals["h"] ?: 10.0)
            val deg = vals["deg"] ?: 37.0
            val rad = deg * PI / 180.0
            val co = h * sin(rad)
            val ca = h * cos(rad)
            SolverResult(
                formulaTitle = "Razones trigonométricas",
                originalFormula = "CO = h·sen(θ), CA = h·cos(θ)",
                substitutedExpression = "CO = ${fmt(h)}·sen(${fmt(deg)}°), CA = ${fmt(h)}·cos(${fmt(deg)}°)",
                steps = listOf(
                    "1. sen(${fmt(deg)}°) = ${fmt(sin(rad))} y cos(${fmt(deg)}°) = ${fmt(cos(rad))}",
                    "2. Cateto opuesto: CO = ${fmt(h)} × ${fmt(sin(rad))} = ${fmt(co)}",
                    "3. Cateto adyacente: CA = ${fmt(h)} × ${fmt(cos(rad))} = ${fmt(ca)}"
                ),
                finalAnswer = "CO = ${fmt(co)} u  |  CA = ${fmt(ca)} u"
            )
        },

        // ==================== FÍSICA ====================
        FormulaSolverPreset(
            id = "phys_mruv",
            subject = PizarraSubject.FISICA,
            title = "Cinemática MRUV (vf y d)",
            formulaExpression = "vf = v₀ + a·t  ;  d = v₀·t + ½·a·t²",
            fields = listOf(
                SolverFieldSpec("v0", "Velocidad inicial v₀", "m/s", "5"),
                SolverFieldSpec("a", "Aceleración a", "m/s²", "2"),
                SolverFieldSpec("t", "Tiempo t", "s", "6")
            )
        ) { vals ->
            val v0 = vals["v0"] ?: 5.0
            val a = vals["a"] ?: 2.0
            val t = (vals["t"] ?: 6.0).coerceAtLeast(0.0)
            val vf = v0 + a * t
            val d = v0 * t + 0.5 * a * t * t
            SolverResult(
                formulaTitle = "Cinemática MRUV",
                originalFormula = "vf = v₀ + a·t  ;  d = v₀·t + ½·a·t²",
                substitutedExpression = "vf = ${fmt(v0)} + (${fmt(a)})(${fmt(t)})  |  d = (${fmt(v0)})(${fmt(t)}) + 0.5(${fmt(a)})(${fmt(t)})²",
                steps = listOf(
                    "1. Velocidad final: vf = ${fmt(v0)} + ${fmt(a * t)} = ${fmt(vf)} m/s",
                    "2. Primer término de distancia: v₀·t = ${fmt(v0 * t)} m",
                    "3. Término acelerado: ½·a·t² = 0.5 × ${fmt(a)} × ${fmt(t * t)} = ${fmt(0.5 * a * t * t)} m",
                    "4. Distancia total: d = ${fmt(v0 * t)} + ${fmt(0.5 * a * t * t)} = ${fmt(d)} m"
                ),
                finalAnswer = "vf = ${fmt(vf)} m/s  |  d = ${fmt(d)} m"
            )
        },
        FormulaSolverPreset(
            id = "phys_newton",
            subject = PizarraSubject.FISICA,
            title = "2.ª Ley de Newton (F = m·a)",
            formulaExpression = "F = m · a",
            fields = listOf(
                SolverFieldSpec("m", "Masa m", "kg", "12"),
                SolverFieldSpec("a", "Aceleración a", "m/s²", "3.5")
            )
        ) { vals ->
            val m = abs(vals["m"] ?: 12.0)
            val a = vals["a"] ?: 3.5
            val f = m * a
            SolverResult(
                formulaTitle = "Segunda Ley de Newton",
                originalFormula = "F = m · a",
                substitutedExpression = "F = ${fmt(m)} kg · ${fmt(a)} m/s²",
                steps = listOf(
                    "1. Verificamos unidades del SI: masa en kg (${fmt(m)}) y aceleración en m/s² (${fmt(a)}).",
                    "2. Multiplicamos F = ${fmt(m)} × ${fmt(a)} = ${fmt(f)} N."
                ),
                finalAnswer = "F = ${fmt(f)} N"
            )
        },
        FormulaSolverPreset(
            id = "phys_energy",
            subject = PizarraSubject.FISICA,
            title = "Energía mecánica (Ec + Ep)",
            formulaExpression = "Em = ½·m·v² + m·g·h  (g = 9.8 m/s²)",
            fields = listOf(
                SolverFieldSpec("m", "Masa m", "kg", "4"),
                SolverFieldSpec("v", "Rapidez v", "m/s", "6"),
                SolverFieldSpec("h", "Altura h", "m", "5")
            )
        ) { vals ->
            val m = abs(vals["m"] ?: 4.0)
            val v = vals["v"] ?: 6.0
            val h = vals["h"] ?: 5.0
            val g = 9.8
            val ec = 0.5 * m * v * v
            val ep = m * g * h
            val em = ec + ep
            SolverResult(
                formulaTitle = "Energía Mecánica",
                originalFormula = "Em = ½·m·v² + m·g·h",
                substitutedExpression = "Em = 0.5(${fmt(m)})(${fmt(v)})² + (${fmt(m)})(9.8)(${fmt(h)})",
                steps = listOf(
                    "1. Energía cinética: Ec = 0.5 × ${fmt(m)} × ${fmt(v * v)} = ${fmt(ec)} J",
                    "2. Energía potencial: Ep = ${fmt(m)} × 9.8 × ${fmt(h)} = ${fmt(ep)} J",
                    "3. Sumamos ambas energías: Em = ${fmt(ec)} + ${fmt(ep)} = ${fmt(em)} J"
                ),
                finalAnswer = "Em = ${fmt(em)} J (Ec=${fmt(ec)} J, Ep=${fmt(ep)} J)"
            )
        },
        FormulaSolverPreset(
            id = "phys_ohm",
            subject = PizarraSubject.FISICA,
            title = "Ley de Ohm (V = I · R)",
            formulaExpression = "V = I · R  ;  Potencia P = V · I",
            fields = listOf(
                SolverFieldSpec("i", "Corriente I", "A", "2.5"),
                SolverFieldSpec("r", "Resistencia R", "Ω", "40")
            )
        ) { vals ->
            val i = vals["i"] ?: 2.5
            val r = abs(vals["r"] ?: 40.0)
            val v = i * r
            val p = v * i
            SolverResult(
                formulaTitle = "Ley de Ohm",
                originalFormula = "V = I · R",
                substitutedExpression = "V = (${fmt(i)} A) · (${fmt(r)} Ω)",
                steps = listOf(
                    "1. Calculamos el voltaje: V = ${fmt(i)} × ${fmt(r)} = ${fmt(v)} V",
                    "2. Potencia eléctrica disipada: P = V·I = ${fmt(v)} × ${fmt(i)} = ${fmt(p)} W"
                ),
                finalAnswer = "V = ${fmt(v)} V  |  P = ${fmt(p)} W"
            )
        },
        FormulaSolverPreset(
            id = "phys_snell",
            subject = PizarraSubject.FISICA,
            title = "Óptica · Ley de Snell (Refracción)",
            formulaExpression = "n₁ · sen(θ₁) = n₂ · sen(θ₂)",
            fields = listOf(
                SolverFieldSpec("n1", "Índice n₁", "", "1.0"),
                SolverFieldSpec("theta1", "Ángulo θ₁", "°", "45"),
                SolverFieldSpec("n2", "Índice n₂", "", "1.5")
            )
        ) { vals ->
            val n1 = abs(vals["n1"] ?: 1.0)
            val th1 = vals["theta1"] ?: 45.0
            val n2 = abs(vals["n2"] ?: 1.5).coerceAtLeast(0.01)
            val ratio = (n1 * sin(th1 * PI / 180.0)) / n2
            if (abs(ratio) > 1.0) {
                SolverResult(
                    formulaTitle = "Ley de Snell",
                    originalFormula = "n₁·sen(θ₁) = n₂·sen(θ₂)",
                    substitutedExpression = "${fmt(n1)}·sen(${fmt(th1)}°) = ${fmt(n2)}·sen(θ₂)",
                    steps = listOf(
                        "1. Calculamos sen(θ₂) = ${fmt(ratio)}.",
                        "2. Como |sen(θ₂)| > 1 ocurre reflexión interna total."
                    ),
                    finalAnswer = "Reflexión interna total"
                )
            } else {
                val th2 = asin(ratio) * 180.0 / PI
                SolverResult(
                    formulaTitle = "Ley de Snell",
                    originalFormula = "n₁·sen(θ₁) = n₂·sen(θ₂)",
                    substitutedExpression = "sen(θ₂) = (${fmt(n1)} · sen(${fmt(th1)}°)) / ${fmt(n2)}",
                    steps = listOf(
                        "1. Calculamos n₁·sen(θ₁) = ${fmt(n1 * sin(th1 * PI / 180.0))}",
                        "2. Dividimos entre n₂: sen(θ₂) = ${fmt(ratio)}",
                        "3. Aplicamos arcoseno: θ₂ = arcsen(${fmt(ratio)}) = ${fmt(th2)}°"
                    ),
                    finalAnswer = "θ₂ = ${fmt(th2)}°"
                )
            }
        },

        // ==================== QUÍMICA ====================
        FormulaSolverPreset(
            id = "chem_moles",
            subject = PizarraSubject.QUIMICA,
            title = "Cantidad de sustancia (n = m / M)",
            formulaExpression = "n = m / M  (moles)",
            fields = listOf(
                SolverFieldSpec("m", "Masa de muestra m", "g", "36"),
                SolverFieldSpec("mm", "Masa molar M", "g/mol", "18")
            )
        ) { vals ->
            val m = abs(vals["m"] ?: 36.0)
            val mm = abs(vals["mm"] ?: 18.0).coerceAtLeast(1e-6)
            val n = m / mm
            SolverResult(
                formulaTitle = "Cálculo de moles",
                originalFormula = "n = m / M",
                substitutedExpression = "n = ${fmt(m)} g / ${fmt(mm)} g/mol",
                steps = listOf(
                    "1. Identificamos la masa m = ${fmt(m)} g y la masa molar M = ${fmt(mm)} g/mol.",
                    "2. Dividimos n = ${fmt(m)} / ${fmt(mm)} = ${fmt(n)} mol."
                ),
                finalAnswer = "n = ${fmt(n)} mol"
            )
        },
        FormulaSolverPreset(
            id = "chem_molarity",
            subject = PizarraSubject.QUIMICA,
            title = "Molaridad de disolución (M = n / V)",
            formulaExpression = "M = n / V  (mol/L)",
            fields = listOf(
                SolverFieldSpec("n", "Moles de soluto n", "mol", "0.75"),
                SolverFieldSpec("v", "Volumen V", "L", "1.5")
            )
        ) { vals ->
            val n = abs(vals["n"] ?: 0.75)
            val v = abs(vals["v"] ?: 1.5).coerceAtLeast(1e-6)
            val molarity = n / v
            SolverResult(
                formulaTitle = "Molaridad",
                originalFormula = "M = n / V",
                substitutedExpression = "M = ${fmt(n)} mol / ${fmt(v)} L",
                steps = listOf(
                    "1. Verificamos que el volumen esté en litros: V = ${fmt(v)} L.",
                    "2. Calculamos M = ${fmt(n)} / ${fmt(v)} = ${fmt(molarity)} mol/L."
                ),
                finalAnswer = "M = ${fmt(molarity)} M"
            )
        },
        FormulaSolverPreset(
            id = "chem_dilution",
            subject = PizarraSubject.QUIMICA,
            title = "Dilución química (C₁·V₁ = C₂·V₂)",
            formulaExpression = "C₁ · V₁ = C₂ · V₂  ⇒  C₂ = (C₁ · V₁) / V₂",
            fields = listOf(
                SolverFieldSpec("c1", "Concentración inicial C₁", "M", "2.0"),
                SolverFieldSpec("v1", "Volumen inicial V₁", "mL", "100"),
                SolverFieldSpec("v2", "Volumen final V₂", "mL", "400")
            )
        ) { vals ->
            val c1 = abs(vals["c1"] ?: 2.0)
            val v1 = abs(vals["v1"] ?: 100.0)
            val v2 = abs(vals["v2"] ?: 400.0).coerceAtLeast(1e-6)
            val c2 = (c1 * v1) / v2
            SolverResult(
                formulaTitle = "Ley de dilución",
                originalFormula = "C₁ · V₁ = C₂ · V₂",
                substitutedExpression = "C₂ = (${fmt(c1)} · ${fmt(v1)}) / ${fmt(v2)}",
                steps = listOf(
                    "1. Producto inicial de moles relativos: C₁·V₁ = ${fmt(c1 * v1)}",
                    "2. Dividimos entre el volumen final V₂ = ${fmt(v2)} mL: C₂ = ${fmt(c2)} M"
                ),
                finalAnswer = "C₂ = ${fmt(c2)} M"
            )
        },
        FormulaSolverPreset(
            id = "chem_ph",
            subject = PizarraSubject.QUIMICA,
            title = "Escala de pH (pH = -log₁₀[H⁺])",
            formulaExpression = "pH = -log₁₀([H⁺])  ;  pOH = 14 - pH",
            fields = listOf(
                SolverFieldSpec("h", "Concentración [H⁺]", "M", "0.001")
            )
        ) { vals ->
            val h = abs(vals["h"] ?: 0.001).coerceAtLeast(1e-14)
            val ph = (-log10(h)).coerceIn(0.0, 14.0)
            val poh = 14.0 - ph
            val nature = when {
                ph < 6.95 -> "Ácida"
                ph > 7.05 -> "Básica / Alcalina"
                else -> "Neutra"
            }
            SolverResult(
                formulaTitle = "Cálculo de pH",
                originalFormula = "pH = -log₁₀([H⁺])",
                substitutedExpression = "pH = -log₁₀($h)",
                steps = listOf(
                    "1. Aplicamos logaritmo base 10: log₁₀($h) = ${fmt(log10(h))}",
                    "2. Cambiamos el signo: pH = ${fmt(ph)}",
                    "3. Calculamos pOH = 14 - ${fmt(ph)} = ${fmt(poh)} (disolución $nature)"
                ),
                finalAnswer = "pH = ${fmt(ph)}  |  pOH = ${fmt(poh)} ($nature)"
            )
        },
        FormulaSolverPreset(
            id = "chem_ideal_gas",
            subject = PizarraSubject.QUIMICA,
            title = "Gases ideales (P·V = n·R·T)",
            formulaExpression = "P = (n · R · T) / V  (R = 0.0821 atm·L/mol·K)",
            fields = listOf(
                SolverFieldSpec("n", "Moles n", "mol", "2"),
                SolverFieldSpec("t", "Temperatura T", "K", "300"),
                SolverFieldSpec("v", "Volumen V", "L", "24.63")
            )
        ) { vals ->
            val n = abs(vals["n"] ?: 2.0)
            val t = abs(vals["t"] ?: 300.0)
            val v = abs(vals["v"] ?: 24.63).coerceAtLeast(1e-6)
            val r = 0.0821
            val p = (n * r * t) / v
            SolverResult(
                formulaTitle = "Ecuación de gases ideales",
                originalFormula = "P·V = n·R·T",
                substitutedExpression = "P = (${fmt(n)} · 0.0821 · ${fmt(t)}) / ${fmt(v)}",
                steps = listOf(
                    "1. Multiplicamos n·R·T = ${fmt(n)} × 0.0821 × ${fmt(t)} = ${fmt(n * r * t)} atm·L",
                    "2. Dividimos entre el volumen V = ${fmt(v)} L: P = ${fmt(p)} atm"
                ),
                finalAnswer = "P = ${fmt(p)} atm"
            )
        },
        // ==================== MATEMÁTICA (EXTRA) ====================
        FormulaSolverPreset(
            id = "math_system_2x2",
            subject = PizarraSubject.MATEMATICA,
            title = "Sistema lineal 2×2 (Cramer)",
            formulaExpression = "a₁x + b₁y = c₁ ; a₂x + b₂y = c₂",
            fields = listOf(
                SolverFieldSpec("a1", "a₁", "", "2"),
                SolverFieldSpec("b1", "b₁", "", "1"),
                SolverFieldSpec("c1", "c₁", "", "5"),
                SolverFieldSpec("a2", "a₂", "", "1"),
                SolverFieldSpec("b2", "b₂", "", "-1"),
                SolverFieldSpec("c2", "c₂", "", "1")
            )
        ) { vals ->
            val a1 = vals["a1"] ?: 2.0; val b1 = vals["b1"] ?: 1.0; val c1 = vals["c1"] ?: 5.0
            val a2 = vals["a2"] ?: 1.0; val b2 = vals["b2"] ?: -1.0; val c2 = vals["c2"] ?: 1.0
            val det = a1 * b2 - a2 * b1
            if (abs(det) < 1e-9) {
                SolverResult(
                    formulaTitle = "Sistema lineal 2×2",
                    originalFormula = "Δ = a₁b₂ - a₂b₁",
                    substitutedExpression = "Δ = 0",
                    steps = listOf("1. El determinante principal es cero (rectas paralelas o coincidentes)."),
                    finalAnswer = "Sin solución única"
                )
            } else {
                val x = (c1 * b2 - c2 * b1) / det
                val y = (a1 * c2 - a2 * c1) / det
                SolverResult(
                    formulaTitle = "Sistema lineal 2×2",
                    originalFormula = "Regla de Cramer",
                    substitutedExpression = "Δ = (${fmt(a1)})(${fmt(b2)}) - (${fmt(a2)})(${fmt(b1)}) = ${fmt(det)}",
                    steps = listOf(
                        "1. Determinante principal: Δ = ${fmt(det)}",
                        "2. Δx = ${fmt(c1 * b2 - c2 * b1)} → x = Δx/Δ = ${fmt(x)}",
                        "3. Δy = ${fmt(a1 * c2 - a2 * c1)} → y = Δy/Δ = ${fmt(y)}"
                    ),
                    finalAnswer = "x = ${fmt(x)}  |  y = ${fmt(y)}"
                )
            }
        },
        FormulaSolverPreset(
            id = "math_distance",
            subject = PizarraSubject.MATEMATICA,
            title = "Distancia entre dos puntos",
            formulaExpression = "d = √((x₂ - x₁)² + (y₂ - y₁)²)",
            fields = listOf(
                SolverFieldSpec("x1", "x₁", "", "1"),
                SolverFieldSpec("y1", "y₁", "", "2"),
                SolverFieldSpec("x2", "x₂", "", "4"),
                SolverFieldSpec("y2", "y₂", "", "6")
            )
        ) { vals ->
            val dx = (vals["x2"] ?: 4.0) - (vals["x1"] ?: 1.0)
            val dy = (vals["y2"] ?: 6.0) - (vals["y1"] ?: 2.0)
            val d = sqrt(dx * dx + dy * dy)
            SolverResult(
                formulaTitle = "Distancia en el plano",
                originalFormula = "d = √((x₂-x₁)² + (y₂-y₁)²)",
                substitutedExpression = "d = √((${fmt(dx)})² + (${fmt(dy)})²)",
                steps = listOf(
                    "1. Δx = ${fmt(dx)}, Δy = ${fmt(dy)}",
                    "2. d² = ${fmt(dx * dx + dy * dy)} → d = ${fmt(d)}"
                ),
                finalAnswer = "d = ${fmt(d)} u"
            )
        },
        FormulaSolverPreset(
            id = "math_compound_interest",
            subject = PizarraSubject.MATEMATICA,
            title = "Interés compuesto (M = C·(1+r)ᵗ)",
            formulaExpression = "M = C · (1 + r/100)ᵗ",
            fields = listOf(
                SolverFieldSpec("c", "Capital C", "S/", "1000"),
                SolverFieldSpec("r", "Tasa anual r", "%", "8"),
                SolverFieldSpec("t", "Tiempo t", "años", "3")
            )
        ) { vals ->
            val c = abs(vals["c"] ?: 1000.0)
            val r = (vals["r"] ?: 8.0) / 100.0
            val t = (vals["t"] ?: 3.0).coerceAtLeast(0.0)
            val m = c * (1.0 + r).pow(t)
            SolverResult(
                formulaTitle = "Interés compuesto",
                originalFormula = "M = C · (1 + r/100)ᵗ",
                substitutedExpression = "M = ${fmt(c)} · (1 + ${fmt(r)})^${fmt(t)}",
                steps = listOf(
                    "1. Factor de crecimiento: (1 + ${fmt(r)})^${fmt(t)} = ${fmt((1.0 + r).pow(t))}",
                    "2. Monto final M = ${fmt(m)} | Interés ganado = ${fmt(m - c)}"
                ),
                finalAnswer = "M = S/ ${fmt(m)}"
            )
        },
        FormulaSolverPreset(
            id = "math_volumes_3d",
            subject = PizarraSubject.MATEMATICA,
            title = "Volumen de cilindro (V = π·r²·h)",
            formulaExpression = "V = π · r² · h  ;  A_total = 2π·r·(r + h)",
            fields = listOf(
                SolverFieldSpec("r", "Radio r", "cm", "4"),
                SolverFieldSpec("h", "Altura h", "cm", "10")
            )
        ) { vals ->
            val r = abs(vals["r"] ?: 4.0)
            val h = abs(vals["h"] ?: 10.0)
            val vol = PI * r * r * h
            val area = 2.0 * PI * r * (r + h)
            SolverResult(
                formulaTitle = "Cilindro circular recto",
                originalFormula = "V = π·r²·h",
                substitutedExpression = "V = π · (${fmt(r)})² · ${fmt(h)}",
                steps = listOf(
                    "1. Área de la base: A_b = π·${fmt(r * r)} = ${fmt(PI * r * r)} cm²",
                    "2. Volumen: V = A_b · h = ${fmt(vol)} cm³",
                    "3. Área total: A_t = ${fmt(area)} cm²"
                ),
                finalAnswer = "V = ${fmt(vol)} cm³  |  Aₜ = ${fmt(area)} cm²"
            )
        },
        // ==================== FÍSICA (EXTRA) ====================
        FormulaSolverPreset(
            id = "phys_free_fall",
            subject = PizarraSubject.FISICA,
            title = "Caída libre (h y vf)",
            formulaExpression = "vf = g·t  ;  h = ½·g·t²  (g = 9.8 m/s²)",
            fields = listOf(
                SolverFieldSpec("t", "Tiempo t", "s", "3")
            )
        ) { vals ->
            val t = (vals["t"] ?: 3.0).coerceAtLeast(0.0)
            val g = 9.8
            val vf = g * t
            val h = 0.5 * g * t * t
            SolverResult(
                formulaTitle = "Caída libre vertical",
                originalFormula = "vf = g·t ; h = ½·g·t²",
                substitutedExpression = "vf = 9.8·${fmt(t)}  |  h = 0.5·9.8·(${fmt(t)})²",
                steps = listOf(
                    "1. Velocidad final al impactar: vf = ${fmt(vf)} m/s",
                    "2. Altura recorrida: h = ${fmt(h)} m"
                ),
                finalAnswer = "vf = ${fmt(vf)} m/s  |  h = ${fmt(h)} m"
            )
        },
        FormulaSolverPreset(
            id = "phys_work_power",
            subject = PizarraSubject.FISICA,
            title = "Trabajo y Potencia (W y P)",
            formulaExpression = "W = F·d·cos(θ)  ;  P = W / t",
            fields = listOf(
                SolverFieldSpec("f", "Fuerza F", "N", "50"),
                SolverFieldSpec("d", "Distancia d", "m", "12"),
                SolverFieldSpec("theta", "Ángulo θ", "°", "0"),
                SolverFieldSpec("t", "Tiempo t", "s", "6")
            )
        ) { vals ->
            val f = vals["f"] ?: 50.0; val d = vals["d"] ?: 12.0
            val th = (vals["theta"] ?: 0.0) * PI / 180.0
            val t = (vals["t"] ?: 6.0).coerceAtLeast(1e-6)
            val w = f * d * cos(th)
            val p = w / t
            SolverResult(
                formulaTitle = "Trabajo y Potencia",
                originalFormula = "W = F·d·cos(θ) ; P = W/t",
                substitutedExpression = "W = ${fmt(f)}·${fmt(d)}·cos(${fmt(vals["theta"] ?: 0.0)}°)",
                steps = listOf(
                    "1. Trabajo mecánico: W = ${fmt(w)} J",
                    "2. Potencia media: P = ${fmt(w)} / ${fmt(t)} = ${fmt(p)} W"
                ),
                finalAnswer = "W = ${fmt(w)} J  |  P = ${fmt(p)} W"
            )
        },
        FormulaSolverPreset(
            id = "phys_waves",
            subject = PizarraSubject.FISICA,
            title = "Ondas mecánicas (v = λ · f)",
            formulaExpression = "v = λ · f  ;  T = 1 / f",
            fields = listOf(
                SolverFieldSpec("lambda", "Longitud de onda λ", "m", "2.5"),
                SolverFieldSpec("freq", "Frecuencia f", "Hz", "4")
            )
        ) { vals ->
            val l = abs(vals["lambda"] ?: 2.5)
            val f = abs(vals["freq"] ?: 4.0).coerceAtLeast(1e-6)
            val v = l * f
            val period = 1.0 / f
            SolverResult(
                formulaTitle = "Propagación de ondas",
                originalFormula = "v = λ · f",
                substitutedExpression = "v = ${fmt(l)} m · ${fmt(f)} Hz",
                steps = listOf(
                    "1. Rapidez de propagación: v = ${fmt(v)} m/s",
                    "2. Periodo: T = 1 / ${fmt(f)} = ${fmt(period)} s"
                ),
                finalAnswer = "v = ${fmt(v)} m/s  |  T = ${fmt(period)} s"
            )
        },
        // ==================== QUÍMICA (EXTRA) ====================
        FormulaSolverPreset(
            id = "chem_boyle",
            subject = PizarraSubject.QUIMICA,
            title = "Ley de Boyle (P₁·V₁ = P₂·V₂)",
            formulaExpression = "P₂ = (P₁ · V₁) / V₂  (T constante)",
            fields = listOf(
                SolverFieldSpec("p1", "Presión inicial P₁", "atm", "2"),
                SolverFieldSpec("v1", "Volumen inicial V₁", "L", "6"),
                SolverFieldSpec("v2", "Volumen final V₂", "L", "4")
            )
        ) { vals ->
            val p1 = abs(vals["p1"] ?: 2.0); val v1 = abs(vals["v1"] ?: 6.0)
            val v2 = abs(vals["v2"] ?: 4.0).coerceAtLeast(1e-6)
            val p2 = (p1 * v1) / v2
            SolverResult(
                formulaTitle = "Ley de Boyle-Mariotte",
                originalFormula = "P₁·V₁ = P₂·V₂",
                substitutedExpression = "P₂ = (${fmt(p1)} · ${fmt(v1)}) / ${fmt(v2)}",
                steps = listOf(
                    "1. Producto isotérmico: P₁·V₁ = ${fmt(p1 * v1)} atm·L",
                    "2. Despejamos P₂ = ${fmt(p2)} atm"
                ),
                finalAnswer = "P₂ = ${fmt(p2)} atm"
            )
        },
        FormulaSolverPreset(
            id = "chem_density",
            subject = PizarraSubject.QUIMICA,
            title = "Densidad (ρ = m / V)",
            formulaExpression = "ρ = m / V",
            fields = listOf(
                SolverFieldSpec("m", "Masa m", "g", "158"),
                SolverFieldSpec("v", "Volumen V", "cm³", "20")
            )
        ) { vals ->
            val m = abs(vals["m"] ?: 158.0)
            val v = abs(vals["v"] ?: 20.0).coerceAtLeast(1e-6)
            val d = m / v
            SolverResult(
                formulaTitle = "Densidad de la materia",
                originalFormula = "ρ = m / V",
                substitutedExpression = "ρ = ${fmt(m)} g / ${fmt(v)} cm³",
                steps = listOf("1. Dividimos masa entre volumen: ρ = ${fmt(d)} g/cm³."),
                finalAnswer = "ρ = ${fmt(d)} g/cm³"
            )
        },
        FormulaSolverPreset(
            id = "chem_yield",
            subject = PizarraSubject.QUIMICA,
            title = "Rendimiento porcentual (%R)",
            formulaExpression = "%R = (Rend. real / Rend. teórico) × 100",
            fields = listOf(
                SolverFieldSpec("real", "Masa real", "g", "42"),
                SolverFieldSpec("theo", "Masa teórica", "g", "50")
            )
        ) { vals ->
            val real = abs(vals["real"] ?: 42.0)
            val theo = abs(vals["theo"] ?: 50.0).coerceAtLeast(1e-6)
            val pct = (real / theo) * 100.0
            SolverResult(
                formulaTitle = "Rendimiento porcentual",
                originalFormula = "%R = (m_real / m_teórica) × 100",
                substitutedExpression = "%R = (${fmt(real)} / ${fmt(theo)}) × 100",
                steps = listOf("1. Relación: ${fmt(real / theo)} → ×100 = ${fmt(pct)}%"),
                finalAnswer = "%R = ${fmt(pct)} %"
            )
        },
        // ==================== BIOLOGÍA ====================
        FormulaSolverPreset(
            id = "bio_bmi",
            subject = PizarraSubject.BIOLOGIA,
            title = "Índice de Masa Corporal (IMC)",
            formulaExpression = "IMC = peso / estatura²  (kg/m²)",
            fields = listOf(
                SolverFieldSpec("peso", "Masa corporal", "kg", "62"),
                SolverFieldSpec("est", "Estatura", "m", "1.68")
            )
        ) { vals ->
            val w = abs(vals["peso"] ?: 62.0)
            val h = abs(vals["est"] ?: 1.68).coerceAtLeast(0.5)
            val bmi = w / (h * h)
            val cat = when {
                bmi < 18.5 -> "Bajo peso"
                bmi < 25.0 -> "Saludable"
                bmi < 30.0 -> "Sobrepeso"
                else -> "Obesidad"
            }
            SolverResult(
                formulaTitle = "Índice de Masa Corporal",
                originalFormula = "IMC = m / h²",
                substitutedExpression = "IMC = ${fmt(w)} / (${fmt(h)})²",
                steps = listOf(
                    "1. Estatura al cuadrado: ${fmt(h)}² = ${fmt(h * h)} m²",
                    "2. IMC = ${fmt(w)} / ${fmt(h * h)} = ${fmt(bmi)} kg/m² ($cat)"
                ),
                finalAnswer = "IMC = ${fmt(bmi)} kg/m² ($cat)"
            )
        },
        FormulaSolverPreset(
            id = "bio_hardy_weinberg",
            subject = PizarraSubject.BIOLOGIA,
            title = "Equilibrio de Hardy-Weinberg",
            formulaExpression = "p + q = 1  ;  p² + 2pq + q² = 1",
            fields = listOf(
                SolverFieldSpec("q", "Frecuencia alelo recesivo (q)", "", "0.3")
            )
        ) { vals ->
            val q = (vals["q"] ?: 0.3).coerceIn(0.0, 1.0)
            val p = 1.0 - q
            val aaDom = p * p
            val het = 2.0 * p * q
            val aaRec = q * q
            SolverResult(
                formulaTitle = "Equilibrio de Hardy-Weinberg",
                originalFormula = "p² + 2pq + q² = 1",
                substitutedExpression = "p = 1 - ${fmt(q)} = ${fmt(p)}",
                steps = listOf(
                    "1. Homocigotos dominantes (p²): ${fmt(aaDom * 100)}%",
                    "2. Heterocigotos (2pq): ${fmt(het * 100)}%",
                    "3. Homocigotos recesivos (q²): ${fmt(aaRec * 100)}%"
                ),
                finalAnswer = "AA ${fmt(aaDom * 100)}% | Aa ${fmt(het * 100)}% | aa ${fmt(aaRec * 100)}%"
            )
        },
        FormulaSolverPreset(
            id = "bio_pop_density",
            subject = PizarraSubject.BIOLOGIA,
            title = "Densidad poblacional (D = N / A)",
            formulaExpression = "D = N individuos / Área",
            fields = listOf(
                SolverFieldSpec("n", "Individuos N", "ind", "420"),
                SolverFieldSpec("area", "Área", "km²", "35")
            )
        ) { vals ->
            val n = abs(vals["n"] ?: 420.0)
            val area = abs(vals["area"] ?: 35.0).coerceAtLeast(1e-6)
            val d = n / area
            SolverResult(
                formulaTitle = "Densidad poblacional ecológica",
                originalFormula = "D = N / A",
                substitutedExpression = "D = ${fmt(n)} ind / ${fmt(area)} km²",
                steps = listOf("1. Dividimos población total entre superficie: D = ${fmt(d)} ind/km²."),
                finalAnswer = "D = ${fmt(d)} ind/km²"
            )
        },
        FormulaSolverPreset(
            id = "bio_trophic_efficiency",
            subject = PizarraSubject.BIOLOGIA,
            title = "Regla del 10% (Flujo de energía)",
            formulaExpression = "E_nivel = E_productor × 0.10ⁿ",
            fields = listOf(
                SolverFieldSpec("e0", "Energía productores", "kcal", "10000"),
                SolverFieldSpec("n", "Saltos tróficos (n)", "", "2")
            )
        ) { vals ->
            val e0 = abs(vals["e0"] ?: 10000.0)
            val n = (vals["n"] ?: 2.0).coerceIn(0.0, 6.0)
            val eOut = e0 * 0.10.pow(n)
            SolverResult(
                formulaTitle = "Transferencia energética trófica",
                originalFormula = "Eₙ = E₀ × (0.10)ⁿ",
                substitutedExpression = "E = ${fmt(e0)} × 0.10^${fmt(n)}",
                steps = listOf(
                    "1. En cada nivel trófico solo se transfiere ~10% de la energía disponible.",
                    "2. Energía resultante: ${fmt(eOut)} kcal."
                ),
                finalAnswer = "E = ${fmt(eOut)} kcal"
            )
        }
    )

    fun presetsFor(subject: PizarraSubject): List<FormulaSolverPreset> =
        presets.filter { it.subject == subject }
}

/**
 * Pure offline expression evaluator for the built-in Basic/Scientific Calculator (zero AI).
 */
object NoviqCalculatorEvaluator {

    fun evaluate(rawExpression: String): Result<String> {
        val expr = rawExpression
            .trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", "pi")
            .replace(",", ".")
            .lowercase(Locale.US)
        if (expr.isBlank()) return Result.failure(IllegalArgumentException("Ingresa una operación."))
        return runCatching {
            val parser = Parser(expr)
            val value = parser.parseExpression()
            if (parser.hasRemaining()) {
                throw IllegalArgumentException("Expresión incompleta cerca de '${parser.peekChar()}'")
            }
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Operación matemática indefinida")
            }
            formatNumber(value)
        }
    }

    private fun formatNumber(value: Double): String {
        val rounded = kotlin.math.round(value * 1_000_000.0) / 1_000_000.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 1e-9) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.6f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun hasRemaining(): Boolean {
            skipWhitespace()
            return pos < input.length
        }

        fun peekChar(): Char = if (pos < input.length) input[pos] else ' '

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun eat(ch: Char): Boolean {
            skipWhitespace()
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                when {
                    eat('*') -> x *= parsePower()
                    eat('/') -> {
                        val d = parsePower()
                        if (abs(d) < 1e-12) throw ArithmeticException("División entre cero")
                        x /= d
                    }
                    eat('%') -> {
                        val d = parsePower()
                        if (abs(d) < 1e-12) throw ArithmeticException("Módulo entre cero")
                        x %= d
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseFactor()
            return if (eat('^')) base.pow(parsePower()) else base
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()
            skipWhitespace()
            val startPos = pos
            return when {
                eat('(') -> {
                    val v = parseExpression()
                    if (!eat(')')) throw IllegalArgumentException("Falta paréntesis ')'")
                    v
                }
                pos < input.length && (input[pos].isDigit() || input[pos] == '.') -> {
                    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                    input.substring(startPos, pos).toDouble()
                }
                pos < input.length && input[pos].isLetter() -> {
                    while (pos < input.length && input[pos].isLetter()) pos++
                    val name = input.substring(startPos, pos)
                    when (name) {
                        "pi" -> PI
                        "e" -> kotlin.math.E
                        else -> {
                            val arg = if (eat('(')) {
                                val v = parseExpression()
                                if (!eat(')')) throw IllegalArgumentException("Falta ')' en $name")
                                v
                            } else {
                                parseFactor()
                            }
                            when (name) {
                                "sqrt", "raiz" -> {
                                    if (arg < 0) throw ArithmeticException("Raíz negativa")
                                    sqrt(arg)
                                }
                                "sin", "sen" -> sin(arg * PI / 180.0)
                                "cos" -> cos(arg * PI / 180.0)
                                "tan" -> tan(arg * PI / 180.0)
                                "log" -> log10(arg)
                                "ln" -> ln(arg)
                                "abs" -> abs(arg)
                                else -> throw IllegalArgumentException("Función desconocida: $name")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Carácter inesperado")
            }
        }
    }
}

data class ExpressionAnalysis(
    val cleanExpression: String,
    val isEquation: Boolean,
    val equationRoots: List<Double> = emptyList(),
    val equationSummary: String? = null,
    val valueAtSample: Double? = null,
    val derivativeAtSample: Double? = null,
    val integral0ToSample: Double? = null
)

/**
 * Real-time symbolic/numeric expression engine for Pizarra's interactive function plotter and equation solver.
 */
object WhiteboardExpressionEngine {

    fun normalizeExpression(raw: String): String = raw
        .trim()
        .replace('×', '*')
        .replace('·', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace("π", "pi")
        .replace("²", "^2")
        .replace("³", "^3")
        .replace(",", ".")
        .lowercase(Locale.US)

    fun formatValue(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Indef."
        val rounded = kotlin.math.round(value * 1000.0) / 1000.0
        val cleanZero = if (abs(rounded) < 1e-7) 0.0 else rounded
        return if (abs(cleanZero - cleanZero.toLong().toDouble()) < 1e-6) {
            cleanZero.toLong().toString()
        } else {
            String.format(Locale.US, "%.3f", cleanZero).trimEnd('0').trimEnd('.')
        }
    }

    fun evaluateAt(rawExpression: String, x: Double): Double? {
        val expr = normalizeExpression(rawExpression)
        if (expr.isBlank() || expr.contains('=')) return null
        return runCatching {
            val parser = ExprParser(expr, x)
            val v = parser.parseExpression()
            if (parser.hasRemaining() || v.isNaN() || v.isInfinite()) null else v
        }.getOrNull()
    }

    fun derivativeAt(rawExpression: String, x: Double): Double? {
        val h = 1e-4
        val fPlus = evaluateAt(rawExpression, x + h) ?: return null
        val fMinus = evaluateAt(rawExpression, x - h) ?: return null
        val slope = (fPlus - fMinus) / (2.0 * h)
        return if (slope.isNaN() || slope.isInfinite()) null else slope
    }

    fun integralSimpson(rawExpression: String, a: Double, b: Double, intervals: Int = 64): Double? {
        if (abs(b - a) < 1e-9) return 0.0
        val n = if (intervals % 2 == 0) intervals else intervals + 1
        val step = (b - a) / n
        val fStart = evaluateAt(rawExpression, a) ?: return null
        val fEnd = evaluateAt(rawExpression, b) ?: return null
        var sum = fStart + fEnd
        for (i in 1 until n) {
            val xi = a + i * step
            val fi = evaluateAt(rawExpression, xi) ?: return null
            sum += (if (i % 2 == 0) 2.0 else 4.0) * fi
        }
        val res = sum * step / 3.0
        return if (res.isNaN() || res.isInfinite()) null else res
    }

    fun findRealRoots(rawFunction: String, minX: Double = -20.0, maxX: Double = 20.0, step: Double = 0.25): List<Double> {
        val roots = mutableListOf<Double>()
        var prevX = minX
        var prevY = evaluateAt(rawFunction, prevX)
        var x = minX + step
        while (x <= maxX + 1e-6) {
            val curY = evaluateAt(rawFunction, x)
            val pY = prevY
            if (curY != null && abs(curY) < 1e-6) {
                if (roots.none { abs(it - x) < 0.02 }) roots.add(x)
            } else if (pY != null && curY != null && pY * curY < 0.0) {
                var lo = prevX
                var hi = x
                var flo: Double = pY
                repeat(28) {
                    val mid = 0.5 * (lo + hi)
                    val fmid = evaluateAt(rawFunction, mid) ?: return@repeat
                    if (flo * fmid <= 0.0) {
                        hi = mid
                    } else {
                        lo = mid
                        flo = fmid
                    }
                }
                val root = 0.5 * (lo + hi)
                if (roots.none { abs(it - root) < 0.02 }) {
                    roots.add(root)
                    if (roots.size >= 4) break
                }
            }
            prevX = x
            prevY = curY
            x += step
        }
        return roots
    }

    fun analyzeOrSolve(rawInput: String, xSample: Double = 1.0): Result<ExpressionAnalysis> {
        val normalized = normalizeExpression(rawInput)
        if (normalized.isBlank()) {
            return Result.failure(IllegalArgumentException("Escribe una función o ecuación."))
        }
        if (normalized.contains('=')) {
            val parts = normalized.split('=')
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                return Result.failure(IllegalArgumentException("Usa el formato f(x) = g(x), por ejemplo 2x - 6 = 0"))
            }
            val diffExpr = "(${parts[0]}) - (${parts[1]})"
            // Verify syntax works at sample
            val sampleCheck = evaluateAt(diffExpr, xSample)
                ?: evaluateAt(diffExpr, 0.0)
                ?: return Result.failure(IllegalArgumentException("Revisa la sintaxis de la ecuación."))
            val roots = findRealRoots(diffExpr)
            val summary = when {
                roots.isNotEmpty() -> roots.mapIndexed { idx, r ->
                    if (roots.size == 1) "x ≈ ${formatValue(r)}" else "x${idx + 1} ≈ ${formatValue(r)}"
                }.joinToString("  |  ")
                abs(sampleCheck) < 1e-6 -> "Identidad válida para todo x"
                else -> "Sin raíz real en [-20, 20]"
            }
            return Result.success(
                ExpressionAnalysis(
                    cleanExpression = diffExpr,
                    isEquation = true,
                    equationRoots = roots,
                    equationSummary = summary,
                    valueAtSample = evaluateAt(diffExpr, xSample),
                    derivativeAtSample = derivativeAt(diffExpr, xSample),
                    integral0ToSample = integralSimpson(diffExpr, 0.0, xSample)
                )
            )
        } else {
            val clean = normalized.removePrefix("f(x)=").removePrefix("y=").trim()
            val yVal = evaluateAt(clean, xSample) ?: evaluateAt(clean, 0.0)
                ?: return Result.failure(IllegalArgumentException("No pude evaluar '$rawInput'. Prueba con 0.5x^2 - 2 o sin(x)"))
            val roots = findRealRoots(clean, minX = -6.0, maxX = 6.0, step = 0.2)
            return Result.success(
                ExpressionAnalysis(
                    cleanExpression = clean,
                    isEquation = false,
                    equationRoots = roots,
                    equationSummary = null,
                    valueAtSample = yVal,
                    derivativeAtSample = derivativeAt(clean, xSample),
                    integral0ToSample = integralSimpson(clean, 0.0, xSample)
                )
            )
        }
    }

    private class ExprParser(private val input: String, private val xVal: Double) {
        private var pos = 0

        fun hasRemaining(): Boolean {
            skipWhitespace()
            return pos < input.length
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peekNonSpaceChar(): Char? {
            skipWhitespace()
            return if (pos < input.length) input[pos] else null
        }

        private fun eat(ch: Char): Boolean {
            skipWhitespace()
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                val next = peekNonSpaceChar()
                when {
                    eat('*') -> x *= parsePower()
                    eat('/') -> {
                        val d = parsePower()
                        if (abs(d) < 1e-12) throw ArithmeticException("División entre cero")
                        x /= d
                    }
                    eat('%') -> {
                        val d = parsePower()
                        if (abs(d) < 1e-12) throw ArithmeticException("Módulo entre cero")
                        x %= d
                    }
                    next == '(' || (next != null && next.isLetter()) -> {
                        // Implicit multiplication: e.g. 2x, 3(x+1), 2sin(x), x(x-1)
                        x *= parsePower()
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseFactor()
            return if (eat('^')) base.pow(parsePower()) else base
        }

        private fun parseFactor(): Double {
            if (eat('+')) return parseFactor()
            if (eat('-')) return -parseFactor()
            skipWhitespace()
            val startPos = pos
            return when {
                eat('(') -> {
                    val v = parseExpression()
                    if (!eat(')')) throw IllegalArgumentException("Falta ')'")
                    v
                }
                pos < input.length && (input[pos].isDigit() || input[pos] == '.') -> {
                    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                    input.substring(startPos, pos).toDouble()
                }
                pos < input.length && input[pos].isLetter() -> {
                    while (pos < input.length && input[pos].isLetter()) pos++
                    val name = input.substring(startPos, pos)
                    when {
                        name == "x" -> xVal
                        name == "pi" -> PI
                        name == "e" -> kotlin.math.E
                        name.length > 1 && name.startsWith("x") -> {
                            pos = startPos + 1
                            xVal
                        }
                        else -> {
                            val arg = if (eat('(')) {
                                val v = parseExpression()
                                if (!eat(')')) throw IllegalArgumentException("Falta ')' en $name")
                                v
                            } else {
                                parsePower()
                            }
                            when (name) {
                                "sqrt", "raiz" -> if (arg < 0) Double.NaN else sqrt(arg)
                                "sin", "sen" -> sin(arg)
                                "cos" -> cos(arg)
                                "tan" -> tan(arg)
                                "log" -> if (arg <= 0) Double.NaN else log10(arg)
                                "ln" -> if (arg <= 0) Double.NaN else ln(arg)
                                "abs" -> abs(arg)
                                else -> throw IllegalArgumentException("Función o símbolo desconocido: $name")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Token inesperado")
            }
        }
    }
}
