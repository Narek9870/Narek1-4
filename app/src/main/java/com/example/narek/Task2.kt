package com.example.narek

import kotlinx.coroutines.*
import java.io.File
import java.io.PrintStream
import java.security.MessageDigest

// Используем Dispatchers.IO, так как это работа с файлами
suspend fun calculateSha256(file: File): String = withContext(Dispatchers.IO) {
    // java.security.MessageDigest из задания
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = file.readBytes()
    val hashBytes = digest.digest(bytes)

    // Превращаем байты в читаемую строку (шестнадцатеричный формат)
    hashBytes.joinToString("") { "%02x".format(it) }
}

fun main() {
    System.setOut(PrintStream(System.out, true, "UTF-8"))
    // runBlocking для запуска
    runBlocking {
        // Берем папку самого проекта Android Studio
        val directoryPath = System.getProperty("user.dir")
        val dir = File(directoryPath)

        println("Starting search in: ${dir.absolutePath}")

        // У всей операции есть общий таймаут
        val result = withTimeoutOrNull(3000L) {

            // Находим все json-файлы в директории и поддиректориях
            val jsonFiles = withContext(Dispatchers.IO) {
                dir.walkTopDown()
                    .filter { it.isFile && it.extension == "json" }
                    .toList()
            }

            println("Found ${jsonFiles.size} .json files. Calculating hashes...")

            // Запускаем поиск параллельно
            val deferredHashes = jsonFiles.map { file ->
                async {
                    val hash = calculateSha256(file)
                    // Возвращаем пару: хэш и сам файл
                    Pair(hash, file)
                }
            }

            // awaitAll() ждет завершения всех async задач и собирает их результаты
            val fileHashes = deferredHashes.awaitAll()

            // Ищем файлы-дубликаты
            val duplicates = fileHashes
                .groupBy({ it.first }, { it.second }) // Группируем файлы по их хэшу
                .filter { it.value.size > 1 }         // Оставляем только те, где файлов больше 1

            // Это значение вернется в переменную result
            duplicates
        }

        // Проверяем результат
        if (result == null) {
            // Если время вышло - отменяем все корутины и выводим сообщение (по заданию)
            println("Search cancelled due to timeout (Поиск прерван по таймауту)")
        } else {
            // Выводим группы дубликатов
            if (result.isEmpty()) {
                println("No duplicates found (Дубликаты не найдены)")
            } else {
                println("Found duplicates (Найдены дубликаты):")
                result.forEach { (hash, files) ->
                    println("Hash: $hash")
                    files.forEach { file ->
                        println(" - ${file.absolutePath}")
                    }
                }
            }
        }
    }
}