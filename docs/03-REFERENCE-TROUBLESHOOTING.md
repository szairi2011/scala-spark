# Référence Rapide & Troubleshooting

## Commandes Essentielles

### Setup Initial (Une fois)
```powershell
cd C:\Users\sofiane\IdeaProjects\scala-spark
mvn clean install
```

### Exécution Quotidienne
```powershell
# Option 1: Script automatique
.\run-pipeline.ps1

# Option 2: Étapes manuelles
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"
mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"
```

### Vérifications
```powershell
# Vérifier CSV généré
Test-Path C:\tmp\banking_data\transactions.csv
(Get-Content C:\tmp\banking_data\transactions.csv).Count  # Doit être 1001

# Vérifier Parquet
Get-ChildItem C:\tmp\banking_data\parquet\transactions -Recurse -Filter *.parquet

# Vérifier Iceberg
Test-Path C:\tmp\iceberg-warehouse\banking\transactions
```

### Nettoyage
```powershell
# Supprimer toutes les données générées
Remove-Item -Recurse -Force C:\tmp\banking_data, C:\tmp\iceberg-warehouse, C:\tmp\hive-warehouse

# Nettoyer le projet Maven
mvn clean
```

---

## Structure des Fichiers

```
scala-spark/
├── src/main/scala/com/strategya2ai/
│   ├── GenerateBankingData.scala      # Étape 1
│   ├── SparkIngestorApp.scala         # Étape 2
│   └── SparkApp.scala
│
├── docs/                              # Documentation consolidée
│   ├── 01-SETUP-AND-RUN.md           # Guide d'exécution
│   ├── 02-ARCHITECTURE-POWERBI.md    # Architecture et PowerBI
│   └── 03-REFERENCE-TROUBLESHOOTING.md # Ce fichier
│
├── run-pipeline.ps1                   # Script automatique
├── banking_etl_dag.py                 # Automatisation Airflow
├── powerbi-template.json              # Config PowerBI
└── pom.xml                           # Dépendances Maven
```

### Données Générées
```
C:\tmp\
├── banking_data\
│   ├── transactions.csv              # Source (200 KB)
│   └── parquet\transactions\         # Optimisé (100 KB)
├── iceberg-warehouse\banking\        # Table ACID
└── hive-warehouse\                   # Metastore
```

---

## Résolution de Problèmes

### Problème 1: BUILD FAILURE

**Symptôme**:
```
[ERROR] Failed to execute goal
```

**Solutions**:
```powershell
# Solution 1: Nettoyer et rebuilder
mvn clean install

# Solution 2: Forcer mise à jour dépendances
mvn clean install -U

# Solution 3: Vérifier Java
java -version  # Doit être 11+

# Solution 4: Vérifier JAVA_HOME
echo $env:JAVA_HOME
```

---

### Problème 2: Port 4040 Déjà Utilisé

**Symptôme**:
```
java.net.BindException: Address already in use
```

**Solution 1**: Tuer le processus
```powershell
# Trouver le processus sur port 4040
netstat -ano | findstr :4040

# Tuer le processus (remplacer PID)
taskkill /PID <PID> /F
```

**Solution 2**: Changer le port
Dans `SparkIngestorApp.scala`:
```scala
.config("spark.ui.port", "4041")  // Utiliser port 4041
```

---

### Problème 3: CSV Non Trouvé

**Symptôme**:
```
java.io.FileNotFoundException: transactions.csv
```

**Vérification**:
```powershell
Test-Path C:\tmp\banking_data\transactions.csv
```

**Solutions**:
```powershell
# Si False: Régénérer les données
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"

# Si True mais erreur persiste: Vérifier les permissions
icacls C:\tmp\banking_data\transactions.csv
```

---

### Problème 4: PowerBI Ne Charge Pas

**Symptôme**: 0 lignes chargées dans PowerBI

**Solution 1**: Vérifier le chemin
- Chemin correct: `C:\tmp\banking_data\parquet\transactions`
- PAS: `C:\tmp\banking_data\parquet\transactions\transaction_date=2024-01-01`

**Solution 2**: Utiliser "Dossier" pas "Fichier"
- PowerBI → Obtenir des données → **Dossier** (pas Fichier)

**Solution 3**: Recharger les données
```powershell
# Supprimer et régénérer
Remove-Item -Recurse C:\tmp\banking_data\parquet
mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"
```

---

### Problème 5: Out of Memory

**Symptôme**:
```
java.lang.OutOfMemoryError: Java heap space
```

**Solution**: Augmenter la mémoire Spark
Dans `SparkIngestorApp.scala`:
```scala
val spark = SparkSession.builder()
  .appName("Banking Data Ingestor")
  .master("local[*]")
  .config("spark.driver.memory", "4g")      // Augmenter à 4GB
  .config("spark.executor.memory", "4g")    // Pour executors
  .getOrCreate()
```

**OU** dans Maven:
```powershell
$env:MAVEN_OPTS="-Xmx4g"
mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"
```

---

### Problème 6: Spark UI Inaccessible

**Symptôme**: http://localhost:4040 ne répond pas

