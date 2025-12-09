package com.strategya2ai

import org.apache.spark.sql.{SaveMode, SparkSession}
import java.time.LocalDateTime

object SparkIngestorApp {

  def main(args: Array[String]): Unit = {
    // Récupère le master Spark (cluster ou local) via variable d'environnement ou argument
    val master = sys.env.getOrElse("SPARK_MASTER", if (args.nonEmpty) args(0) else "local[*]")

    // Définit les chemins de travail pour tous les artefacts du pipeline
    val workspace = sys.env.getOrElse("WORKSPACE", "/workspace")
    val dataDir = s"$workspace/data"
    val csvPath = s"$dataDir/source/transactions.csv" // Correction : Fichier source CSV
    val parquetPath = s"$dataDir/parquet/transactions" // Dossier de sortie Parquet
    val icebergWarehouse = s"$dataDir/iceberg-warehouse" // Dossier Iceberg ACID
    val hiveWarehouse = s"$dataDir/hive-warehouse" // Dossier Hive metastore

    // Initialise la session Spark avec support Iceberg et Hive
    val spark = SparkSession.builder()
      .appName("Banking Data Ingestor") // Nom affiché dans Spark UI
      .master(master) // Mode cluster ou local
      .config("spark.sql.warehouse.dir", s"file:///$hiveWarehouse") // Emplacement Hive
      .config("spark.sql.catalog.local.warehouse", s"file:///$icebergWarehouse") // Emplacement Iceberg
      .config("spark.sql.extensions", "org.apache.iceberg.spark.extensions.IcebergSparkSessionExtensions") // Active Iceberg SQL
      .config("spark.sql.catalog.spark_catalog", "org.apache.iceberg.spark.SparkSessionCatalog") // Catalog principal
      .config("spark.sql.catalog.spark_catalog.type", "hive") // Utilise Hive comme metastore
      .config("spark.sql.catalog.local", "org.apache.iceberg.spark.SparkCatalog") // Catalog secondaire Iceberg
      .config("spark.sql.catalog.local.type", "hadoop") // Accès Hadoop
      .config("spark.ui.enabled", "true") // Active Spark UI
      .config("spark.ui.port", "4040") // Port Spark UI
      .enableHiveSupport() // Active le support HiveQL
      .getOrCreate()

    println("=== Banking Data Ingestion Pipeline ===")
    println(s"Spark UI: http://localhost:4040")
    println(s"Timestamp: ${LocalDateTime.now()}")

    try {
      // ========== STEP 1: EXTRACT - Lecture du CSV source ==========
      println("\n[STEP 1] Reading CSV file...")
      val transactionsDF = spark.read
        .option("header", "true") // Utilise la première ligne comme noms de colonnes
        .option("inferSchema", "true") // Déduit automatiquement les types de colonnes
        .csv(csvPath) // Charge le fichier CSV

      // Vérifie la qualité et le volume des données chargées
      println(s"Loaded ${transactionsDF.count()} transactions") // Affiche le nombre de transactions
      transactionsDF.printSchema() // Affiche le schéma inféré
      transactionsDF.show(10) // Affiche les 10 premières lignes pour contrôle

      // ========== STEP 2: TRANSFORM & LOAD - Conversion en Parquet optimisé ==========
      println("\n[STEP 2] Writing to Parquet format...")
      transactionsDF.write
        .mode(SaveMode.Overwrite) // Remplace les données existantes
        .partitionBy("transaction_date") // Partitionne physiquement par date
        .parquet(parquetPath) // Écrit au format Parquet (rapide et compressé)
      println(s"Data written to: $parquetPath")

      // ========== STEP 3: ACID TABLE - Création de la table Iceberg ==========
      println("\n[STEP 3] Creating Iceberg table...")
      val parquetDF = spark.read.parquet(parquetPath) // Recharge les données Parquet

      spark.sql("CREATE DATABASE IF NOT EXISTS local.banking") // Crée le namespace si absent

      // Crée ou remplace la table Iceberg pour garantir les propriétés ACID
      parquetDF.writeTo("local.banking.transactions").using("iceberg").createOrReplace()
      println("Iceberg table created: local.banking.transactions")
      println(s"Iceberg warehouse directory: $icebergWarehouse")
      println("Iceberg warehouse exists: " + new java.io.File(icebergWarehouse).exists())
      // Affiche le contenu du répertoire Iceberg (null-safe)
      val icebergFiles = new java.io.File(icebergWarehouse).listFiles()
      println("Iceberg warehouse content: " + (if (icebergFiles != null) icebergFiles.mkString(", ") else "[empty or not found]"))

      // ========== STEP 4: BI LAYER - Création des vues Hive pour PowerBI ==========
      println("\n[STEP 4] Creating Hive views for PowerBI...")
      // Vue 1 : historique complet
      spark.sql("""
        CREATE OR REPLACE VIEW banking.transactions_view AS
        SELECT * FROM local.banking.transactions
      """)
      // Vue 2 : agrégats quotidiens
      spark.sql("""
        CREATE OR REPLACE VIEW banking.daily_summary AS
        SELECT transaction_date, channel, transaction_type,
          COUNT(*) as transaction_count, SUM(amount) as total_amount,
          AVG(amount) as avg_amount, MIN(amount) as min_amount, MAX(amount) as max_amount,
          COUNT(DISTINCT account_id) as unique_accounts
        FROM local.banking.transactions
        GROUP BY transaction_date, channel, transaction_type
      """)
      // Vue 3 : transactions à haut risque
      spark.sql("""
        CREATE OR REPLACE VIEW banking.high_value_transactions AS
        SELECT transaction_id, account_id, transaction_date, transaction_time, channel,
          transaction_type, amount, balance_after, location
        FROM local.banking.transactions
        WHERE amount > 5000
        ORDER BY amount DESC
      """)

      println(s"Hive warehouse directory: $hiveWarehouse")
      println("Hive warehouse exists: " + new java.io.File(hiveWarehouse).exists())
      // Affiche le contenu du répertoire Hive (null-safe)
      val hiveFiles = new java.io.File(hiveWarehouse).listFiles()
      println("Hive warehouse content: " + (if (hiveFiles != null) hiveFiles.mkString(", ") else "[empty or not found]"))

      // ========== STEP 5: VALIDATION - Requêtes analytiques pour contrôle ==========
      println("\n[STEP 5] Running sample queries...")
      // Analyse par canal
      println("\n--- Transactions by Channel ---")
      spark.sql("""
        SELECT channel, COUNT(*) as count, ROUND(SUM(amount), 2) as total_amount
        FROM local.banking.transactions
        GROUP BY channel
        ORDER BY total_amount DESC
      """).show()
      // Top 10 comptes par volume
      println("\n--- Top 10 Accounts by Transaction Volume ---")
      spark.sql("""
        SELECT account_id, COUNT(*) as transaction_count, ROUND(SUM(amount), 2) as total_amount
        FROM local.banking.transactions
        GROUP BY account_id
        ORDER BY total_amount DESC
        LIMIT 10
      """).show()
      // Profilage par type de transaction
      println("\n--- Transactions by Type ---")
      spark.sql("""
        SELECT transaction_type, COUNT(*) as count, ROUND(AVG(amount), 2) as avg_amount
        FROM local.banking.transactions
        GROUP BY transaction_type
        ORDER BY count DESC
      """).show()

      // ========== PIPELINE COMPLETE - Résumé des artefacts créés ==========
      println("\n=== Pipeline completed successfully! ===")
      println(s"\nData locations:")
      println(s"  - Parquet: $parquetPath") // Emplacement des fichiers Parquet
      println(s"  - Iceberg: $icebergWarehouse/banking/transactions") // Emplacement table Iceberg
      println(s"  - Hive Warehouse: $hiveWarehouse") // Emplacement metastore Hive
      println(s"\nHive views created for PowerBI:")
      println(s"  - banking.transactions_view")
      println(s"  - banking.daily_summary")
      println(s"  - banking.high_value_transactions")

    } catch {
      case e: Exception =>
        // Gestion d'erreur : affiche le message et la stacktrace pour debug
        println(s"\nERROR: ${e.getMessage}")
        e.printStackTrace()
    } finally {
      // Arrêt propre de la session Spark
      println("\nStopping Spark session...")
      spark.stop()
      println("Spark session stopped successfully.")
    }
  }
}
