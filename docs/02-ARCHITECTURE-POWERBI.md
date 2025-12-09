# Architecture & Intégration PowerBI

## Vue d'ensemble du Système

Ce pipeline implémente une architecture **Lakehouse moderne** combinant la flexibilité d'un Data Lake avec les performances d'un Data Warehouse.

---

## Architecture Technique

### Stack Technologique

| Composant | Technologie | Version | Rôle |
|-----------|-------------|---------|------|
| **Traitement** | Apache Spark | 3.4.1 | Engine de traitement distribué |
| **Stockage** | Apache Parquet | - | Format columnaire compressé |
| **Tables** | Apache Iceberg | 1.4.3 | Tables transactionnelles ACID |
| **Catalogue** | Spark Hive | 3.4.1 | Metastore et vues SQL |
| **BI** | PowerBI Desktop | Latest | Visualisation et dashboards |
| **Langage** | Scala | 2.12.15 | Programmation Spark |
| **Build** | Maven | 3.x | Gestion dépendances |

### Flux de Données

```
[DATA SOURCE]
    ↓
transactions.csv (1000 lignes × 11 colonnes)
    ↓
[SPARK PROCESSING]
    ↓
DataFrame (in-memory)
    ↓
[STORAGE LAYER]
    ├─→ Parquet Files (optimized for queries)
    │   • Format columnaire
    │   • Compression Snappy
    │   • Partitionné par transaction_date
    │
    └─→ Iceberg Table (ACID transactions)
        • Metadata versioning
        • Schema evolution support
        • Time-travel queries
    ↓
[CATALOG LAYER]
    ↓
Hive Metastore
    ├─→ banking.transactions_view
    ├─→ banking.daily_summary
    └─→ banking.high_value_transactions
    ↓
[BI LAYER]
    ↓
PowerBI Desktop
    • Connexion Parquet (direct)
    • Connexion Spark SQL (dynamic)
    • Dashboards interactifs
```

---

## Composants Détaillés

### 1. Génération de Données

**Fichier**: `GenerateBankingData.scala`

**Fonction**: Crée un dataset réaliste de transactions bancaires

**Sortie**:
- Format: CSV
- Localisation: `C:\tmp\banking_data\transactions.csv`
- Taille: 1000 lignes + 1 header

**Schéma des Données**:
```
transaction_id     String    Identifiant unique (TXN000001)
account_id         String    Compte bancaire (ACC00042)
transaction_date   Date      Date (2024-01-01 à 2024-12-31)
transaction_time   Time      Heure (HH:MM:SS)
channel            String    ATM | Teller | Online | Mobile | Phone
transaction_type   String    Withdrawal | Deposit | Transfer | Payment | Check
amount             Double    Montant (50.0 à 5000.0+)
currency           String    USD | EUR | GBP
balance_after      Double    Solde après transaction
location           String    New York | London | Paris | Tokyo | etc.
status             String    Completed | Pending | Failed
```

**Distribution**:
- ~100 comptes uniques
- 5 canaux de distribution
- 5 types de transactions
- ~80% de taux de succès (Completed)

---

### 2. Pipeline Spark

**Fichier**: `SparkIngestorApp.scala`

**Fonction**: ETL complet (Extract, Transform, Load)

#### Phase 1: Extract (Lecture)
```scala
val df = spark.read
  .option("header", "true")
  .option("inferSchema", "true")
  .csv("C:/tmp/banking_data/transactions.csv")
```
- Inférence automatique des types de colonnes
- Validation du schéma

#### Phase 2: Transform
- Partitionnement par `transaction_date`
- Conversion en format Parquet
- Optimisation des types de données

#### Phase 3: Load (Écriture Multi-format)

**a) Écriture Parquet**
```scala
df.write
  .mode(SaveMode.Overwrite)
  .partitionBy("transaction_date")
  .parquet("C:/tmp/banking_data/parquet/transactions")
```

**Avantages**:
- Lecture 10x plus rapide que CSV
- Compression ~50% (Snappy)
- Skip de partitions pour requêtes filtrées
- Compatible avec tous les outils big data

**b) Création Table Iceberg**
```scala
df.writeTo("local.banking.transactions")
  .using("iceberg")
  .createOrReplace()
```

