"""
DAG Airflow pour automatiser le pipeline d'ingestion bancaire quotidien
"""

from airflow import DAG
from airflow.operators.bash import BashOperator
from airflow.operators.python import PythonOperator
from datetime import datetime, timedelta
import os

default_args = {
    'owner': 'banking_team',
    'depends_on_past': False,
    'start_date': datetime(2024, 12, 1),
    'email': ['admin@bank.com'],
    'email_on_failure': True,
    'email_on_retry': False,
    'retries': 2,
    'retry_delay': timedelta(minutes=5),
}

dag = DAG(
    'banking_etl_pipeline',
    default_args=default_args,
    description='Daily banking transaction data ingestion and processing',
    schedule_interval='0 0 * * *',  # Exécution à minuit tous les jours
    catchup=False,
    tags=['banking', 'etl', 'spark', 'powerbi'],
)

# Chemin du projet
project_path = 'C:/Users/sofiane/IdeaProjects/scala-spark'

# Étape 1: Vérifier et créer les répertoires nécessaires
def create_directories():
    """Créer les répertoires nécessaires"""
    dirs = [
        'C:/tmp/banking_data',
        'C:/tmp/banking_data/parquet',
        'C:/tmp/iceberg-warehouse',
        'C:/tmp/hive-warehouse',
    ]
    for dir_path in dirs:
        os.makedirs(dir_path, exist_ok=True)
        print(f"Directory ensured: {dir_path}")

prepare_env = PythonOperator(
    task_id='prepare_environment',
    python_callable=create_directories,
    dag=dag,
)

# Étape 2: Générer les nouvelles données bancaires
generate_data = BashOperator(
    task_id='generate_banking_data',
    bash_command=f'cd {project_path} && mvn exec:java -Dexec.mainClass="com.strategya2ai.GenerateBankingData"',
    dag=dag,
)

# Étape 3: Compiler le projet (si modifications)
compile_project = BashOperator(
    task_id='compile_spark_project',
    bash_command=f'cd {project_path} && mvn clean compile',
    dag=dag,
)

# Étape 4: Exécuter le pipeline Spark d'ingestion
spark_ingestion = BashOperator(
    task_id='spark_data_ingestion',
    bash_command=f'cd {project_path} && mvn exec:java -Dexec.mainClass="com.strategya2ai.SparkIngestorApp"',
    execution_timeout=timedelta(minutes=30),
    dag=dag,
)

# Étape 5: Validation des données
def validate_data():
    """Valider que les données ont été correctement ingérées"""
    import glob

    # Vérifier les fichiers Parquet
    parquet_files = glob.glob('C:/tmp/banking_data/parquet/transactions/**/*.parquet', recursive=True)
    if not parquet_files:
        raise Exception("No Parquet files found!")

    print(f"✓ Found {len(parquet_files)} Parquet files")

    # Vérifier la table Iceberg
    iceberg_path = 'C:/tmp/iceberg-warehouse/banking/transactions'
    if not os.path.exists(iceberg_path):
        raise Exception("Iceberg table not found!")

    print(f"✓ Iceberg table exists at {iceberg_path}")
    return True

validate_ingestion = PythonOperator(
    task_id='validate_data_ingestion',
    python_callable=validate_data,
    dag=dag,
)

# Étape 6: Notification de succès
success_notification = BashOperator(
    task_id='success_notification',
    bash_command='echo "Banking ETL Pipeline completed successfully at $(Get-Date)"',
    dag=dag,
)

# Étape 7 (Optionnel): Rafraîchir PowerBI via API
# Nécessite la configuration de PowerBI Service et credentials
refresh_powerbi = BashOperator(
    task_id='refresh_powerbi_dataset',
    bash_command='echo "PowerBI refresh triggered - implement API call here"',
    dag=dag,
)

# Définir les dépendances du DAG
prepare_env >> generate_data >> compile_project >> spark_ingestion >> validate_ingestion >> [success_notification, refresh_powerbi]

