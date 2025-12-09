# Contexte GitHub Copilot

## Projet
- Nom : scala-spark
- Langages : Scala, Java, Python
- Build : Maven

## Objectif
Pipeline d'ingestion de données bancaires : lecture CSV, conversion Parquet, tables ACID Iceberg, vues Hive pour BI.

## Artefacts
- Source CSV : `/workspace/data/source/transactions.csv`
- Parquet : `/workspace/data/parquet/transactions`
- Iceberg warehouse : `/workspace/data/iceberg-warehouse`
- Hive warehouse : `/workspace/data/hive-warehouse`

## Vues BI (PowerBI)
- `banking.transactions_view`
- `banking.daily_summary`
- `banking.high_value_transactions`

## Points d'attention
- Support Spark, Iceberg, Hive
- Configuration des entrepôts
- Création des vues pour BI

