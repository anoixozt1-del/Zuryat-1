package com.zuryat.chickens

import androidx.compose.runtime.*
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

const val SEGS = 40
const val FEED_PRICE_KG = 5.5
const val FEED_TRUCK_KG = 10000.0

class Sim(val startHens: Int, val rows: Int, val length: Int) {
    // wagt
    var day by mutableIntStateOf(1)
    var minutes = 8 * 60.0
    var frame by mutableLongStateOf(0L)
    var ui by mutableLongStateOf(0L)
    private var uiAcc = 0f
    var time = 0f
    var speed by mutableIntStateOf(1)
    var paused by mutableStateOf(false)

    // towuklar
    var alive = startHens.toDouble()
    var health = 1.0
    var layRate = 0.0

    // howa
    var outTemp = 18.0
    var inTemp = 23.0
    var autoClimate by mutableStateOf(true)
    var targetTemp by mutableDoubleStateOf(23.0)
    var manualFan by mutableDoubleStateOf(0.5)
    var fan = 0.4
    var pad = false
    var heat = 0.0
    var ammonia = 8.0

    // suw
    val tankCap = startHens * 0.25 * 2.0
    var tank = tankCap * 0.8
    var waterAuto by mutableStateOf(true)
    var valve by mutableStateOf(true)
    var pumping = false

    // iým
    private val hensPerRow = startHens / rows.toDouble()
    val portionRow = hensPerRow * 0.115 / 3.0
    val hopperCap = portionRow * 1.25
    private val segKg = portionRow / SEGS
    var hopper = hopperCap
    val siloCap = 40000.0
    var silo = siloCap * 0.5
    var cState = 0 // 0 stansiýada, 1 gidýär, 2 ahyrynda/duran, 3 gaýdýar, 4 zapravka
    var cx = 0f
    var empty = false
    private var lastIdx = 0
    val trough = FloatArray(SEGS)
    var feedSat = 1.0
    var waterSat = 1.0

    // önüm
    var eggs = 0.0
    var eggsToday = 0.0
    var money = 50000.0

    fun hour(): Int = (minutes / 60).toInt()
    fun minute(): Int = (minutes % 60).toInt()
    fun meanTrough(): Float = trough.average().toFloat()
    val latok: Long get() = floor(eggs / 30.0).toLong()

    fun update(realDt: Float) {
        time += realDt
        if (!paused) {
            moveCarriage(realDt)
            stepWorld(realDt * 6.0 * speed)
        }
        frame++
        uiAcc += realDt
        if (uiAcc > 0.25f) {
            uiAcc = 0f
            ui++
        }
    }

    private fun stepWorld(dtMin: Double) {
        minutes += dtMin
        while (minutes >= 1440.0) {
            minutes -= 1440.0
            day++
            eggsToday = 0.0
        }
        val hr = minutes / 60.0
        outTemp = 18.0 + 5.0 * sin(day / 9.0) + 6.0 * sin(2 * Math.PI * (hr - 9.0) / 24.0)

        // mikroiklimat
        heat = 0.0
        if (autoClimate) {
            pad = outTemp > targetTemp
            val padCool = if (pad) 4.0 else 0.0
            fan = (1.0 - (targetTemp - (outTemp + 1.0) + padCool) / 9.0).coerceIn(0.25, 1.0)
            val eqNoHeat = outTemp + 1.0 + 9.0 * (1.0 - fan) - padCool
            if (eqNoHeat < targetTemp) heat = min(targetTemp - eqNoHeat, 6.0)
        } else {
            fan = manualFan
            pad = false
        }
        val eq = outTemp + 1.0 + 9.0 * (1.0 - fan) - (if (pad) 4.0 else 0.0) + heat
        inTemp += (eq - inTemp) * (1 - exp(-dtMin / 20.0))
        val ammEq = 3.0 + 30.0 * (1.0 - fan).pow(2)
        ammonia += (ammEq - ammonia) * (1 - exp(-dtMin / 90.0))

        // suw
        val drinking = valve && tank > 0.0
        if (drinking) tank -= alive * 0.25 / 1440.0 * dtMin
        if (pad) tank -= startHens * 0.03 / 1440.0 * dtMin
        if (waterAuto) {
            if (tank < tankCap * 0.35) pumping = true
            if (tank > tankCap * 0.95) pumping = false
        } else pumping = false
        if (pumping) tank += tankCap * 0.25 / 60.0 * dtMin
        tank = tank.coerceIn(0.0, tankCap)
        waterSat += ((if (drinking) 1.0 else 0.0) - waterSat) * (1 - exp(-dtMin / 60.0))

        // iým iýmek
        val dec = (dtMin / 300.0).toFloat()
        for (i in 0 until SEGS) if (trough[i] > 0f) trough[i] = max(0f, trough[i] - dec)
        feedSat += ((if (meanTrough() > 0.03f) 1.0 else 0.0) - feedSat) * (1 - exp(-dtMin / 120.0))

        // netije
        val tScore = max(0.0, abs(inTemp - 23.0) - 2.5)
        val fT = (1 - 0.06 * tScore).coerceIn(0.2, 1.0)
        val fA = (1 - max(0.0, ammonia - 20.0) * 0.012).coerceIn(0.3, 1.0)
        layRate = 0.93 * fT * fA * (0.3 + 0.7 * feedSat) * (0.2 + 0.8 * waterSat) * (0.5 + 0.5 * health)
        val laid = alive * layRate / 1440.0 * dtMin
        eggs += laid
        eggsToday += laid

        val hTarget = minOf(1.0, fT / 0.85, fA / 0.9, 0.4 + 0.6 * feedSat, 0.1 + 0.9 * waterSat).coerceIn(0.0, 1.0)
        health += (hTarget - health) * (1 - exp(-dtMin / 600.0))
        if (health < 0.6) alive = max(0.0, alive - alive * (0.6 - health) * 0.02 / 1440.0 * dtMin)
    }