**Vérifications**:
```powershell
# 1. Vérifier que Spark tourne
Get-Process | Where-Object {$_.ProcessName -like "*java*"}

# 2. Vérifier le port dans les logs
# Chercher: "Started SparkUI at http://localhost:4040"
```

**Solutions**:
- Attendre 10 secondes après le démarrage
- Vérifier firewall Windows
- Essayer http://127.0.0.1:4040

---

### Problème 7: Compilation Scala Lente

**Symptôme**: `scala:compile` prend > 2 minutes

**Solution 1**: Utiliser compiler bridge local
```powershell
# Téléchargé automatiquement au premier run
# Localisation: C:\Users\<user>\.sbt\1.0\zinc\
```

**Solution 2**: Skip tests
```powershell
mvn clean install -DskipTests
```

---

### Problème 8: Iceberg Table Non Créée

**Symptôme**: `C:\tmp\iceberg-warehouse\banking\` vide

**Vérifications**:
```powershell
# Vérifier les logs pour erreurs
# Chercher: "[STEP 3] Creating Iceberg table..."
```

**Solution**: Vérifier config Iceberg
Dans `SparkIngestorApp.scala`:
```scala
.config("spark.sql.catalog.local.type", "hadoop")
.config("spark.sql.catalog.local.warehouse", "file:///C:/tmp/iceberg-warehouse")
```

---

### Problème 9: Erreur winutils.exe (Windows)

**Symptôme**:
```
HADOOP_HOME and hadoop.home.dir are unset
Could not locate executable null\bin\winutils.exe
```

**Solution**: ✅ **Déjà implémentée dans le code**

Le fichier `SparkIngestorApp.scala` contient déjà les configurations suivantes :
```scala
System.setProperty("hadoop.home.dir", "C:/")
System.setProperty("hadoop.shell.missing.support", "true")
.config("spark.hadoop.mapreduce.fileoutputcommitter.marksuccessfuljobs", "false")
```

Ces configurations **contournent le besoin de winutils.exe** sur Windows.

**Si l'erreur persiste** (rare):
```powershell
# Option alternative : Télécharger winutils.exe
# 1. Télécharger depuis https://github.com/steveloughran/winutils
# 2. Créer C:\hadoop\bin\
# 3. Copier winutils.exe vers C:\hadoop\bin\
# 4. Définir variable d'environnement
[System.Environment]::SetEnvironmentVariable("HADOOP_HOME", "C:\hadoop", "Machine")
# 5. Redémarrer IntelliJ
```

---

### Problème 10: PowerBI - Erreur de Connexion Spark SQL

**Symptôme**: "Cannot connect to Spark server"

**Prérequis**: Thrift Server doit être actif

**Solution**:
```powershell
# 1. Vérifier que Spark est installé localement
Test-Path C:\spark-3.4.1-bin-hadoop3\sbin\start-thriftserver.cmd

# 2. Démarrer Thrift Server
cd C:\spark-3.4.1-bin-hadoop3\sbin
.\start-thriftserver.cmd --master local[*] --hiveconf hive.server2.thrift.port=10000

# 3. Vérifier le port
netstat -ano | findstr :10000

# Alternative: Utiliser connexion Parquet direct (plus simple)
```

---

## Messages de Succès Attendus

### Étape 1: Compilation
```
[INFO] BUILD SUCCESS
[INFO] Total time: 30 s
```

### Étape 2: Génération Données
```
Generating 1000 banking transactions...
Successfully generated 1000 records at: C:/tmp/banking_data/transactions.csv
File size: 200 KB
```

### Étape 3: Pipeline Spark
```
=== Banking Data Ingestion Pipeline ===
Spark UI: http://localhost:4040

[STEP 1] Reading CSV file...
Loaded 1000 transactions

[STEP 2] Writing to Parquet format...
Data written to: C:/tmp/banking_data/parquet/transactions

[STEP 3] Creating Iceberg table...
Iceberg table created: local.banking.transactions

[STEP 4] Creating Hive views for PowerBI...

[STEP 5] Running sample queries...
--- Transactions by Channel ---
+--------+-----+------------+
| channel|count|total_amount|
+--------+-----+------------+
|  Online|  XXX|     XXXXXX |
|     ATM|  XXX|     XXXXXX |
+--------+-----+------------+

=== Pipeline completed successfully! ===
```

### Étape 4: PowerBI
- 1000 lignes chargées
- 11 colonnes visibles
- Aucune erreur dans l'éditeur Power Query

---

## Logs et Debug

### Activer Debug Logs
Dans `src/main/resources/log4j.properties`:
```properties
log4j.rootCategory=DEBUG, console
log4j.logger.org.apache.spark=DEBUG
log4j.logger.org.apache.spark.sql=DEBUG
```

### Localisation des Logs
```
target/
└── spark-logs/
    └── spark-application-*.log
```

### Commandes Debug
```powershell
# Voir les dernières 50 lignes de logs
Get-Content target\spark-logs\*.log -Tail 50

# Chercher erreurs
Get-Content target\spark-logs\*.log | Select-String "ERROR"

