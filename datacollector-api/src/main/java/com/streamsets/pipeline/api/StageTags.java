package com.streamsets.pipeline.api;

public enum StageTags {
   ADLS("ADLS"),
   ADLS1("ADLS1"),
   ADLS2("ADLS2"),
   AMAZON("Amazon"),
   API("API"),
   ATLAS("Atlas"),
   AURORA("Aurora"),
   AWS("AWS"),
   AZURE("Azure"),
   BIGQUERY("BigQuery"),
   BLOB("BLOB"),
   BULK("BULK"),
   BULKLOAD("BULKLOAD"),
   CDC("CDC"),
   CLIENT("Client"),
   CLOUD("Cloud"),
   COAP("CoAP"),
   CODE("Code"),
   CONNX("CONNX"),
   CONSUMER("Consumer"),
   CRM("CRM"),
   CRON("Cron"),
   DATA("Data"),
   DATABRICKS("Databricks"),
   DIRECTORY("Directory"),
   DISTRIBUTED("Distributed"),
   ELASTICSEARCH("Elasticsearch"),
   EMAIL("Email"),
   EVENT("Event"),
   EXECUTOR("Executor"),
   FILE("File"),
   FILESYSTEM("FileSystem"),
   FINISHER("Finisher"),
   FIREHOSE("Firehose"),
   FTP("FTP"),
   FTPS("FTPS"),
   FS("FS"),
   GCP("GCP"),
   GEN1("Gen1"),
   GEN2("Gen2"),
   GOOGLE("Google"),
   GROOVY("Groovy"),
   HADOOP("Hadoop"),
   HANA("HANA"),
   HDFS("HDFS"),
   HIVE("Hive"),
   HTTP("HTTP"),
   HTTPS("HTTPS"),
   HUB("Hub"),
   IBM("IBM"),
   IOT("IOT"),
   JAVASCRIPT("JavaScript"),
   JDBC("JDBC"),
   JMS("JMS"),
   JOBS("Jobs"),
   JSON("JSON"),
   JYTHON("Jython"),
   KAFKA("Kafka"),
   KINESIS("Kinesis"),
   LAKE("Lake"),
   LAUNCHER("Launcher"),
   LOCAL("Local"),
   MAIL("mail"),
   MAPR("MapR"),
   MAPREDUCE("MapReduce"),
   MARIADB("MariaDB"),
   MICROSOFT("Microsoft"),
   MONGO("Mongo"),
   MONGODB("MongoDB"),
   MQ("MQ"),
   MQTT("MQTT"),
   MULTITOPIC("Multitopic"),
   MYSQL("MySQL"),
   NIFI("NiFi"),
   OPC("OPC"),
   OPLOG("OPLOG"),
   ORACLE("Oracle"),
   PIPELINE("Pipeline"),
   PLATFORM("Platform"),
   POSTGRES("Postgres"),
   POSTGRESQL("PostgreSQL"),
   PRODUCER("Producer"),
   PROTOCOL("Protocol"),
   PUB("Pub"),
   PULSAR("Pulsar"),
   QUERY("Query"),
   RABBIT("Rabbit"),
   RABBITMQ("RabbitMQ"),
   REDIS("Redis"),
   REST("REST"),
   S3("S3"),
   SAG("SAG"),
   SALESFORCE("Salesforce"),
   SALESFORCE_2_0("2.0"),
   SAP("SAP"),
   SCHEDULER("Scheduler"),
   SCRIPT("Script"),
   SCRIPTING("Scripting"),
   SECURE("Secure"),
   SERVER("Server"),
   SERVICE("Service"),
   SFTP("SFTP"),
   SHELL("Shell"),
   SNOWFLAKE("Snowflake"),
   SOFTWAREAG("SoftwareAG"),
   SOLACE("Solace"),
   SPARK("Spark"),
   SQL("SQL"),
   SQL_SERVER("SQL Server"),
   SQS("SQS"),
   STANDALONE("Standalone"),
   START("Start"),
   STORAGE("Storage"),
   STREAMS("Streams"),
   STREAMSETS("StreamSets"),
   SUB("Sub"),
   SUBSCRIBER("Subscriber"),
   TAIL("Tail"),
   TCP("TCP"),
   TELEMETRY("Telemetry"),
   TIBCO("Tibco"),
   TIME("Time"),
   TRANSFER("Transfer"),
   UA("UA"),
   UDP("UDP"),
   VIRTUALIZATION("Virtualization"),
   WEBSOCKET("Web Socket");