**Avantages**:
- **ACID**: Atomicité, Cohérence, Isolation, Durabilité
- **Time-travel**: Requêtes sur versions historiques
- **Schema evolution**: Ajout/suppression de colonnes sans réécrire
- **Metadata management**: Optimisations automatiques

**c) Création Vues Hive**

**Vue 1: transactions_view**
```sql
CREATE OR REPLACE VIEW banking.transactions_view AS
SELECT * FROM local.banking.transactions
```
Usage: Vue complète pour exploration

**Vue 2: daily_summary**
```sql
CREATE OR REPLACE VIEW banking.daily_summary AS
SELECT 
  transaction_date,
  channel,
  transaction_type,
  COUNT(*) as transaction_count,
  SUM(amount) as total_amount,
  AVG(amount) as avg_amount,
  MIN(amount) as min_amount,
  MAX(amount) as max_amount,
  COUNT(DISTINCT account_id) as unique_accounts
FROM local.banking.transactions
GROUP BY transaction_date, channel, transaction_type
```
Usage: Agrégations pré-calculées pour dashboards de tendances

**Vue 3: high_value_transactions**
```sql
CREATE OR REPLACE VIEW banking.high_value_transactions AS
SELECT 
  transaction_id,
  account_id,
  transaction_date,
  transaction_time,
  channel,
  transaction_type,
  amount,
  balance_after,
  location
FROM local.banking.transactions
WHERE amount > 5000
ORDER BY amount DESC
```
Usage: Détection d'anomalies et monitoring

---

### 3. Couche de Stockage

#### Hiérarchie des Fichiers

```
C:\tmp\
├── banking_data\
│   ├── transactions.csv                    # Source (CSV)
│   └── parquet\
│       └── transactions\                   # Parquet partitionné
│           ├── transaction_date=2024-01-01\
│           │   └── part-00000.snappy.parquet
│           ├── transaction_date=2024-01-02\
│           │   └── part-00000.snappy.parquet
│           └── ...
│
├── iceberg-warehouse\
│   └── banking\
│       └── transactions\                   # Table Iceberg
│           ├── metadata\                   # Versions et schéma
│           │   ├── v1.metadata.json
│           │   └── snap-xxx.avro
│           └── data\                       # Fichiers Parquet
│
└── hive-warehouse\                         # Metastore Hive
    └── banking.db\
```

#### Comparaison des Formats

| Format | Taille | Lecture | Écriture | Requêtes | ACID |
|--------|--------|---------|----------|----------|------|
| **CSV** | 100% | Lent | Rapide | Full scan | Non |
| **Parquet** | ~50% | Rapide | Moyen | Colonnes | Non |
| **Iceberg** | ~50% | Rapide | Rapide | Optimisé | Oui |

---

### 4. Intégration PowerBI

#### Option A: Connexion Parquet Direct

**Avantages**:
- ✅ Simple, pas de serveur
- ✅ Accès direct aux fichiers
- ✅ Fonctionne hors ligne

**Inconvénients**:
- ⚠️ Pas de requêtes SQL dynamiques
- ⚠️ Charge tous les fichiers

**Configuration**:
```
Source: Dossier
Chemin: C:\tmp\banking_data\parquet\transactions
Action: Combiner tous les fichiers Parquet
```

**Détection Automatique**:
- PowerBI détecte les partitions
- Combine automatiquement les colonnes
- Infère les types de données

#### Option B: Connexion Spark SQL

**Avantages**:
- ✅ Requêtes SQL optimisées
- ✅ Push-down des filtres à Spark
- ✅ Accès aux vues Hive
- ✅ Rafraîchissement dynamique

**Inconvénients**:
- ⚠️ Nécessite Spark Thrift Server actif
- ⚠️ Plus complexe à configurer

**Configuration**:
```
Source: Spark
Serveur: localhost:10000
Base de données: banking
Tables: 
  - transactions_view
  - daily_summary
  - high_value_transactions
```

**Prérequis**:
```powershell
# Démarrer Thrift Server
cd C:\spark-3.4.1-bin-hadoop3\sbin
.\start-thriftserver.cmd --master local[*] --hiveconf hive.server2.thrift.port=10000
```

#### Comparaison des Options

