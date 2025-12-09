# Dockerfile Spark + Hadoop + Hive + Iceberg
FROM apache/spark:3.4.1

USER root

# Installer Hadoop, Hive, unzip et netcat
RUN apt-get update && \
    apt-get install -y --no-install-recommends openjdk-11-jdk wget nano unzip netcat && \
    apt-get clean && rm -rf /var/lib/apt/lists/*

# Copier et installer Hive depuis le dossier local docker-ext-resources
COPY docker-ext-resources/apache-hive-3.1.3-bin.tar.gz /tmp/hive.tar.gz
RUN tar -xzf /tmp/hive.tar.gz -C /opt && \
    rm /tmp/hive.tar.gz && \
    ln -s /opt/apache-hive-3.1.3-bin /opt/hive

ENV HIVE_HOME=/opt/hive
ENV PATH="$PATH:/opt/hive/bin"

# Télécharger automatiquement Iceberg Spark runtime (toujours à jour)
RUN wget https://repo1.maven.org/maven2/org/apache/iceberg/iceberg-spark-runtime-3.4_2.12/1.4.3/iceberg-spark-runtime-3.4_2.12-1.4.3.jar -O /opt/spark/jars/iceberg-spark-runtime-3.4_2.12-1.4.3.jar

# Installer Livy
COPY docker-ext-resources/apache-livy-0.8.0-incubating_2.12-bin.zip /tmp/livy.zip
RUN unzip /tmp/livy.zip -d /opt && \
    rm /tmp/livy.zip && \
    ln -s /opt/apache-livy-0.8.0-incubating_2.12-bin /opt/livy


ENV LIVY_HOME=/opt/livy
ENV PATH="$PATH:/opt/livy/bin"

# Créer dossier de travail
WORKDIR /workspace

# Monter le projet local
VOLUME ["/workspace"]

# Exposer Spark UI
EXPOSE 4040 7077 8998

# Script d'entrée pour lancer Spark et Livy
COPY entrypoint.sh /entrypoint.sh
RUN chmod +x /entrypoint.sh

CMD ["/entrypoint.sh"]