   final String value;

   private StageTags(String value) {
      this.value = value;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static StageTags[] $values() {
      return new StageTags[]{ADLS, ADLS1, ADLS2, AMAZON, API, ATLAS, AURORA, AWS, AZURE, BIGQUERY, BLOB, BULK, BULKLOAD, CDC, CLIENT, CLOUD, COAP, CODE, CONNX, CONSUMER, CRM, CRON, DATA, DATABRICKS, DIRECTORY, DISTRIBUTED, ELASTICSEARCH, EMAIL, EVENT, EXECUTOR, FILE, FILESYSTEM, FINISHER, FIREHOSE, FTP, FTPS, FS, GCP, GEN1, GEN2, GOOGLE, GROOVY, HADOOP, HANA, HDFS, HIVE, HTTP, HTTPS, HUB, IBM, IOT, JAVASCRIPT, JDBC, JMS, JOBS, JSON, JYTHON, KAFKA, KINESIS, LAKE, LAUNCHER, LOCAL, MAIL, MAPR, MAPREDUCE, MARIADB, MICROSOFT, MONGO, MONGODB, MQ, MQTT, MULTITOPIC, MYSQL, NIFI, OPC, OPLOG, ORACLE, PIPELINE, PLATFORM, POSTGRES, POSTGRESQL, PRODUCER, PROTOCOL, PUB, PULSAR, QUERY, RABBIT, RABBITMQ, REDIS, REST, S3, SAG, SALESFORCE, SALESFORCE_2_0, SAP, SCHEDULER, SCRIPT, SCRIPTING, SECURE, SERVER, SERVICE, SFTP, SHELL, SNOWFLAKE, SOFTWAREAG, SOLACE, SPARK, SQL, SQL_SERVER, SQS, STANDALONE, START, STORAGE, STREAMS, STREAMSETS, SUB, SUBSCRIBER, TAIL, TCP, TELEMETRY, TIBCO, TIME, TRANSFER, UA, UDP, VIRTUALIZATION, WEBSOCKET};
   }

   public static class Constants {
      public static final String ADLS = "ADLS";
      public static final String ADLS1 = "ADLS1";
      public static final String ADLS2 = "ADLS2";
      public static final String AMAZON = "Amazon";
      public static final String API = "API";
      public static final String ATLAS = "Atlas";
      public static final String AURORA = "Aurora";
      public static final String AWS = "AWS";
      public static final String AZURE = "Azure";
      public static final String BIGQUERY = "BigQuery";
      public static final String BLOB = "BLOB";
      public static final String BULK = "BULK";
      public static final String BULKLOAD = "BULKLOAD";
      public static final String CDC = "CDC";
      public static final String CLIENT = "Client";
      public static final String CLOUD = "Cloud";
      public static final String COAP = "CoAP";
      public static final String CODE = "Code";
      public static final String CONNX = "CONNX";
      public static final String CONSUMER = "Consumer";
      public static final String CRM = "CRM";
      public static final String CRON = "Cron";
      public static final String DATA = "Data";
      public static final String DATABRICKS = "Databricks";
      public static final String DIRECTORY = "Directory";
      public static final String DISTRIBUTED = "Distributed";
      public static final String ELASTICSEARCH = "Elasticsearch";
      public static final String EMAIL = "Email";
      public static final String EVENT = "Event";
      public static final String EXECUTOR = "Executor";
      public static final String FILE = "File";
      public static final String FILESYSTEM = "FileSystem";
      public static final String FINISHER = "Finisher";
      public static final String FIREHOSE = "Firehose";
      public static final String FTP = "FTP";
      public static final String FTPS = "FTPS";
      public static final String FS = "FS";
      public static final String GCP = "GCP";
      public static final String GEN1 = "Gen1";
      public static final String GEN2 = "Gen2";
      public static final String GOOGLE = "Google";
      public static final String GROOVY = "Groovy";
      public static final String HADOOP = "Hadoop";
      public static final String HANA = "HANA";
      public static final String HDFS = "HDFS";
      public static final String HIVE = "Hive";
      public static final String HTTP = "HTTP";
      public static final String HTTPS = "HTTPS";
      public static final String HUB = "Hub";
      public static final String IBM = "IBM";
      public static final String IOT = "IOT";
      public static final String JAVASCRIPT = "JavaScript";
      public static final String JDBC = "JDBC";
      public static final String JMS = "JMS";
      public static final String JOBS = "Jobs";
      public static final String JSON = "JSON";
      public static final String JYTHON = "Jython";
      public static final String KAFKA = "Kafka";
      public static final String KINESIS = "Kinesis";
      public static final String LAKE = "Lake";
      public static final String LAUNCHER = "Launcher";
      public static final String LOCAL = "Local";
      public static final String MAIL = "mail";
      public static final String MAPR = "MapR";
      public static final String MAPREDUCE = "MapReduce";
      public static final String MARIADB = "MariaDB";
      public static final String MICROSOFT = "Microsoft";
      public static final String MONGO = "Mongo";
      public static final String MONGODB = "MongoDB";
      public static final String MQ = "MQ";
      public static final String MQTT = "MQTT";
      public static final String MULTITOPIC = "Multitopic";
      public static final String MYSQL = "MySQL";
      public static final String NIFI = "NiFi";
      public static final String OPC = "OPC";
      public static final String OPLOG = "OPLOG";
      public static final String ORACLE = "Oracle";
      public static final String PIPELINE = "Pipeline";
      public static final String PLATFORM = "Platform";
      public static final String POSTGRES = "Postgres";
      public static final String POSTGRESQL = "PostgreSQL";
      public static final String PRODUCER = "Producer";
      public static final String PROTOCOL = "Protocol";
      public static final String PUB = "Pub";
      public static final String PULSAR = "Pulsar";
      public static final String QUERY = "Query";
      public static final String RABBIT = "Rabbit";
      public static final String RABBITMQ = "RabbitMQ";
      public static final String REDIS = "Redis";
      public static final String REST = "REST";
      public static final String S3 = "S3";
      public static final String SAG = "SAG";
      public static final String SALESFORCE = "Salesforce";
      public static final String SALESFORCE_2_0 = "2.0";
      public static final String SAP = "SAP";
      public static final String SCHEDULER = "Scheduler";
      public static final String SCRIPT = "Script";
      public static final String SCRIPTING = "Scripting";
      public static final String SECURE = "Secure";
      public static final String SERVER = "Server";
      public static final String SERVICE = "Service";
      public static final String SFTP = "SFTP";
      public static final String SHELL = "Shell";
      public static final String SNOWFLAKE = "Snowflake";
      public static final String SOFTWAREAG = "SoftwareAG";
      public static final String SOLACE = "Solace";
      public static final String SPARK = "Spark";
      public static final String SQL = "SQL";
      public static final String SQL_SERVER = "SQL Server";
      public static final String SQS = "SQS";
      public static final String STANDALONE = "Standalone";
      public static final String START = "Start";
      public static final String STORAGE = "Storage";
      public static final String STREAMS = "Streams";
      public static final String STREAMSETS = "StreamSets";
      public static final String SUB = "Sub";
      public static final String SUBSCRIBER = "Subscriber";
      public static final String TAIL = "Tail";
      public static final String TCP = "TCP";
      public static final String TELEMETRY = "Telemetry";
      public static final String TIBCO = "Tibco";
      public static final String TIME = "Time";
      public static final String TRANSFER = "Transfer";
      public static final String UA = "UA";
      public static final String UDP = "UDP";
      public static final String VIRTUALIZATION = "Virtualization";
      public static final String WEBSOCKET = "Web Socket";

      Constants() {
      }
   }
}