| Aspect | Parquet Direct | Spark SQL |
|--------|---------------|-----------|
| **Setup** | Simple | Complexe |
| **Performance** | Bonne | Excellente |
| **Flexibilité** | Limitée | Totale |
| **Maintenance** | Aucune | Serveur requis |
| **Recommandé pour** | Débutants, POC | Production |

---

## Dashboards PowerBI Recommandés

### Dashboard 1: Vue d'ensemble Exécutive

**Objectif**: KPIs principaux et tendances

**Visuels**:
1. **Carte** - Total Transactions
   - Mesure: `COUNT(transaction_id)`
   - Format: `#,##0`

2. **Carte** - Volume Total
   - Mesure: `SUM(amount)`
   - Format: `$#,##0`

3. **Carte** - Montant Moyen
   - Mesure: `AVERAGE(amount)`
   - Format: `$#,##0.00`

4. **Carte** - Comptes Actifs
   - Mesure: `DISTINCTCOUNT(account_id)`

5. **Graphique Barres** - Volume par Canal
   - Axe: `channel`
   - Valeurs: `SUM(amount)`
   - Tri: Décroissant

6. **Graphique Courbes** - Tendance Quotidienne
   - Axe X: `transaction_date`
   - Valeurs: `SUM(amount)`
   - Ligne de tendance activée

7. **Graphique Secteurs** - Répartition par Type
   - Légende: `transaction_type`
   - Valeurs: `COUNT(transaction_id)`

8. **Matrix** - Canal × Type
   - Lignes: `channel`
   - Colonnes: `transaction_type`
   - Valeurs: `SUM(amount)`

**Filtres Globaux**:
- Date (transaction_date)
- Canal (channel)
- Statut (status)

---

### Dashboard 2: Analyse Temporelle

**Objectif**: Évolution dans le temps

**Source**: Vue `banking.daily_summary`

**Visuels**:
1. **Graphique Aires Empilées**
   - Axe X: `transaction_date`
   - Valeurs: `total_amount`
   - Légende: `channel`
   - Empilé: Oui

2. **Graphique Courbes Multiple**
   - Axe X: `transaction_date`
   - Valeurs: `transaction_count`, `avg_amount`
   - Double axe Y

3. **Table**
   - Colonnes: transaction_date, channel, transaction_count, total_amount, avg_amount
   - Tri: transaction_date DESC
   - Formatage conditionnel sur total_amount

4. **KPI**
   - Valeur: `AVERAGE(avg_amount)`
   - Objectif: 1000
   - Tendance: Comparaison mois précédent

**Mesures DAX**:
```dax
Total Amount = SUM(daily_summary[total_amount])
Avg Transaction = AVERAGE(daily_summary[avg_amount])
MoM Growth = 
    DIVIDE(
        [Total Amount] - CALCULATE([Total Amount], DATEADD(transaction_date, -1, MONTH)),
        CALCULATE([Total Amount], DATEADD(transaction_date, -1, MONTH))
    )
```

---

### Dashboard 3: Détection d'Anomalies

**Objectif**: Identifier transactions inhabituelles

**Source**: Vue `banking.high_value_transactions`

**Visuels**:
1. **Table** - Transactions Suspectes
   - Colonnes: transaction_id, account_id, amount, location, channel
   - Filtre: amount > 5000
   - Mise en forme: Rouge pour amount > 10000

2. **Graphique Barres** - Top 10 Comptes
   - Axe: account_id
   - Valeurs: SUM(amount)
   - Limite: Top 10
   - Tri: Décroissant

3. **Carte Géographique**
   - Localisation: location
   - Taille: SUM(amount)
   - Couleur: COUNT(transaction_id)

4. **Scatter Plot**
   - Axe X: amount
   - Axe Y: balance_after
   - Détails: account_id
   - Détection outliers

**Alertes Suggérées**:
- Transaction unique > $10,000
- Plus de 5 transactions > $5,000 par compte/jour
- Transactions en devises étrangères > $5,000

---

### Dashboard 4: Performance des Canaux

**Objectif**: Analyser l'efficacité des canaux

**Visuels**:
1. **Funnel Chart**
   - Catégorie: channel
   - Valeurs: SUM(amount)
   - Ordre: Volume décroissant

2. **Graphique Colonnes Empilées**
   - Axe: channel
   - Valeurs: COUNT(transaction_id)
   - Légende: status (Completed, Pending, Failed)

