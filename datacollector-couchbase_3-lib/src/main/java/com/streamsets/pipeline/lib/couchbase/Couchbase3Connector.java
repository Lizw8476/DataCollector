package com.streamsets.pipeline.lib.couchbase;

import com.couchbase.client.core.env.CertificateAuthenticator;
import com.couchbase.client.core.error.BucketNotFoundException;
import com.couchbase.client.core.error.IndexFailureException;
import com.couchbase.client.java.AsyncCollection;
import com.couchbase.client.java.Cluster;
import com.couchbase.client.java.ClusterOptions;
import com.couchbase.client.java.codec.JacksonJsonSerializer;
import com.couchbase.client.java.env.ClusterEnvironment;
import com.couchbase.client.java.json.JsonValueModule;
import com.couchbase.client.java.manager.collection.ScopeSpec;
import com.couchbase.client.java.query.QueryOptions;
import com.couchbase.client.java.query.QueryResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.lib.connection.couchbase.EnvConfig;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.origin.couchbase.Groups;
import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.scheduler.Scheduler;

public class Couchbase3Connector {
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase3Connector.class);
   private static final String INSTANCE = "couchbase_client";
   private static final String COUCHBASE_ERROR_CODE_SCOPE = "\"code\":12021";
   private static final String COUCHBASE_ERROR_CODE_COLLECTION = "\"code\":12003";
   private final ClusterEnvironment env;
   private Cluster cluster;
   private volatile boolean isClosed;
   private final Map buckets = new HashMap();

   private Couchbase3Connector(CouchbaseConnection connection, List issues, Stage.Context context) {
      ClusterEnvironment.Builder builder = ClusterEnvironment.builder();
      if (connection.couchbase.kvTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter kvTimeout to {}", connection.couchbase.kvTimeout);
         builder.timeoutConfig().kvTimeout(Duration.ofMillis(connection.couchbase.kvTimeout));
      }

      if (connection.couchbase.connectTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter connectTimeout to {}", connection.couchbase.connectTimeout);
         builder.timeoutConfig().connectTimeout(Duration.ofMillis(connection.couchbase.connectTimeout));
      }

      if (connection.couchbase.disconnectTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter disconnectTimeout to {}", connection.couchbase.disconnectTimeout);
         builder.timeoutConfig().disconnectTimeout(Duration.ofMillis(connection.couchbase.disconnectTimeout));
      }

      if (connection.tls.tlsEnabled) {
         LOG.debug("Enabling TLS");
         builder.securityConfig().enableTls(true);
         if (connection.tls.useRemoteTrustStore) {
            LOG.debug("Using remote truststore");
         } else {
            LOG.debug("Using truststore: {}", connection.tls.keyStoreFilePath);
         }

         builder.securityConfig().trustStore(connection.tls.getTrustStore());
      }

      if (connection.couchbase.envConfigs != null) {
         Iterator var5 = connection.couchbase.envConfigs.iterator();

         while(var5.hasNext()) {
            EnvConfig envConfig = (EnvConfig)var5.next();
            if (!envConfig.name.isEmpty()) {
               LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_14, new Object[0]));
               issues.add(context.createConfigIssue("COUCHBASE", "connection.envConfigs", ValidationErrors.COUCHBASE_VALIDATION_14, new Object[0]));
            }
         }
      }

      LOG.debug("Registering Json Serializers and Deserializers");
      ObjectMapper mapper = new ObjectMapper();
      SimpleModule module = new SimpleModule();
      module.addDeserializer(CouchbaseDocument.class, new CouchbaseDeserializer());
      mapper.registerModule(module);
      mapper.registerModule(new JsonValueModule());
      builder.jsonSerializer(JacksonJsonSerializer.create(mapper));
      LOG.debug("Creating CouchbaseEnvironment");
      this.env = builder.build();

      try {
         ClusterOptions clusterOptions;
         if (connection.tls.getKeyStore() != null) {
            LOG.info("Authenticating with Certificate");
            CertificateAuthenticator authenticator = CertificateAuthenticator.fromKeyStore(connection.tls.getKeyStore(), connection.tls.keyStorePassword.get());
            clusterOptions = ClusterOptions.clusterOptions(authenticator).environment(this.env);
         } else {
            LOG.info("Authenticating with User/Password");
            clusterOptions = ClusterOptions.clusterOptions(connection.credentials.userName.get(), connection.credentials.userPassword.get()).environment(this.env);
         }

         LOG.debug("Connecting to cluster with nodes {}", connection.couchbase.nodes);
         this.cluster = Cluster.connect(connection.couchbase.nodes, clusterOptions);
      } catch (Exception var10) {
         LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_01, var10, new Object[]{"connection.userPassword", var10.getMessage()}));
         issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "connection.userPassword", ValidationErrors.COUCHBASE_VALIDATION_01, new Object[]{var10.toString(), var10}));
      }

      try {
         this.cluster.query("SELECT 1", (QueryOptions)QueryOptions.queryOptions().timeout(Duration.ofMillis(connection.couchbase.connectTimeout)));
      } catch (Exception var9) {
         LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_01, var9, new Object[]{"config.connection.couchbase.nodes", var9.getMessage()}));
         issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.couchbase.nodes", ValidationErrors.COUCHBASE_VALIDATION_01, new Object[]{var9}));
      }

   }

   public static synchronized Couchbase3Connector getInstance(CouchbaseConnection connection, List issues, Stage.Context context) {
      Map runnerSharedMap = context.getStageRunnerSharedMap();
      if (runnerSharedMap.containsKey("couchbase_client")) {
         LOG.debug("Using existing instance of CouchbaseConnector");
      } else {
         LOG.debug("CouchbaseConnector not yet instantiated. Creating new instance");
         validateConfig(connection, issues, context);
         if (issues.isEmpty()) {
            runnerSharedMap.put("couchbase_client", new Couchbase3Connector(connection, issues, context));
         }
      }

      return (Couchbase3Connector)runnerSharedMap.get("couchbase_client");
   }

   public Scheduler getScheduler() {
      return this.env.scheduler();
   }

   public AsyncCollection getLocation(CouchbaseLocation location) {
      LOG.debug("Opening bucket: {}; scope: {}; collection: {};", new Object[]{location.getBucket(), location.getScope(), location.getCollection()});
      return (AsyncCollection)this.buckets.computeIfAbsent(location, (key) -> {
         this.validate(location);
         return this.cluster.bucket(location.getBucket()).scope(location.getScope()).collection(location.getCollection()).async();
      });
   }

   public QueryResult query(String query) {
      return this.cluster.query(query);
   }

   public Set getAllBuckets() {
      return this.cluster.buckets().getAllBuckets().keySet();
   }

   public Map getAllCollections(String bucket) {
      Map collections = new HashMap();
      Iterator var3 = this.cluster.bucket(bucket).collections().getAllScopes().iterator();

      while(var3.hasNext()) {
         ScopeSpec scopeSpec = (ScopeSpec)var3.next();
         collections.put(scopeSpec, scopeSpec.collections());
      }

      return collections;
   }

   public void validate(CouchbaseLocation location) {
      LOG.debug("Validating bucket: {}; scope: {}; collection: {};", new Object[]{location.getBucket(), location.getScope(), location.getCollection()});

      try {
         this.cluster.buckets().getBucket(location.getBucket());
         String validationQuery = String.format("SELECT * FROM `%s`.`%s`.`%s` WHERE 0=1", location.getBucket(), location.getScope(), location.getCollection());
         LOG.debug("Executing bucket validation query {}", validationQuery);
         this.cluster.query(validationQuery).rowsAs(Map.class);
      } catch (IndexFailureException var3) {
         if (var3.getMessage().contains("\"code\":12021")) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_00, var3, new Object[]{location.getScope(), var3.getMessage()}));
            throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_00, new Object[]{"Scope", location.getScope(), var3});
         } else if (var3.getMessage().contains("\"code\":12003")) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_00, var3, new Object[]{location.getCollection(), var3.getMessage()}));
            throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_00, new Object[]{"Collection", location.getCollection(), var3});
         } else {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_02, var3, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var3.getMessage()}));
            throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_02, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var3.toString(), var3});
         }
      } catch (BucketNotFoundException var4) {
         LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_00, var4, new Object[]{"Bucket", location.getBucket(), var4.getMessage()}));
         throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_00, new Object[]{"Bucket", location.getBucket(), var4});
      } catch (Exception var5) {
         LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_02, var5, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var5.getMessage()}));
         throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_02, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var5.toString(), var5});
      }
   }

   public synchronized void close() {
      this.buckets.clear();
      if (!this.isClosed) {
         if (this.cluster != null) {
            LOG.debug("Disconnecting Couchbase cluster");
            this.cluster.disconnect();
         }

         if (this.env != null) {
            LOG.debug("Shutting down Couchbase environment");
            this.env.shutdown();
         }

         this.isClosed = true;
      }

   }

   private static void validateConfig(CouchbaseConnection connection, List issues, Stage.Context context) {
      if (connection.couchbase.nodes == null) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_07, new Object[]{"config.connection.couchbase.nodes"}));
         issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.couchbase.nodes", ValidationErrors.COUCHBASE_VALIDATION_07, new Object[0]));
      }

      if (connection.couchbase.kvTimeout < 0L) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_08, new Object[]{"config.connection.couchbase.kvTimeout"}));
         issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.couchbase.kvTimeout", ValidationErrors.COUCHBASE_VALIDATION_08, new Object[0]));
      }

      if (connection.couchbase.connectTimeout < 0L) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_09, new Object[]{"config.connection.couchbase.connectTimeout"}));
         issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.couchbase.connectTimeout", ValidationErrors.COUCHBASE_VALIDATION_09, new Object[0]));
      }

      if (connection.couchbase.disconnectTimeout < 0L) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_10, new Object[]{"config.connection.couchbase.disconnectTimeout"}));
         issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.couchbase.disconnectTimeout", ValidationErrors.COUCHBASE_VALIDATION_10, new Object[0]));
      }

      if (connection.tls.tlsEnabled) {
         connection.tls.init(context, Groups.COUCHBASE.name(), "config.connection.couchbase.tls.", issues);
      }

      if (connection.credentials.userName == null) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_11, new Object[]{"config.connection.credentials.userName"}));
         issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.connection.credentials.userName", ValidationErrors.COUCHBASE_VALIDATION_11, new Object[0]));
      }

      if (connection.credentials.userPassword == null) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_12, new Object[]{"config.credentials.userPassword"}));
         issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.credentials.userPassword", ValidationErrors.COUCHBASE_VALIDATION_12, new Object[0]));
      }

   }
}
