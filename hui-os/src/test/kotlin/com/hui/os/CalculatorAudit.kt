package com.hui.os

import androidx.compose.ui.geometry.Offset
import com.hui.apps.Calculator
import com.hui.apps.CalculatorState
import com.hui.os.ui.HuiPhoneRoot
import com.hui.os.ui.PhoneState
import com.hui.os.verify.HuiHeadlessHost
import com.hui.tokens.dimen.UiConfiguration
import java.io.File
import java.time.LocalDateTime
import javax.imageio.ImageIO

/**
 * Step 0 audit harness for the pre-existing Calculator (report only, bug team owns fixes).
 * State probes print observed evaluator semantics; UI scenarios drive the real
 * keypad through HuiHeadlessHost. Captures under build/calculator-audit/.
 * Re-run after the port: changed probe values mark superseded bugs.
 */
private val config = UiConfiguration.Pixel10Primary

private fun phone() = PhoneState(
    initiallyLocked = false,
    clock = { LocalDateTime.of(2026, 12, 14, 9, 41) },
).apply { system.removeAnimations = true }

private fun capture(dir: File, name: String, state: PhoneState, profile: UiConfiguration = config) {
    HuiHeadlessHost(profile.orientedWidthPx, profile.orientedHeightPx, profile.effectiveDensity, profile.fontScale) {
        HuiPhoneRoot(profile, state)
    }.use { host ->
        val time = 2_000_000_000L
        host.renderFrame(time)
        ImageIO.write(host.renderFrame(time + 1_000_000_000L), "PNG", File(dir, "$name.png"))
    }
    println("capture $name")
}

private fun probe(label: String, expr: String) {
    val observed = runCatching { Calculator.evaluate(expr).toString() }.getOrElse { "ERROR: ${it.message}" }
    println("PROBE $label [$expr] = $observed")
}

fun main() {
    val dir = File("build/calculator-audit").apply { mkdirs() }
    println("== Calculator Step 0 audit ==")

    // A. Evaluator semantics probes (observed values recorded verbatim).
    probe("precedence", "2+3*4")
    probe("power-right-assoc", "2^3^2")
    probe("unary-power", "-2^2")
    probe("percent-absolute", "50%")
    probe("percent-of-add", "200+10%")
    probe("percent-of-sub", "200-10%")
    probe("implicit-mult-paren", "2(3+4)")
    probe("implicit-mult-pi", "2π")
    probe("implicit-mult-number", "2sin(0)")
    probe("division-third", "1/3")
    probe("float-sum", "0.1+0.2")
    probe("sin-radians", "sin(π/2)")
    probe("sin-degrees-expected1", "sin(90)")
    probe("factorial", "5!")
    probe("factorial-overflow", "171!")
    probe("divide-zero", "1/0")
    probe("sqrt-negative", "sqrt(-1)")
    probe("log10", "log(100)")
    probe("ln-e", "ln(e)")
    probe("empty", "")
    probe("unclosed-paren", "((1+2)")
    probe("overflow", "10^400")
    probe("large-product", "123456789*9")
    probe("power-neg-exp", "2^-2")
    probe("chained-percent", "50%%")
    println("PROBE degrees-sin90 [sin(90) deg] = ${runCatching { Calculator.evaluate("sin(90)", degrees = true) }.getOrElse { "ERROR: ${it.message}" }}")
    println("PROBE inverse-asin [asin(1) deg] = ${runCatching { Calculator.evaluate("asin(1)", degrees = true) }.getOrElse { "ERROR: ${it.message}" }}")
    println("PROBE format-1/3 = ${Calculator.formatResult(Calculator.evaluate("1/3"))}")
    println("PROBE format-large = ${Calculator.formatResult(Calculator.evaluate("123456789*9"))}")

    // B. UI captures: portrait basic/scientific, landscape, font 2.0, history, error.
    capture(dir, "A_portrait_basic", phone().apply { openApp("calculator") })
    capture(dir, "A_portrait_scientific", phone().apply { openApp("calculator"); apps.calculator.inverse = true; apps.calculator.degrees = true })
    capture(dir, "A_landscape", phone().apply { openApp("calculator") }, config.copy(isLandscape = true))
    capture(dir, "A_font20", phone().apply { system.fontScale = 2f; openApp("calculator") }, config)
    capture(dir, "A_history", phone().apply {
        openApp("calculator")
        listOf("2", "+", "3", "=").forEach { apps.calculator.press(it) }
        apps.calculator.showHistory = true
    })
    capture(dir, "A_error", phone().apply {
        openApp("calculator")
        listOf("1", "÷", "0", "=").forEach { apps.calculator.press(it) }
    })
    capture(dir, "A_dark", phone().apply { system.darkTheme = true; openApp("calculator") })

    // C. Real keypad input flow.
    val state = phone()
    state.openApp("calculator")
    HuiHeadlessHost(config.widthPx, config.heightPx, config.effectiveDensity, config.fontScale) {
        HuiPhoneRoot(config, state)
    }.use { host ->
        var time = 5_000_000_000L
        fun frame() { repeat(2) { time += 32_000_000L; host.renderFrame(time) } }
        fun tap(at: Offset) { host.sendTouchDown(at.x, at.y); frame(); host.sendTouchUp(at.x, at.y); repeat(3) { frame() } }
        fun tapKey(key: String) {
            // Button semantics contentDescription is "Calculator <key>" in the pre-port UI.
            val point = runCatching { host.centerOfLabel("Calculator $key") }
                .recoverCatching { host.centerOfLabel(key) }.getOrThrow()
            tap(point)
        }
        frame()
        // C1. 2 + 3 = then preview behavior while typing next expression.
        listOf("2", "+", "3").forEach { runCatching { tapKey(it) } }
        println("C1 after 2+3 (no = yet): expression=${state.apps.calculator.expression} result='${state.apps.calculator.result}' preview=${state.apps.calculator.preview}")
        runCatching { tapKey("=") }
        println("C1 after =: result=${state.apps.calculator.result} history=${state.apps.calculator.history}")
        runCatching { tapKey("4") }
        println("C1 after digit post-=: expression=${state.apps.calculator.expression} (digit starts fresh expected)")
        // C2. Advanced pad is always visible in portrait; DEG toggle switches trig mode.
        runCatching { tapKey("AC") }
        val sciDescs = listOf("Calculator fun_sin", "Calculator fun_cos", "Calculator fun_tan", "Calculator fun_ln", "Calculator fun_log", "Calculator op_sqrt", "Calculator op_pow", "Calculator const_pi", "Calculator const_e", "Calculator op_fact")
        for (d in sciDescs) {
            println("C2 advanced key '$d' present: ${runCatching { host.centerOfLabel(d) }.isSuccess}")
        }
        runCatching { tapKey("switch to degrees") }
        println("C2 after DEG tap: degrees=${state.apps.calculator.degrees}")
        runCatching { tapKey("switch to radians") }
        println("C2 after RAD tap: degrees=${state.apps.calculator.degrees}")
        // C3. History persistence round-trip via CalculatorPreferences.
        val props = com.hui.apps.CalculatorPreferences.snapshot(state.apps.calculator)
        val fresh = CalculatorState()
        com.hui.apps.CalculatorPreferences.restore(fresh, props)
        println("C3 restored history=${fresh.history} degrees=${fresh.degrees}")
        ImageIO.write(host.renderFrame(time + 500_000_000L), "PNG", File(dir, "C1_keypad.png"))
    }

    println("== calculator audit complete: captures in ${dir.absolutePath} ==")
}
