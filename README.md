# Banking Analytics Pipeline - Spark to PowerBI

Pipeline complet d'ingestion et d'analyse de données bancaires utilisant Apache Spark, Iceberg et PowerBI.

## 🚀 Démarrage Rapide

### Option 1: Script Automatique
```powershell
.\run-pipeline.ps1
```

### Option 2: Commandes Manuelles
```powershell
# 1. Compiler
mvn clean install

# 2. Générer les données
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"

# 3. Exécuter le pipeline
mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"

# 4. Connecter PowerBI Desktop
# Obtenir des données → Dossier → C:\tmp\banking_data\parquet\transactions
```

---

## 📚 Documentation

Toute la documentation est dans le dossier `docs/` :

1. **[01-SETUP-AND-RUN.md](docs/01-SETUP-AND-RUN.md)** - Guide d'exécution pas à pas
   - Chaque étape expliquée
   - Commandes de validation
   - Tests d'intégration
   - Pourquoi chaque étape est nécessaire

2. **[02-ARCHITECTURE-POWERBI.md](docs/02-ARCHITECTURE-POWERBI.md)** - Architecture technique
   - Stack technologique détaillé
   - Flux de données complet
   - Intégration PowerBI (2 méthodes)
   - Dashboards recommandés
   - Optimisations appliquées

3. **[03-REFERENCE-TROUBLESHOOTING.md](docs/03-REFERENCE-TROUBLESHOOTING.md)** - Référence et dépannage
   - Commandes essentielles
   - 10+ problèmes courants résolus
   - Logs et debug
   - Configuration avancée
   - Automatisation Airflow

---

## 📊 Architecture

```
CSV (1000 transactions)
    ↓
Spark DataFrame
    ↓
Parquet (partitionné) + Iceberg (ACID) + Hive Views
    ↓
PowerBI Dashboards
```

---

## 🛠️ Technologies

- Apache Spark 3.4.1 (traitement distribué)
- Apache Iceberg 1.4.3 (tables ACID)
- Spark Hive 3.4.1 (metastore)
- Scala 2.12.15
- PowerBI Desktop

---

## ✅ Résultat

- ✅ 1000 transactions bancaires générées
- ✅ Pipeline ETL complet fonctionnel
- ✅ Tables Iceberg avec support ACID
- ✅ 3 vues SQL optimisées pour PowerBI
- ✅ Prêt pour visualisation

**Temps d'exécution**: ~2 minutes

---

## 📁 Structure

```
scala-spark/
├── src/main/scala/com/strategya2ai/
│   ├── GenerateBankingData.scala      # Générateur de données
│   ├── SparkIngestorApp.scala         # Pipeline principal
│   └── SparkApp.scala                 # App de base
│
├── docs/                              # Documentation consolidée
│   ├── 01-SETUP-AND-RUN.md           # Guide d'exécution
│   ├── 02-ARCHITECTURE-POWERBI.md    # Architecture
│   └── 03-REFERENCE-TROUBLESHOOTING.md # Référence
│
├── run-pipeline.ps1                   # Script automatique
├── banking_etl_dag.py                 # DAG Airflow
├── powerbi-template.json              # Config PowerBI
└── pom.xml                           # Dépendances Maven
```

---

## 🎯 Prochaines Étapes

1. Lisez **[docs/01-SETUP-AND-RUN.md](docs/01-SETUP-AND-RUN.md)** pour exécuter le pipeline
2. Consultez **[docs/02-ARCHITECTURE-POWERBI.md](docs/02-ARCHITECTURE-POWERBI.md)** pour comprendre l'architecture
3. Référez-vous à **[docs/03-REFERENCE-TROUBLESHOOTING.md](docs/03-REFERENCE-TROUBLESHOOTING.md)** en cas de problème

---

**✅ Projet compilé avec succès - Prêt à démarrer !**

