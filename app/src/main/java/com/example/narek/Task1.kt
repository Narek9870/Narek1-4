package com.example.narek

import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis
import java.io.PrintStream

// 1. Задача: Загрузка списка пользователей (задержка 1800 мс)
suspend fun loadUsers(): List<String>? {
    delay(1800)
    try {
        val isCrashed: Boolean = (0..1).random() == 0
        if (isCrashed) throw AssertionError("Ошибка: не удалось загрузить пользователей")
        return listOf("Alice", "Bob", "Ivan", "Olga")
    } catch (e: AssertionError) {
        println(e.message)
        return null
    }
}

// 2. Задача: Загрузка статистики продаж (задержка 1200 мс)
suspend fun loadSales(): Map<String, Int>? {
    delay(1200)
    try {
        val isCrashed: Boolean = (0..1).random() == 0
        if (isCrashed) throw AssertionError("Ошибка: не удалось загрузить продажи")
        return mapOf("Coffee" to 1680, "Tea" to 475)
    } catch (e: AssertionError) {
        println(e.message)
        return null
    }
}

// 3. Задача: Получение текущей погоды (задержка 2500 мс)
suspend fun loadWeather(): List<String>? {
    delay(2500)
    try {
        val isCrashed: Boolean = (0..1).random() == 0
        if (isCrashed) throw AssertionError("Ошибка: не удалось загрузить погоду")
        return listOf("Moscow: -18°C", "New York: -5°C", "Tokyo: 11°C")
    } catch (e: AssertionError) {
        println(e.message)
        return null
    }
}

// Главная функция программы
fun main() {
    System.setOut(PrintStream(System.out, true, "UTF-8"))

    // Оборачиваем код в measureTimeMillis для замера времени
    val time = measureTimeMillis {
        runBlocking {
            println("Начинаем параллельную загрузку данных...")

            val usersTask: Deferred<List<String>?> = async { loadUsers() }
            val salesTask: Deferred<Map<String, Int>?> = async { loadSales() }
            val weatherTask: Deferred<List<String>?> = async { loadWeather() }

            val usersResult = usersTask.await()
            val salesResult = salesTask.await()
            val weatherResult = weatherTask.await()

            println("\n--- Результаты ---")
            println("Users: $usersResult")
            println("Sales: $salesResult")
            println("Weather: $weatherResult")
            println("------------------")
        }
    }

    println("Execution time: ${time / 1000.0} seconds")
}