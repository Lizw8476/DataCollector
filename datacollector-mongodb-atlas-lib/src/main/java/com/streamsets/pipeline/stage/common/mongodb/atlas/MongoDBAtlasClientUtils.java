package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoCompressor;
import com.mongodb.MongoConfigurationException;
import com.mongodb.MongoCredential;
import com.mongodb.MongoException;
import com.mongodb.ReadPreference;
import com.mongodb.ServerAddress;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.lib.mongodb.atlas.security.TLSUtils;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.net.ssl.SSLContext;
import org.apache.commons.io.IOUtils;
import org.bson.Document;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasClientUtils {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasClientUtils.class);
   private static final String MONGO_LDAP_EXTERNAL = "$external";
   private MongoClient mongoClient;
   private MongoDatabase mongoDatabase;
   private MongoCollection mongoCollection;
   private final MongoDBAtlasCoreConfigBean configBean;
   private final Stage.Context context;
   private List issues;
   private final WriteConcern writeConcern;
   private final ReadPreference readPreference;
   private MongoClientSettings.Builder settings;
   private HashMap collectionInfo;
   private Document serverInfo = null;
   private String serverVersion = null;

   public static MongoDBAtlasClientUtils create(Stage.Context context, MongoDBAtlasCoreConfigBean configBean) {
      return new MongoDBAtlasClientUtils(context, configBean);
   }

   public MongoDBAtlasClientUtils(Stage.Context context, MongoDBAtlasCoreConfigBean configBean) {
      this.context = context;
      this.configBean = configBean;
      this.readPreference = Objects.isNull(configBean.readPreference) ? ReadPreference.secondaryPreferred() : configBean.readPreference.getReadPreference();
      this.writeConcern = Objects.isNull(configBean.writeConcern) ? WriteConcern.JOURNALED : configBean.writeConcern.getWriteConcern();
   }

   public MongoDBAtlasClientUtils verifyConnectivity(List issues) throws MongoException, NullPointerException {
      this.initializeConnectionOnly(issues);
      if (issues.isEmpty()) {
         if (Objects.isNull(this.mongoDatabase)) {
            throw new NullPointerException("Database cannot be null");
         }

         this.mongoDatabase.runCommand(new Document("ping", 1));
      }

      return this;
   }

   private void getServerInfo() {
      if (Objects.nonNull(this.mongoDatabase)) {
         this.serverInfo = this.mongoDatabase.runCommand(new Document("buildinfo", 1));
         this.serverVersion = (String)this.serverInfo.get("version");
      }

   }

   public String getServerVersion() {
      return this.serverVersion;
   }

   public MongoDBAtlasClientUtils initializeConnectionOnly(List issues) {
      this.issues = issues;

      try {
         this.mongoClient = this.createClient();
      } catch (MongoException var5) {
         issues.add(MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.context, this.configBean, var5).asConfigIssue());
      } catch (Exception var6) {
         issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_00, new Object[]{var6.getMessage()}));
      }

      if (issues.isEmpty() && !this.configBean.database.isEmpty()) {
         try {
            this.mongoDatabase = this.createMongoDatabase();
            this.storeCollectionInfo();
            this.getServerInfo();
         } catch (MongoException var3) {
            issues.add(MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.context, this.configBean, var3).asConfigIssue());
         } catch (Exception var4) {
            issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_00, new Object[]{var4.getMessage()}));
         }
      }

      return this;
   }

   private void storeCollectionInfo() {
      this.collectionInfo = new HashMap();
      if (Objects.nonNull(this.mongoDatabase)) {
         this.mongoDatabase.listCollections().forEach((c) -> {
            Document options = (Document)c.get("options");
            if (Objects.isNull(options) || !options.containsKey("capped")) {
               options = new Document();
               options.put("capped", false);
            }

            this.collectionInfo.put((String)c.get("name"), options);
         });
      }

   }

   public boolean collectionIsCapped() {
      return this.collectionIsCapped(this.configBean.collection);
   }

   public boolean collectionIsCapped(String collection) {
      Document options = (Document)this.collectionInfo.get(collection);
      boolean isCapped = false;
      if (Objects.nonNull(options)) {
         isCapped = (Boolean)options.get("capped");
      }

      return isCapped;
   }

   public MongoDBAtlasClientUtils initialize(List issues) {
      this.initializeConnectionOnly(issues);
      if (issues.isEmpty() && !this.configBean.collection.isEmpty() && Objects.nonNull(this.mongoDatabase)) {
         this.mongoCollection = this.createMongoCollection();
      }

      return this;
   }

   public MongoClient getMongoClient() {
      return this.mongoClient;
   }

   public void destroy() {
      if (this.mongoClient != null) {
         IOUtils.closeQuietly(this.mongoClient, null);
      }

   }

   public MongoDatabase getMongoDatabase() {
      return this.mongoDatabase;
   }

   public MongoCollection getMongoCollection() {
      return this.mongoCollection;
   }

   public MongoDatabase switchMongoDatabase(String database) throws IllegalArgumentException {
      LOG.debug("Switching to Mongo Database {}", this.configBean.database);
      if (Objects.nonNull(this.mongoDatabase) && this.mongoDatabase.getName().equals(database)) {
         return this.mongoDatabase;
      } else {
         this.mongoDatabase = this.mongoClient.getDatabase(database);
         if (!Objects.isNull(this.readPreference)) {
            this.mongoDatabase = this.mongoDatabase.withReadPreference(this.readPreference);
         } else if (!Objects.isNull(this.writeConcern)) {
            this.mongoDatabase = this.mongoDatabase.withWriteConcern(this.writeConcern);
         }

         return this.mongoDatabase;
      }
   }

   public MongoCollection switchMongoCollection(String collection) throws IllegalArgumentException {
      LOG.debug("Switching to Mongo Collection {}", collection);
      this.mongoCollection = this.mongoDatabase.getCollection(collection);
      this.mongoCollection.withReadPreference(this.readPreference);
      this.mongoCollection.withWriteConcern(this.writeConcern);
      return this.mongoCollection;
   }

   private ConnectionString createConnectionString(String connectionString) {
      ConnectionString mongoURI = null;

      try {
         mongoURI = new ConnectionString(connectionString);
      } catch (IllegalArgumentException var4) {
         this.issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_00, new Object[]{var4.getMessage()}));
      } catch (MongoConfigurationException var5) {
         this.issues.add(MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.context, this.configBean, var5).asConfigIssue());
      }

      return mongoURI;
   }

   private MongoClient createClient() {
      MongoClient client = null;
      ConnectionString mongoURI = this.createConnectionString(this.configBean.connection.connectionString);
      if (this.issues.isEmpty() && !Objects.isNull(mongoURI)) {
         List credentials;
         if (!mongoURI.isSrvProtocol()) {
            credentials = this.validateServerList(mongoURI.getHosts());
            if (this.configBean.isSingleMode) {
               mongoURI = this.createConnectionString(((ServerAddress)credentials.get(0)).toString());
            }
         }

         if (!this.issues.isEmpty()) {
            return null;
         } else {
            this.createSettings(mongoURI);
            LOG.debug("Loading credentials from Credentials tab");

            try {
               credentials = this.createCredentials(this.configBean.connection, this.configBean.database);
            } catch (StageException var6) {
               this.issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_34, new Object[]{var6.toString()}));
               return null;
            }

            if (credentials.isEmpty() && Objects.nonNull(mongoURI)) {
               LOG.debug("Loading credentials from URI");
               Optional var10000 = Optional.ofNullable(mongoURI.getCredential());
               Objects.requireNonNull(credentials);
               var10000.ifPresent(credentials::add);
            }

            if (!credentials.isEmpty()) {
               MongoCredential cred = (MongoCredential)credentials.get(0);
               this.settings.credential(cred);
               LOG.debug("Credential is {}", cred);
            }

            try {
               LOG.debug("Creating Mongo Client");
               client = MongoClients.create(this.settings.build());
            } catch (Exception var5) {
               this.issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_01, new Object[]{var5.toString()}));
            }

            return client;
         }
      } else {
         return null;
      }
   }

   private MongoDatabase createMongoDatabase() {
      if (this.configBean.database.contains("${")) {
         return null;
      } else {
         LOG.debug("Attaching to Mongo Database {}", this.configBean.database);
         MongoDatabase db = null;

         try {
            db = this.mongoClient.getDatabase(this.configBean.database);
            if (!Objects.isNull(this.readPreference)) {
               db.withReadPreference(this.readPreference);
            } else if (!Objects.isNull(this.writeConcern)) {
               db.withWriteConcern(this.writeConcern);
            }
         } catch (IllegalArgumentException var3) {
            this.issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.DATABASE.group(), MongoDBAtlasParameters.DATABASE.path(), MongoDBErrors.MONGODB_02, new Object[]{this.configBean.database, var3.toString()}));
         }

         return db;
      }
   }

   private MongoCollection createMongoCollection() {
      if (this.configBean.collection.contains("${")) {
         return null;
      } else if (Objects.isNull(this.configBean.database)) {
         LOG.debug("Mongo Database object is null.  Can't create collection {}", this.configBean.collection);
         return null;
      } else {
         LOG.debug("Attaching to Mongo Collection {}", this.configBean.collection);
         MongoCollection collection = null;

         try {
            if (!Objects.isNull(this.readPreference)) {
               collection = this.mongoDatabase.getCollection(this.configBean.collection).withReadPreference(this.readPreference);
            } else if (!Objects.isNull(this.writeConcern)) {
               collection = this.mongoDatabase.getCollection(this.configBean.collection).withWriteConcern(this.writeConcern);
            }
         } catch (IllegalArgumentException var3) {
            this.issues.add(this.context.createConfigIssue(MongoDBAtlasParameters.COLLECTION.group(), MongoDBAtlasParameters.COLLECTION.path(), MongoDBErrors.MONGODB_03, new Object[]{this.configBean.collection, var3.toString()}));
         }

         return collection;
      }
   }

   public boolean collectionExists() {
      return this.collectionExists(this.configBean.collection);
   }

   private boolean collectionExists(String collection) {
      if (Objects.isNull(this.mongoDatabase)) {
         return false;
      } else {
         MongoCursor var2 = this.mongoDatabase.listCollectionNames().iterator();

         String coll;
         do {
            if (!var2.hasNext()) {
               return false;
            }

            coll = (String)var2.next();
         } while(!collection.equalsIgnoreCase(coll));

         return true;
      }
   }

   public boolean databaseExists() {
      return this.databaseExists(this.configBean.database);
   }

   private boolean databaseExists(String database) {
      if (Objects.isNull(this.mongoClient)) {
         return false;
      } else {
         MongoCursor var2 = this.mongoClient.listDatabaseNames().iterator();

         String db;
         do {
            if (!var2.hasNext()) {
               return false;
            }

            db = (String)var2.next();
         } while(!database.equalsIgnoreCase(db));

         return true;
      }
   }

   private void createSettings(ConnectionString mongoURI) {
      this.settings = MongoClientSettings.builder().applicationName(this.configBean.applicationName).applyConnectionString(mongoURI);
      if (!Objects.isNull(this.readPreference)) {
         this.settings.readPreference(this.readPreference);
      }

      if (!Objects.isNull(this.writeConcern)) {
         this.settings.writeConcern(this.writeConcern);
      }

      this.settings.uuidRepresentation(this.configBean.uuidMode.getUuidRepresentation());
      this.applySslSettingsIfConfigured();
      this.applySettingIfConfigured(MongoDBAtlasParameters.CONNECTION_POOL_MAX_CONNECTIONS, this.configBean.connectionPoolMaxConnections);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CONNECTION_POOL_MIN_CONNECTIONS, this.configBean.connectionPoolMinConnections);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CONNECTION_POOL_MAX_CONNECTION_IDLE_TIME, this.configBean.connectionPoolMaxConnectionIdleTime);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CONNECTION_POOL_MAX_CONNECTION_LIFE_TIME, this.configBean.connectionPoolMaxConnectionLifeTime);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CONNECTION_POOL_CONNECTION_MAX_WAIT_TIME, this.configBean.connectionPoolConnectionMaxWaitTime);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SERVER_HEARTBEAT_FREQUENCY, this.configBean.serverHeartbeatFrequency);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SERVER_HEARTBEAT_FREQUENCY, this.configBean.serverHeartbeatFrequency);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SERVER_MIN_HEARTBEAT_FREQUENCY, this.configBean.serverMinHeartbeatFrequency);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SOCKET_CONNECTION_TIMEOUT, this.configBean.socketConnectionTimeout);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SOCKET_READ_TIMEOUT, this.configBean.socketReadTimeout);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SOCKET_SEND_BUFFER, this.configBean.socketSendBuffer);
      this.applySettingIfConfigured(MongoDBAtlasParameters.SOCKET_RECEIVE_BUFFER, this.configBean.socketReceiveBuffer);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CLUSTER_SERVER_SELECTION_TIMEOUT, this.configBean.clusterServerSelectionTimeout);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CLUSTER_LOCAL_THRESHOLD, this.configBean.clusterLocalThreshold);
      this.applySettingIfConfigured(MongoDBAtlasParameters.CLUSTER_REQUIRED_REPLICA_SET_NAME, this.configBean.clusterRequiredReplicaSetName);
      this.applyCompressionSettingsIfConfigured();
   }

   private void applyCompressionSettingsIfConfigured() {
      if (this.configBean.connection.compressionType == null) {
         this.configBean.connection.compressionType = CompressionType.NONE;
      }

      if (this.configBean.connection.compressionType != CompressionType.NONE) {
         MongoCompressor compressor = null;
         switch (this.configBean.connection.compressionType) {
            case SNAPPY:
               compressor = MongoCompressor.createSnappyCompressor();
               break;
            case ZLIB:
               compressor = MongoCompressor.createZlibCompressor();
               break;
            case ZSTANDARD:
               compressor = MongoCompressor.createZstdCompressor();
         }

         if (compressor != null) {
            this.settings.compressorList(Collections.singletonList(compressor));
         }
      }

   }

   private void applySslSettingsIfConfigured() {
      SSLContext tlsContext = TLSUtils.generateTlsContextIfNeeded(this.context, this.issues, this.configBean.connection);
      this.settings.applyToSslSettings((b) -> {
         b.enabled(!this.configBean.connection.tlsMode.equals(TLSMode.NONE)).invalidHostNameAllowed(this.configBean.connection.tlsInvalidHostNameAllowed).context(tlsContext);
      });
   }

   private void applySettingIfConfigured(MongoDBAtlasParameters parameter, int paramValue) {
      if (paramValue > 0) {
         switch (parameter) {
            case CONNECTION_POOL_MAX_CONNECTIONS:
               this.settings.applyToConnectionPoolSettings((b) -> {
                  b.maxSize(paramValue);
               });
               break;
            case CONNECTION_POOL_MIN_CONNECTIONS:
               this.settings.applyToConnectionPoolSettings((b) -> {
                  b.minSize(paramValue);
               });
               break;
            case CONNECTION_POOL_MAX_CONNECTION_IDLE_TIME:
               this.settings.applyToConnectionPoolSettings((b) -> {
                  b.maxConnectionIdleTime((long)paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case CONNECTION_POOL_MAX_CONNECTION_LIFE_TIME:
               this.settings.applyToConnectionPoolSettings((b) -> {
                  b.maxWaitTime((long)paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case SERVER_HEARTBEAT_FREQUENCY:
               this.settings.applyToServerSettings((b) -> {
                  b.heartbeatFrequency((long)paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case SERVER_MIN_HEARTBEAT_FREQUENCY:
               this.settings.applyToServerSettings((b) -> {
                  b.minHeartbeatFrequency((long)paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case SOCKET_CONNECTION_TIMEOUT:
               this.settings.applyToSocketSettings((b) -> {
                  b.connectTimeout(paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case SOCKET_READ_TIMEOUT:
               this.settings.applyToSocketSettings((b) -> {
                  b.readTimeout(paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case SOCKET_SEND_BUFFER:
               this.settings.applyToSocketSettings((b) -> {
                  b.sendBufferSize(paramValue);
               });
               break;
            case SOCKET_RECEIVE_BUFFER:
               this.settings.applyToSocketSettings((b) -> {
                  b.receiveBufferSize(paramValue);
               });
               break;
            case CLUSTER_SERVER_SELECTION_TIMEOUT:
               this.settings.applyToClusterSettings((b) -> {
                  b.serverSelectionTimeout((long)paramValue, TimeUnit.MILLISECONDS);
               });
               break;
            case CLUSTER_LOCAL_THRESHOLD:
               this.settings.applyToClusterSettings((b) -> {
                  b.localThreshold((long)paramValue, TimeUnit.MILLISECONDS);
               });
         }

      }
   }

   private void applySettingIfConfigured(@NotNull MongoDBAtlasParameters parameter, @NotNull String paramValue) {
      if (!paramValue.isEmpty() && parameter.equals(MongoDBAtlasParameters.CLUSTER_REQUIRED_REPLICA_SET_NAME)) {
         this.settings.applyToClusterSettings((b) -> {
            b.requiredReplicaSetName(paramValue);
         });
      }

   }

   private List createCredentials(MongoDBAtlasConnection connection, String defaultAuthSource) throws StageException {
      MongoCredential credential;
      ArrayList credentials;
      credential = null;
      credentials = new ArrayList(1);
      String authDb = connection.authSource == null ? defaultAuthSource : connection.authSource;
      label21:
      switch (connection.authenticationMethod) {
         case NONE:
            break;
         case LDAP:
            credential = MongoCredential.createPlainCredential(connection.username.get(), "$external", connection.password.get().toCharArray());
            break;
         case USERNAME_PASSWORD:
            switch (connection.authenticationMechanism) {
               case SCRAMSHA1:
                  credential = MongoCredential.createScramSha1Credential(connection.username.get(), authDb, connection.password.get().toCharArray());
                  break label21;
               case SCRAMSHA256:
                  credential = MongoCredential.createScramSha256Credential(connection.username.get(), authDb, connection.password.get().toCharArray());
                  break label21;
               case DEFAULT:
               default:
                  credential = MongoCredential.createCredential(connection.username.get(), connection.authSource, connection.password.get().toCharArray());
                  break label21;
            }
         default:
            credential = MongoCredential.createCredential(connection.username.get(), connection.authSource, connection.password.get().toCharArray());
      }

      if (Objects.nonNull(credential)) {
         credentials.add(credential);
      }

      return credentials;
   }

   private ServerAddress validateServer(String host, List serverIssues) {
      String[] hostPort = host.split(":");
      ServerAddress serverAddress = null;
      if (hostPort.length >= 1 && hostPort.length <= 2) {
         try {
            InetAddress address = InetAddress.getByName(hostPort[0]);
            if (Objects.nonNull(address)) {
               int port = hostPort.length == 1 ? 27017 : Integer.parseInt(hostPort[1]);
               serverAddress = new ServerAddress(hostPort[0], port);
            }
         } catch (UnknownHostException var7) {
            serverIssues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_09, new Object[]{hostPort[0]}));
            LOG.warn(MongoDBErrors.MONGODB_09.getMessage(), hostPort[0], host);
         } catch (NumberFormatException var8) {
            serverIssues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_08, new Object[]{hostPort[1]}));
            LOG.warn(MongoDBErrors.MONGODB_08.getMessage(), hostPort[1]);
         }
      } else {
         serverIssues.add(this.context.createConfigIssue(MongoDBAtlasParameters.CONNECTION_STRING.group(), MongoDBAtlasParameters.CONNECTION_STRING.path(), MongoDBErrors.MONGODB_07, new Object[]{host}));
      }

      return serverAddress;
   }

   private List validateServerList(List hosts) {
      List servers = new ArrayList();
      List serversIssues = new ArrayList();
      int numServersWithIssues = 0;
      Iterator var6 = hosts.iterator();

      while(var6.hasNext()) {
         String host = (String)var6.next();
         List newServerIssues = new ArrayList();
         ServerAddress address = this.validateServer(host, newServerIssues);
         if (!Objects.isNull(address)) {
            servers.add(address);
         }

         if (!newServerIssues.isEmpty()) {
            ++numServersWithIssues;
            serversIssues.addAll(newServerIssues);
         }
      }

      if (numServersWithIssues == hosts.size()) {
         this.issues.addAll(serversIssues);
      }

      return servers;
   }
}