# Chercher warnings
Get-Content target\spark-logs\*.log | Select-String "WARN"
```

---

## Performance Benchmarks

### Pour 1,000 Transactions
| Étape | Temps Attendu | Mémoire |
|-------|---------------|---------|
| Génération CSV | 5 sec | < 100 MB |
| Pipeline Spark | 30-60 sec | 500 MB |
| PowerBI Load | 5 sec | < 200 MB |

### Pour 10,000 Transactions
| Étape | Temps Attendu | Mémoire |
|-------|---------------|---------|
| Génération CSV | 10 sec | < 200 MB |
| Pipeline Spark | 1-2 min | 1 GB |
| PowerBI Load | 10 sec | < 500 MB |

### Pour 100,000 Transactions
| Étape | Temps Attendu | Mémoire |
|-------|---------------|---------|
| Génération CSV | 30 sec | < 500 MB |
| Pipeline Spark | 3-5 min | 2 GB |
| PowerBI Load | 30 sec | 1 GB |

---

## Configuration Avancée

### Augmenter le Volume de Données
Dans `GenerateBankingData.scala`:
```scala
val numRecords = 10000  // Changer de 1000 à 10000
```

### Changer la Période de Données
```scala
val startDate = LocalDate.of(2023, 1, 1)  // Changer l'année
```

### Ajouter des Colonnes
Dans `GenerateBankingData.scala`, après `location`:
```scala
val merchant = merchants(random.nextInt(merchants.length))
writer.println(s"...,merchant,$merchant")
```

### Optimiser Spark pour Gros Volumes
```scala
.config("spark.driver.memory", "8g")
.config("spark.executor.memory", "8g")
.config("spark.sql.shuffle.partitions", "200")
.config("spark.default.parallelism", "100")
```

---

## Automatisation Airflow

### Installation
```powershell
# Installer Python 3.8+
python --version

# Installer Airflow
pip install apache-airflow==2.7.3

# Initialiser
airflow db init

# Créer utilisateur admin
airflow users create --username admin --password admin --firstname Admin --lastname User --role Admin --email admin@example.com
```

### Déployer le DAG
```powershell
# Copier le fichier DAG
Copy-Item banking_etl_dag.py C:\Users\sofiane\airflow\dags\

# Démarrer Airflow
# Terminal 1
airflow scheduler

# Terminal 2
airflow webserver --port 8080
```

### Accès Interface
- URL: http://localhost:8080
- User: admin
- Password: admin

---

## URLs Importantes

| Service | URL | Statut |
|---------|-----|--------|
| Spark UI | http://localhost:4040 | Pendant exécution Spark |
| Airflow UI | http://localhost:8080 | Si Airflow démarré |
| Thrift Server | localhost:10000 | Pour PowerBI Spark SQL |

---

## Checklist Finale

### Avant Chaque Exécution
- [ ] Java 11+ installé
- [ ] Maven fonctionne (`mvn -version`)
- [ ] Port 4040 libre
- [ ] Espace disque > 500 MB dans C:\tmp\

### Après Chaque Exécution
- [ ] CSV créé (1001 lignes)
- [ ] Parquet créé (fichiers .parquet visibles)
- [ ] Iceberg créé (dossiers metadata/ et data/)
- [ ] Spark UI accessible
- [ ] Logs sans ERROR

### Pour Production
- [ ] Cluster Spark configuré
- [ ] Stockage distribué (S3, ADLS)
- [ ] Sécurité activée (Ranger, encryption)
- [ ] Monitoring (Prometheus, Grafana)
- [ ] Alertes configurées
- [ ] Backup automatique

---

## Support et Ressources

### Documentation
- [01-SETUP-AND-RUN.md](01-SETUP-AND-RUN.md) - Guide d'exécution détaillé
- [02-ARCHITECTURE-POWERBI.md](02-ARCHITECTURE-POWERBI.md) - Architecture complète

### Documentation Officielle
- Apache Spark: https://spark.apache.org/docs/latest/
- Apache Iceberg: https://iceberg.apache.org/docs/latest/
- PowerBI: https://docs.microsoft.com/power-bi/
- Airflow: https://airflow.apache.org/docs/

### Communauté
- Stack Overflow: Tag `apache-spark`, `powerbi`, `apache-iceberg`
- Spark User Mailing List
- PowerBI Community Forums

---

## Commandes à Copier-Coller

### Setup Complet
```powershell
# 1. Naviguer vers le projet
cd C:\Users\sofiane\IdeaProjects\scala-spark

# 2. Compiler
mvn clean install

# 3. Générer données
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"

# 4. Exécuter pipeline
mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"

# 5. Vérifier résultats
Test-Path C:\tmp\banking_data\transactions.csv
Get-ChildItem C:\tmp\banking_data\parquet\transactions -Recurse
```

### Nettoyage Complet
```powershell
# Supprimer données
Remove-Item -Recurse -Force C:\tmp\banking_data, C:\tmp\iceberg-warehouse, C:\tmp\hive-warehouse

# Nettoyer Maven
mvn clean

# Tout recommencer
mvn clean install
```

---

**En cas de problème non résolu**: Consultez les logs détaillés et cherchez le message d'erreur exact sur Stack Overflow.

