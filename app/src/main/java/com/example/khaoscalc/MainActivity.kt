package com.example.khaoscalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CalculatorApp()
        }
    }
}

// toggle positive negative sign
fun toggleSign(expr: String): String {
    if (expr.isEmpty()) return "−"
    if (expr == "−") return ""
    val lastChar = expr.last()
    if (lastChar in listOf('+', '−', '×', '÷', '*', '-', '/', '^', '(')) {
        return expr + "−"
    }
    var index = expr.length - 1
    while (index >= 0) {
        val c = expr[index]
        if (c in listOf('+', '−', '×', '÷', '*', '-', '/', '^', '(')) {
            break
        }
        index--
    }
    if (index >= 0 && expr[index] == '−') {
        val isUnary = index == 0 || (expr[index-1] in listOf('+', '−', '×', '÷', '*', '-', '/', '^', '('))
        if (isUnary) {
            return expr.substring(0, index) + expr.substring(index + 1)
        }
    }
    return expr.substring(0, index + 1) + "−" + expr.substring(index + 1)
}

// calc factorial using gamma func approx for big nums
fun factorial(n: Double): Double {
    if (n < 0.0) return Double.NaN
    if (n == 0.0 || n == 1.0) return 1.0
    val intN = n.toInt()
    if (intN.toDouble() == n) {
        var result = 1.0
        for (i in 2..intN) {
            result *= i
        }
        return result
    }
    return exp(ln(2 * PI * n) / 2 + n * (ln(n) - 1))
}

// parse string to result
fun evaluateExpression(expr: String): String {
    try {
        if (expr.isEmpty()) return ""
        
        // replace symbols so parser understands
        var parsed = expr.replace("×", "*").replace("−", "-").replace("÷", "/")
        parsed = parsed.replace("π", PI.toString())
        parsed = parsed.replace("e", E.toString())
        
        parsed = parsed.replace("sin⁻¹", "asin")
        parsed = parsed.replace("cos⁻¹", "acos")
        parsed = parsed.replace("tan⁻¹", "atan")
        
        return eval(parsed)
    } catch (e: Exception) {
        return "Error"
    }
}

// basic recursive descent parser for math
fun eval(str: String): String {
    return object : Any() {
        var pos = -1
        var ch = 0

        fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
            return x
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.code)) x += parseTerm()
                else if (eat('-'.code)) x -= parseTerm()
                else return x
            }
        }

        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.code)) x *= parseFactor()
                else if (eat('/'.code)) x /= parseFactor()
                else return x
            }
        }

        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                eat(')'.code)
            } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch >= 'a'.code && ch <= 'z'.code) {
                while (ch >= 'a'.code && ch <= 'z'.code) nextChar()
                val func = str.substring(startPos, pos)
                x = parseFactor()
                x = when (func) {
                    "sin" -> sin(Math.toRadians(x))
                    "cos" -> cos(Math.toRadians(x))
                    "tan" -> tan(Math.toRadians(x))
                    "asin" -> Math.toDegrees(asin(x))
                    "acos" -> Math.toDegrees(acos(x))
                    "atan" -> Math.toDegrees(atan(x))
                    "log" -> log10(x)
                    "ln" -> ln(x)
                    "sqrt" -> sqrt(x)
                    else -> throw RuntimeException("Unknown func: $func")
                }
            } else {
                throw RuntimeException("Unexpected: " + ch.toChar())
            }

            // handle factorials and percentages
            while (true) {
                if (eat('!'.code)) {
                    x = factorial(x)
                } else if (eat('%'.code)) {
                    x = x / 100.0
                } else {
                    break
                }
            }

            if (eat('^'.code)) x = x.pow(parseFactor())

            return x
        }
    }.parse().let {
        if (it.isNaN()) "Error"
        else if (it == it.toLong().toDouble()) it.toLong().toString()
        else String.format("%.8f", it).trimEnd('0').trimEnd('.')
    }
}

@Composable
fun CalculatorApp() {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var isSecondFunction by remember { mutableStateOf(false) } // keep track if 2nd button pressed

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        // top display area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF1E1E1E), shape = RoundedCornerShape(8.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expression,
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Light,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (result.isEmpty() && expression.isEmpty()) "0" else result,
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val is2nd = isSecondFunction
        
        // top scientific buttons
        val sciRows = listOf(
            listOf("2nd", if (is2nd) "sin⁻¹" else "sin", if (is2nd) "cos⁻¹" else "cos", if (is2nd) "tan⁻¹" else "tan", "(", ")"),
            listOf("log", "ln", "√", "x²", "xʸ", "DEL"),
            listOf("π", "e", "n!", "%", "±", "AC")
        )
        
        // bottom basic math buttons
        val numRows = listOf(
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "−"),
            listOf("0", ".", "=", "+")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            
            // loop thru scientific rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sciRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { char ->
                            // color setup for scientific
                            val bluishButtons = setOf("2nd", "sin", "cos", "tan", "sin⁻¹", "cos⁻¹", "tan⁻¹", "log", "ln", "√", "x²", "xʸ", "π", "e", "n!")
                            val bg = if (char == "2nd" && isSecondFunction) {
                                Color(0xFF2196F3)
                            } else if (char in bluishButtons) {
                                Color(0xFF283240)
                            } else {
                                Color(0xFF242424)
                            }
                            
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .background(bg, shape = RoundedCornerShape(4.dp))
                                    .clickable {
                                        when (char) {
                                            "2nd" -> { isSecondFunction = !isSecondFunction }
                                            "AC" -> { expression = ""; result = "" }
                                            "DEL" -> { if (expression.isNotEmpty()) expression = expression.dropLast(1) }
                                            "x²" -> { expression += "^2" }
                                            "xʸ" -> { expression += "^" }
                                            "√" -> { expression += "sqrt(" }
                                            "n!" -> { expression += "!" }
                                            "±" -> { expression = toggleSign(expression) }
                                            "sin", "cos", "tan", "log", "ln" -> { expression += "$char(" }
                                            "sin⁻¹", "cos⁻¹", "tan⁻¹" -> { expression += "$char(" }
                                            else -> { expression += char }
                                        }
                                    }
                            ) {
                                Text(text = char, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // loop thru num rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                numRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { char ->
                            // color equals button blue
                            val bg = when (char) {
                                "=" -> Color(0xFF2196F3)
                                else -> Color(0xFF242424) 
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .background(bg, shape = RoundedCornerShape(4.dp))
                                    .clickable {
                                        if (char == "=") {
                                            result = evaluateExpression(expression)
                                        } else {
                                            expression += char
                                        }
                                    }
                            ) {
                                Text(
                                    text = char,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
