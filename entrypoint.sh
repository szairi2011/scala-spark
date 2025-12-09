#!/bin/bash
# Démarre Spark master et worker
/opt/spark/sbin/start-master.sh
/opt/spark/sbin/start-worker.sh spark://localhost:7077
# Démarre Livy en mode serveur REST
/opt/livy/bin/livy-server start
# Garde le conteneur actif
/bin/bash