3. **Carte** - Taux de Réussite
   - Mesure: `DIVIDE(COUNTROWS(FILTER(transactions, [status]="Completed")), COUNTROWS(transactions))`
   - Format: `0.0%`

4. **Table Comparaison**
   - Lignes: channel
   - Valeurs: transaction_count, success_rate, avg_amount

**Mesures DAX**:
```dax
Success Rate = 
    DIVIDE(
        CALCULATE(COUNTROWS(transactions), transactions[status]="Completed"),
        COUNTROWS(transactions)
    )

ATM Percentage = 
    DIVIDE(
        CALCULATE(COUNTROWS(transactions), transactions[channel]="ATM"),
        COUNTROWS(transactions)
    )
```

---

## Monitoring et Observabilité

### Spark UI (http://localhost:4040)

**Jobs Tab**: 
- Nombre de jobs exécutés
- Durée de chaque job
- Succès/échecs

**Stages Tab**:
- Détails des transformations
- Nombre de tasks
- Shuffle read/write
- Input/output size

**Storage Tab**:
- RDDs/DataFrames en cache
- Utilisation mémoire

**SQL Tab**:
- Plans d'exécution des requêtes
- Optimisations appliquées
- Temps par opération

**Metrics Clés**:
- **Duration**: Temps total < 1 min pour 1000 records
- **Shuffle**: < 10 MB pour ce dataset
- **Input Size**: ~200 KB (CSV) → 100 KB (Parquet compressé)

---

## Optimisations Appliquées

### 1. Partitionnement
- **Colonne**: transaction_date
- **Bénéfice**: Skip de partitions pour requêtes filtrées par date
- **Exemple**: Query sur une seule date lit 1 partition au lieu de 365

### 2. Format Columnaire (Parquet)
- **Bénéfice**: Lecture seulement des colonnes nécessaires
- **Exemple**: Query SUM(amount) ne lit que la colonne amount

### 3. Compression
- **Codec**: Snappy (par défaut)
- **Ratio**: ~50% de réduction
- **Trade-off**: Compression rapide vs taille optimale

### 4. Vues Pré-agrégées
- **daily_summary**: Évite GROUP BY répétés
- **high_value_transactions**: Filtre pré-appliqué

### 5. Iceberg Metadata
- **Manifest files**: Skip de fichiers entiers
- **Statistics**: Min/max values par fichier
- **Bloom filters**: Tests d'existence rapides

---

## Architecture Scalable

Ce design fonctionne de **1,000 à 1 milliard de transactions** avec ces modifications:

### Pour 1 million de transactions:
- Augmenter Spark memory: `.config("spark.driver.memory", "4g")`
- Utiliser plus de partitions: `.repartition(50)`

### Pour 100 millions+ (Production):
- Cluster Spark (AWS EMR, Databricks, Azure Synapse)
- Stockage distribué (S3, ADLS, HDFS)
- Iceberg table properties: `write.target-file-size-bytes=536870912` (512 MB)

### Pour Streaming Temps Réel:
- Spark Structured Streaming
- Kafka comme source
- Micro-batches (5 sec intervals)

---

## Sécurité (Production)

### Contrôle d'Accès
- Hive: Row-level security avec Apache Ranger
- PowerBI: Sécurité au niveau des lignes (RLS)

### Chiffrement
- At-rest: Parquet encryption
- In-transit: SSL/TLS pour Spark SQL

### Audit
- Iceberg: Historique complet des modifications
- Spark: Logs d'exécution

---

## Résumé des Intégrations

```
[1] GenerateBankingData.scala
    ↓ (Génère CSV)
    
[2] SparkIngestorApp.scala
    ↓ (Lit CSV, écrit Parquet + Iceberg + Vues)
    
[3] Spark Hive Metastore
    ↓ (Catalogue des vues SQL)
    
[4] PowerBI Desktop
    ↓ (Se connecte via Parquet ou Spark SQL)
    
[5] Dashboards Interactifs
    (Insights visuels pour décideurs)
```

**Chaque composant est découplé** = Remplaçable indépendamment
- CSV → Kafka stream
- PowerBI → Tableau / Looker
- Iceberg → Delta Lake / Hudi

