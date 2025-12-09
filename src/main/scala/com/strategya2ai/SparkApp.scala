package com.strategya2ai

import org.apache.spark.sql.SparkSession

object SparkApp {
  def main(args: Array[String]): Unit = {
    // Configuration pour Windows
    System.setProperty("spark.driver.host", "localhost")

    // Créer une SparkSession
    val spark = SparkSession.builder()
      .appName("Scala Spark Application")
      .master("local[*]")
      .config("spark.driver.bindAddress", "127.0.0.1")
      .config("spark.driver.host", "localhost")
      .config("spark.sql.warehouse.dir", "file:///C:/tmp/spark-warehouse")
      .getOrCreate()

    println("Spark Session créée avec succès!")
    println(s"Version de Spark: ${spark.version}")

    // Exemple simple : créer un DataFrame
    import spark.implicits._
    val data = Seq(
      ("Alice", 25),
      ("Bob", 30),
      ("Charlie", 35),
      ("David", 40)
    )

    val df = data.toDF("Name", "Age")
    println("\nDisplay the Dataframe:")
    df.show()

    // Arrêter la session Spark
    spark.stop()
    println("\nApplication terminée!")
  }
}

