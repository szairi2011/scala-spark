package com.strategya2ai

import java.io.{File, PrintWriter}
import scala.util.Random
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object GenerateBankingData {

  def main(args: Array[String]): Unit = {
    // Définir le chemin du dossier source pour centraliser les fichiers CSV
    val outputDir = "data/source"
    val outputPath = s"$outputDir/transactions.csv"
    val numRecords = 1000

    // Créer le répertoire data/source si nécessaire
    val file = new java.io.File(outputPath)
    file.getParentFile.mkdirs()

    println(s"Generating $numRecords banking transactions...")

    val writer = new PrintWriter(file)

    // En-têtes CSV
    writer.println("transaction_id,account_id,transaction_date,transaction_time,channel,transaction_type,amount,currency,balance_after,location,status")

    val random = new Random(42)
    val channels = Array("ATM", "Teller", "Online", "Mobile", "Phone")
    val transactionTypes = Array("Withdrawal", "Deposit", "Transfer", "Payment", "Check")
    val currencies = Array("USD", "EUR", "GBP")
    val locations = Array("New York", "London", "Paris", "Tokyo", "Sydney", "Toronto", "Dubai", "Singapore")
    val statuses = Array("Completed", "Completed", "Completed", "Completed", "Pending", "Failed")

    val startDate = LocalDate.of(2024, 1, 1)
    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    for (i <- 1 to numRecords) {
      val transactionId = f"TXN${i}%06d"
      val accountId = f"ACC${random.nextInt(100) + 1}%05d"

      // Date aléatoire dans l'année 2024
      val daysOffset = random.nextInt(365)
      val transactionDate = startDate.plusDays(daysOffset).format(dateFormatter)

      // Heure aléatoire
      val hour = random.nextInt(24)
      val minute = random.nextInt(60)
      val second = random.nextInt(60)
      val transactionTime = f"$hour%02d:$minute%02d:$second%02d"

      val channel = channels(random.nextInt(channels.length))
      val transactionType = transactionTypes(random.nextInt(transactionTypes.length))

      // Montant basé sur le type de transaction
      val amount = transactionType match {
        case "Withdrawal" | "Payment" => (random.nextDouble() * 2000 + 50).round.toDouble
        case "Deposit" => (random.nextDouble() * 5000 + 100).round.toDouble
        case "Transfer" => (random.nextDouble() * 3000 + 100).round.toDouble
        case "Check" => (random.nextDouble() * 1500 + 200).round.toDouble
        case _ => (random.nextDouble() * 1000 + 50).round.toDouble
      }

      val currency = currencies(random.nextInt(currencies.length))
      val balanceAfter = (random.nextDouble() * 50000 + 1000).round.toDouble
      val location = locations(random.nextInt(locations.length))
      val status = statuses(random.nextInt(statuses.length))

      writer.println(s"$transactionId,$accountId,$transactionDate,$transactionTime,$channel,$transactionType,$amount,$currency,$balanceAfter,$location,$status")
    }

    writer.close()
    println(s"Successfully generated $numRecords records at: $outputPath")
    println(s"File size: ${file.length() / 1024} KB")
  }
}
