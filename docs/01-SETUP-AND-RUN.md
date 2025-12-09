# Guide d'Exécution - Banking Analytics Pipeline

## Vue d'ensemble

Ce pipeline ingère des données bancaires CSV, les transforme avec Spark, les stocke dans Iceberg, et les expose à PowerBI.

**Architecture**: data/source/transactions.csv → Spark → data/parquet → data/iceberg-warehouse → Hive Views → PowerBI

---

## Prérequis

- Java 11+
- Maven 3.6+
- IntelliJ IDEA avec plugin Scala
- PowerBI Desktop (optionnel pour visualisation)

---

## Étape 1: Compilation et Packaging du Projet

### Commande
```powershell
cd C:\Users\sofiane\IdeaProjects\scala-spark  # Se placer à la racine du projet
mvn clean package  # Compile et génère le JAR exécutable
```

### Validation
- ✅ Message: "BUILD SUCCESS"
- ✅ JAR généré dans `target/scala-spark-1.0-SNAPSHOT.jar`

### Pourquoi ?
// Compile le code Scala et prépare un JAR exécutable pour Spark (cluster ou API)

---

## Étape 2: Génération des Données

### Commande (IntelliJ)
1. Ouvrir `src/main/scala/com/strategya2ai/GenerateBankingData.scala`  // Générateur de données bancaires
2. Clic droit → Run  // Exécute la génération du CSV

**OU via Maven:**
```powershell
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"  # Génère le CSV dans data/source
```

### Validation
```powershell
Test-Path .\data\source\transactions.csv  # Vérifie la présence du fichier CSV
Get-Content .\data\source\transactions.csv | Select-Object -First 3  # Affiche les premières lignes
```

### Résultat Attendu
- Fichier: `data/source/transactions.csv`
- Taille: 1001 lignes (1 header + 1000 transactions)

---

## Étape 3: Soumission du JAR au Cluster Spark

// Cette étape est dédiée à l'exécution sur un cluster Spark (Docker, distant, ou via API Livy)

### 3A. Exécution sur un Cluster Spark (Docker ou distant)

1. Démarrer le cluster Spark (ex : Docker Compose)
   ```powershell
   docker-compose up --build  # Prépare et lance le cluster Spark
   ```
   // Attendre que le conteneur soit prêt et le prompt bash apparaisse
