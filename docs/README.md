# Documentation - Banking Analytics Pipeline

## 📋 Table des Matières

### 1. [Guide d'Exécution](01-SETUP-AND-RUN.md)
**Commencez ici** - Guide pas à pas pour exécuter le pipeline

**Contenu** :
- Prérequis et compilation
- Étape 1 : Compilation Maven
- Étape 2 : Génération des données (1000 transactions)
- Étape 3 : Pipeline Spark (CSV → Parquet → Iceberg)
- Étape 4 : Connexion PowerBI (2 méthodes)
- Étape 5 : Création de dashboards
- Tests de bout en bout
- Diagramme d'intégration complet
- Script d'exécution automatique

**Pour qui** : Développeurs qui veulent exécuter le pipeline

**Temps de lecture** : 15 minutes  
**Temps d'exécution** : 2 minutes

---

### 2. [Architecture & PowerBI](02-ARCHITECTURE-POWERBI.md)
Architecture technique et intégration PowerBI

**Contenu** :
- Stack technologique (Spark, Iceberg, Hive)
- Flux de données détaillé
- Composants du système :
  - Génération de données
  - Pipeline Spark (ETL)
  - Couche de stockage (Parquet, Iceberg)
  - Intégration PowerBI
- 4 dashboards recommandés avec DAX
- Monitoring via Spark UI
- Optimisations appliquées
- Scalabilité (1K → 1B transactions)

**Pour qui** : Architectes et développeurs qui veulent comprendre le système

**Temps de lecture** : 30 minutes

---

### 3. [Référence & Troubleshooting](03-REFERENCE-TROUBLESHOOTING.md)
Commandes, résolution de problèmes, configuration avancée

**Contenu** :
- Commandes essentielles (copier-coller)
- Structure des fichiers et données
- 10+ problèmes courants avec solutions :
  - BUILD FAILURE
  - Port déjà utilisé
  - CSV non trouvé
  - PowerBI ne charge pas
  - Out of Memory
  - Spark UI inaccessible
  - Et plus...
- Messages de succès attendus
- Logs et debug
- Performance benchmarks
- Configuration avancée
- Automatisation Airflow

**Pour qui** : Tous, pour référence quotidienne et dépannage

**Temps de lecture** : 10 minutes (parcourir au besoin)

---

## 🚀 Par où Commencer ?

### Je veux juste exécuter le pipeline
→ [01-SETUP-AND-RUN.md](01-SETUP-AND-RUN.md)

### Je veux comprendre comment ça fonctionne
→ [02-ARCHITECTURE-POWERBI.md](02-ARCHITECTURE-POWERBI.md)

### J'ai un problème ou besoin d'une commande
→ [03-REFERENCE-TROUBLESHOOTING.md](03-REFERENCE-TROUBLESHOOTING.md)

---

## 📊 Flux de Documentation

```
[NOUVEAU]
    ↓
01-SETUP-AND-RUN.md (Exécuter le pipeline)
    ↓
    ✅ Pipeline fonctionne
    ↓
02-ARCHITECTURE-POWERBI.md (Comprendre l'architecture)
    ↓
    ✅ Comprendre pourquoi chaque composant
    ↓
03-REFERENCE-TROUBLESHOOTING.md (Référence quotidienne)
    ↓
    ✅ Résoudre problèmes + config avancée
```

---

## 🎯 Résumé du Système

**Input** : Fichier CSV (1000 transactions bancaires)  
**Traitement** : Apache Spark (DataFrame transformations)  
**Stockage** : Parquet (optimisé) + Iceberg (ACID) + Hive Views  
**Output** : PowerBI Dashboards  

**Temps** : ~2 minutes par exécution  
**Technologies** : Spark 3.4.1, Iceberg 1.4.3, Hive, PowerBI  

---

## 📁 Fichiers du Projet

### Applications Scala
- `src/main/scala/com/strategya2ai/GenerateBankingData.scala` - Générateur
- `src/main/scala/com/strategya2ai/SparkIngestorApp.scala` - Pipeline principal
- `src/main/scala/com/strategya2ai/SparkApp.scala` - App de base

### Automatisation
- `run-pipeline.ps1` - Script PowerShell automatique
- `banking_etl_dag.py` - DAG Airflow pour orchestration
- `powerbi-template.json` - Configuration dashboards PowerBI

### Configuration
- `pom.xml` - Dépendances Maven

---

## 🆘 Aide Rapide

**BUILD FAILURE ?**
```powershell
mvn clean install -U
```

**Port 4040 utilisé ?**
```scala
.config("spark.ui.port", "4041")
```

**PowerBI ne charge pas ?**
- Vérifier chemin : `C:\tmp\banking_data\parquet\transactions`
- Utiliser "Dossier" pas "Fichier"

**Plus de problèmes ?**  
→ [03-REFERENCE-TROUBLESHOOTING.md](03-REFERENCE-TROUBLESHOOTING.md)

---

## ✅ Checklist Rapide

- [ ] Java 11+ installé
- [ ] Maven fonctionne (`mvn -version`)
- [ ] Projet compilé (`mvn clean install`)
- [ ] CSV généré (1001 lignes)
- [ ] Pipeline Spark exécuté avec succès
- [ ] Parquet créé dans `C:\tmp\banking_data\parquet\`
- [ ] Spark UI accessible (http://localhost:4040)
- [ ] PowerBI connecté et données chargées

---

**Documentation maintenue à jour** - Dernière mise à jour : 2025-12-04

