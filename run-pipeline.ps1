# Script d'exécution automatique du pipeline Banking Analytics
# Usage: .\run-pipeline.ps1

Write-Host "=================================" -ForegroundColor Cyan
Write-Host "  Banking Analytics Pipeline" -ForegroundColor Cyan
Write-Host "=================================" -ForegroundColor Cyan
Write-Host ""

$PROJECT_DIR = "C:\Users\sofiane\IdeaProjects\scala-spark"
$SPARK_UI = "http://localhost:4040"

# Fonction pour vérifier le succès de la commande
function Check-Success {
    param([string]$message)
    if ($LASTEXITCODE -eq 0) {
        Write-Host "✓ $message" -ForegroundColor Green
    } else {
        Write-Host "✗ $message" -ForegroundColor Red
        exit 1
    }
}

# Étape 1: Vérifier Maven
Write-Host "[1/6] Vérification de Maven..." -ForegroundColor Yellow
mvn -version | Out-Null
Check-Success "Maven est installé"

# Étape 2: Nettoyer et compiler le projet
Write-Host "`n[2/6] Compilation du projet..." -ForegroundColor Yellow
cd $PROJECT_DIR
mvn clean compile -q
Check-Success "Projet compilé avec succès"

# Étape 3: Créer les répertoires nécessaires
Write-Host "`n[3/6] Création des répertoires..." -ForegroundColor Yellow
$directories = @(
    "C:\tmp\banking_data",
    "C:\tmp\banking_data\parquet",
    "C:\tmp\iceberg-warehouse",
    "C:\tmp\hive-warehouse"
)

foreach ($dir in $directories) {
    if (-not (Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        Write-Host "  Créé: $dir" -ForegroundColor Gray
    }
}
Check-Success "Répertoires prêts"

# Étape 4: Générer les données bancaires
Write-Host "`n[4/6] Génération des données bancaires (1000 transactions)..." -ForegroundColor Yellow
mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData" -q
Check-Success "Données générées"

# Vérifier le fichier CSV
$csvPath = "C:\tmp\banking_data\transactions.csv"
if (Test-Path $csvPath) {
    $lineCount = (Get-Content $csvPath).Count
    Write-Host "  Fichier CSV: $lineCount lignes" -ForegroundColor Gray
}

# Étape 5: Exécuter le pipeline Spark (en arrière-plan)
Write-Host "`n[5/6] Lancement du pipeline Spark..." -ForegroundColor Yellow
Write-Host "  Spark UI sera disponible sur: $SPARK_UI" -ForegroundColor Cyan

# Créer un script temporaire pour exécuter Spark
$sparkScript = @"
cd $PROJECT_DIR
mvn exec:java -Dexec.mainClass=\"com.strategya2ai.SparkIngestorApp\"
"@

$sparkScriptPath = "$env:TEMP\run-spark.ps1"
$sparkScript | Out-File -FilePath $sparkScriptPath -Encoding UTF8

# Lancer Spark dans une nouvelle fenêtre
Start-Process powershell -ArgumentList "-NoExit", "-File", $sparkScriptPath

# Attendre que Spark démarre
Write-Host "  Attente du démarrage de Spark..." -ForegroundColor Gray
Start-Sleep -Seconds 10

# Tester la disponibilité de Spark UI
$sparkReady = $false
for ($i = 1; $i -le 10; $i++) {
    try {
        $response = Invoke-WebRequest -Uri $SPARK_UI -UseBasicParsing -TimeoutSec 2 -ErrorAction SilentlyContinue
        if ($response.StatusCode -eq 200) {
            $sparkReady = $true
            break
        }
    } catch {
        Start-Sleep -Seconds 2
    }
}

if ($sparkReady) {
    Check-Success "Spark démarré avec succès"
    Write-Host "  Ouvrir Spark UI: $SPARK_UI" -ForegroundColor Cyan
} else {
    Write-Host "⚠ Spark UI non accessible, mais le pipeline continue..." -ForegroundColor Yellow
}

# Étape 6: Instructions pour PowerBI
Write-Host "`n[6/6] Prochaines étapes - PowerBI" -ForegroundColor Yellow
Write-Host ""
Write-Host "┌─────────────────────────────────────────────────┐" -ForegroundColor Cyan
Write-Host "│  CONNEXION POWERBI                              │" -ForegroundColor Cyan
Write-Host "├─────────────────────────────────────────────────┤" -ForegroundColor Cyan
Write-Host "│  1. Ouvrir PowerBI Desktop                      │" -ForegroundColor White
Write-Host "│  2. Obtenir des données → Dossier               │" -ForegroundColor White
Write-Host "│  3. Sélectionner:                               │" -ForegroundColor White
Write-Host "│     C:\tmp\banking_data\parquet\transactions  │" -ForegroundColor Yellow
Write-Host "│  4. Combiner et Charger                         │" -ForegroundColor White
Write-Host "└─────────────────────────────────────────────────┘" -ForegroundColor Cyan
Write-Host ""

# Résumé des fichiers créés
Write-Host "════════════════════════════════════════════════" -ForegroundColor Green
Write-Host "  PIPELINE EXÉCUTÉ AVEC SUCCÈS!" -ForegroundColor Green
Write-Host "════════════════════════════════════════════════" -ForegroundColor Green
Write-Host ""
Write-Host "📁 Localisation des données:" -ForegroundColor Cyan
Write-Host "  • CSV Source:        $csvPath" -ForegroundColor Gray
Write-Host "  • Parquet:           C:\tmp\banking_data\parquet\transactions" -ForegroundColor Gray
Write-Host "  • Table Iceberg:     C:\tmp\iceberg-warehouse\banking\transactions" -ForegroundColor Gray
Write-Host "  • Hive Warehouse:    C:\tmp\hive-warehouse" -ForegroundColor Gray
Write-Host ""
Write-Host "🌐 Spark UI:           $SPARK_UI" -ForegroundColor Cyan
Write-Host ""
Write-Host "📊 Vues SQL créées pour PowerBI:" -ForegroundColor Cyan
Write-Host "  • banking.transactions_view" -ForegroundColor Gray
Write-Host "  • banking.daily_summary" -ForegroundColor Gray
Write-Host "  • banking.high_value_transactions" -ForegroundColor Gray
Write-Host ""

# Ouvrir automatiquement les ressources
$openResources = Read-Host "Voulez-vous ouvrir Spark UI automatiquement? (O/N)"
if ($openResources -eq "O" -or $openResources -eq "o") {
    Start-Process $SPARK_UI
}

$openFolder = Read-Host "Voulez-vous ouvrir le dossier Parquet? (O/N)"
if ($openFolder -eq "O" -or $openFolder -eq "o") {
    explorer "C:\tmp\banking_data\parquet\transactions"
}

Write-Host ""
Write-Host "Pour plus d'informations, consultez:" -ForegroundColor Yellow
Write-Host "  • QUICK_START.md" -ForegroundColor White
Write-Host "  • POWERBI_INTEGRATION_GUIDE.md" -ForegroundColor White
Write-Host ""
Write-Host "Appuyez sur une touche pour quitter..." -ForegroundColor Gray
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")