    private fun dispense(i: Int) {
        if (empty) return
        val need = 1f - trough[i]
        val kg = need * segKg
        if (hopper >= kg) {
            hopper -= kg
            trough[i] = 1f
        } else {
            trough[i] = min(1f, trough[i] + (hopper / segKg).toFloat())
            hopper = 0.0
            empty = true
            cState = 2
        }
    }

    private fun moveCarriage(dt: Float) {
        when (cState) {
            1 -> {
                cx = min(1f, cx + dt / 12f)
                val idx = min(SEGS - 1, (cx * SEGS).toInt())
                while (lastIdx <= idx && cState == 1) {
                    dispense(lastIdx)
                    lastIdx++
                }
                if (cx >= 1f && cState == 1) cState = 2
            }
            3 -> {
                cx = max(0f, cx - dt / 9f)
                if (cx <= 0f) cState = if (hopper < hopperCap * 0.98) 4 else 0
            }
            4 -> {
                val want = min(hopperCap - hopper, hopperCap / 6.0 * dt)
                val take = min(want, silo / rows)
                hopper += take
                silo -= take * rows
                if (hopper > 0.0) empty = false
                if (take <= 0.0 || hopper >= hopperCap - 0.01) cState = 0
            }
        }
    }

    fun startFeed() {
        if (cState == 0 && hopper > 1.0) {
            cState = 1
            lastIdx = 0
            empty = false
        }
    }

    fun returnHome() {
        if (cState == 1 || cState == 2) cState = 3
    }

    fun canBuyFeed(): Boolean = money >= FEED_TRUCK_KG * FEED_PRICE_KG && silo + FEED_TRUCK_KG <= siloCap

    fun buyFeed() {
        if (canBuyFeed()) {
            money -= FEED_TRUCK_KG * FEED_PRICE_KG
            silo += FEED_TRUCK_KG
        }
    }

    fun sell(price: Double): Long {
        val n = latok
        eggs -= n * 30.0
        money += n * price
        return n
    }

    fun serialize(): String = listOf(
        "hens" to startHens, "rows" to rows, "len" to length, "day" to day, "min" to minutes,
        "money" to money, "eggs" to eggs, "silo" to silo, "tank" to tank, "hopper" to hopper,
        "intemp" to inTemp, "health" to health, "alive" to alive
    ).joinToString(";") { "${it.first}=${it.second}" }

    companion object {
        fun load(s: String): Sim? {
            if (s.isBlank()) return null
            return try {
                val m = s.split(";").associate { val a = it.split("="); a[0] to a[1] }
                val sim = Sim(m["hens"]!!.toInt(), m["rows"]!!.toInt(), m["len"]!!.toInt())
                sim.day = m["day"]!!.toInt()
                sim.minutes = m["min"]!!.toDouble()
                sim.money = m["money"]!!.toDouble()
                sim.eggs = m["eggs"]!!.toDouble()
                sim.silo = m["silo"]!!.toDouble()
                sim.tank = m["tank"]!!.toDouble()
                sim.hopper = m["hopper"]!!.toDouble()
                sim.inTemp = m["intemp"]!!.toDouble()
                sim.health = m["health"]!!.toDouble()
                sim.alive = m["alive"]!!.toDouble()
                sim
            } catch (e: Exception) {
                null
            }
        }
    }
}
