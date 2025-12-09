package com.strategya2ai

import sttp.client3._

object LivySubmit {
  def main(args: Array[String]): Unit = {
    // URL du serveur Livy
    val livyUrl = "http://localhost:8998/batches" // À adapter si besoin

    // URL HTTP du JAR accessible depuis le conteneur Livy (via python -m http.server sur l'hôte)
    val jarUrl = "http://host.docker.internal:8000/scala-spark-1.0-SNAPSHOT.jar"

    // Payload JSON pour soumettre le job Spark
    val payload =
      s"""
        |{
        |  "file": "$jarUrl",
        |  "className": "com.strategya2ai.SparkIngestorApp",
        |  "args": [],
        |  "conf": {"spark.master": "spark://spark-hive-iceberg:7077"}
        |}
      """.stripMargin

    // Initialise le backend HTTP
    val backend = HttpURLConnectionBackend()
    val request = basicRequest
      .body(payload)
      .contentType("application/json")
      .post(uri"$livyUrl")

    // Envoie la requête et affiche la réponse Livy
    val response = request.send(backend)
    println(response.body)
  }
}