2. Copier le JAR dans le conteneur si besoin (ou s'assurer qu'il est dans le volume partagé)
3. Soumettre le JAR au cluster Spark :
   - **Via spark-submit**
     ```bash
     spark-submit --class com.strategya2ai.SparkIngestorApp /workspace/target/scala-spark-1.0-SNAPSHOT.jar  # Exécution sur le cluster
     ```
   - **Via API REST Spark** (exemple)
     ```bash
     curl -X POST http://localhost:6066/v1/submissions/create \
       --header "Content-Type: application/json" \
       --data '{
         "action": "CreateSubmissionRequest",
         "appResource": "file:/workspace/target/scala-spark-1.0-SNAPSHOT.jar",
         "mainClass": "com.strategya2ai.SparkIngestorApp",
         "appArgs": [],
         "clientSparkVersion": "3.4.1",
         "environmentVariables": { "SPARK_ENV_LOADED": "1" },
         "sparkProperties": {
           "spark.driver.supervise": "false",
           "spark.app.name": "Banking Data Ingestor",
           "spark.submit.deployMode": "cluster",
           "spark.master": "spark://spark-master:7077"
         }
       }'
     ```
   - **Via Livy (API REST recommandée pour automatiser et monitorer)**
     ```python
     # Exemple de soumission Livy (Python)
     import requests
     livy_url = "http://<livy-host>:8998/batches"
     payload = {
         "file": "file:/workspace/target/scala-spark-1.0-SNAPSHOT.jar",
         "className": "com.strategya2ai.SparkIngestorApp",
         "args": [],
         "conf": {"spark.master": "spark://spark-master:7077"}
     }
     r = requests.post(livy_url, json=payload)
     print(r.json())  # Affiche l'ID du job et le statut
     ```
   - **Via Livy (Scala, recommandé pour projet Maven/Scala)**
     1. Vérifiez que la dépendance sttp est présente dans le pom.xml :
        ```xml
        <dependency>
          <groupId>com.softwaremill.sttp.client3</groupId>
          <artifactId>core_2.12</artifactId>
          <version>3.9.0</version>
        </dependency>
        ```
     2. Utilisez la classe Scala suivante :
        `src/main/scala/com/strategya2ai/LivySubmit.scala`
     3. Compilez et exécutez la soumission Livy :
        ```powershell
        mvn clean package
        mvn exec:java -Dexec.mainClass="com.strategya2ai.LivySubmit"
        ```
         val backend = HttpURLConnectionBackend()
         val request = basicRequest
           .body(payload)
           .contentType("application/json")
           .post(uri"$livyUrl")
         val response = request.send(backend)
         println(response.body)
       }
     }
     ```
     // Ajouter la dépendance sttp dans le pom.xml :
     // <dependency>
     //   <groupId>com.softwaremill.sttp.client3</groupId>
     //   <artifactId>core_2.12</artifactId>
     //   <version>3.9.0</version>
     // </dependency>
     // Compiler et exécuter :
     // mvn clean package
     // mvn exec:java -Dexec.mainClass="com.strategya2ai.LivySubmit"
     // Livy permet de soumettre, monitorer et récupérer les logs du job Spark de façon centralisée

### Validation
- Fichiers Parquet générés dans `data/parquet/transactions/`  // Vérifier la sortie
- Dossier Iceberg dans `data/iceberg-warehouse/`  // Vérifier la création ACID
- Dossier Hive dans `data/hive-warehouse/`  // Vérifier les vues SQL
- Logs : "Pipeline completed successfully!"  // Vérifier le succès dans les logs

---

## Étape 4: Intégration PowerBI

1. Ouvrir PowerBI Desktop
2. Obtenir des données → Dossier → Sélectionner `data/parquet/transactions/`  // Importer les données Parquet
3. Charger et visualiser les transactions
4. Utiliser les vues SQL Hive pour des analyses avancées

---

## Points de validation et d'intégration
- Vérifier la présence des fichiers dans `data/`  // Contrôle des artefacts
- Tester les vues Hive dans Spark SQL  // Validation analytique
- Vérifier la connexion PowerBI  // Validation BI
---

## Monitoring et Suivi des Jobs Livy

Livy permet de monitorer l'exécution des jobs Spark via son API REST. Voici comment suivre et contrôler vos jobs :

1. **Soumission du job** :
   - Après soumission (via LivySubmit.scala ou API REST), Livy retourne un `batchId` (identifiant du job).

2. **Vérifier le statut du job** :
   - Utilisez une requête GET pour obtenir l'état du job :
     ```bash
     curl -X GET http://localhost:8998/batches/<batchId>
     ```
   - Le résultat affiche le statut (`starting`, `running`, `success`, `dead`, etc.), la progression et les logs.

3. **Consulter les logs du job** :
   - Pour récupérer les logs :
     ```bash
     curl -X GET http://localhost:8998/batches/<batchId>/log
     ```
   - Les logs incluent les sorties standard, erreurs et messages Spark.

4. **Annuler un job en cours** :
   - Pour stopper un job :
     ```bash
     curl -X DELETE http://localhost:8998/batches/<batchId>
     ```

5. **Interface Web Livy** :
   - Certains déploiements Livy proposent une interface web pour visualiser les jobs et leur état.

**Bonnes pratiques** :
- Surveillez l'état et les logs pour détecter les erreurs ou les blocages.
- Utilisez le batchId pour automatiser le suivi et le reporting.
- Combinez Livy avec le Spark UI (port 4040) pour une vue complète de l'exécution et des ressources.

---

