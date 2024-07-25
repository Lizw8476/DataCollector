package com.streamsets.pipeline.lib.couchbase;

import com.couchbase.client.java.AsyncBucket;
import com.couchbase.client.java.Cluster;
import com.couchbase.client.java.CouchbaseCluster;
import com.couchbase.client.java.env.CouchbaseEnvironment;
import com.couchbase.client.java.env.DefaultCouchbaseEnvironment;
import com.couchbase.client.java.error.BucketDoesNotExistException;
import com.couchbase.client.java.error.InvalidPasswordException;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.couchbase.AuthenticationType;
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.lib.connection.couchbase.EnvConfig;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.couchbase.Groups;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rx.Scheduler;

public class Couchbase2Connector {
   private final CouchbaseEnvironment env;
   private final Cluster cluster;
   private final AuthenticationType authenticationType;
   private final Map buckets = new HashMap();
   private volatile boolean isClosed;
   private static final String INSTANCE = "couchbase_client";
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase2Connector.class);

   private Couchbase2Connector(CouchbaseConnection connection, List issues, Stage.Context context) {
      DefaultCouchbaseEnvironment.Builder builder = DefaultCouchbaseEnvironment.builder();
      this.authenticationType = connection.credentials.version;
      if (connection.couchbase.kvTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter kvTimeout to {}", connection.couchbase.kvTimeout);
         builder.kvTimeout(connection.couchbase.kvTimeout);
      }

      if (connection.couchbase.connectTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter connectTimeout to {}", connection.couchbase.connectTimeout);
         builder.connectTimeout(connection.couchbase.connectTimeout);
      }

      if (connection.couchbase.disconnectTimeout > 0L) {
         LOG.debug("Setting SDK Environment parameter disconnectTimeout to {}", connection.couchbase.disconnectTimeout);
         builder.disconnectTimeout(connection.couchbase.disconnectTimeout);
      }

      if (connection.tls.tlsEnabled) {
         LOG.debug("Enabling TLS");
         builder.sslEnabled(true);
         if (connection.tls.useRemoteKeyStore) {
            LOG.debug("Using remote keystore");
         } else {
            LOG.debug("Using keystore: {}", connection.tls.keyStoreFilePath);
         }

         builder.sslKeystore(connection.tls.getKeyStore());
         if (connection.tls.useRemoteTrustStore) {
            LOG.debug("Using remote truststore");
         } else {
            LOG.debug("Using truststore: {}", connection.tls.keyStoreFilePath);
         }

         builder.sslTruststore(connection.tls.getTrustStore());
      }

      if (connection.couchbase.envConfigs != null) {
         Iterator var5 = connection.couchbase.envConfigs.iterator();

         while(var5.hasNext()) {
            EnvConfig envConfig = (EnvConfig)var5.next();
            if (!envConfig.name.isEmpty()) {
               try {
                  Object value;
                  switch (envConfig.type) {
                     case INT:
                        value = Integer.parseInt(envConfig.value);
                        break;
                     case LONG:
                        value = Long.parseLong(envConfig.value);
                        break;
                     case DOUBLE:
                        value = Double.parseDouble(envConfig.value);
                        break;
                     case BOOLEAN:
                        value = Boolean.parseBoolean(envConfig.value);
                        break;
                     default:
                        value = envConfig.value;
                  }

                  LOG.debug("Setting custom SDK Environment parameter, name: {}, type: {}, value: {}", new Object[]{envConfig.name, envConfig.type.getClassName(), envConfig.value});
                  builder.getClass().getMethod(envConfig.name, envConfig.type.getClassName()).invoke(builder, value);
               } catch (NoSuchMethodException var9) {
                  LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_03, var9, new Object[]{"config.connection.envConfigs", var9.getMessage()}));
                  issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.envConfigs", ValidationErrors.COUCHBASE_VALIDATION_03, new Object[]{var9.toString(), var9}));
               } catch (Exception var10) {
                  LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_04, var10, new Object[]{"config.connection.envConfigs", var10.getMessage()}));
                  issues.add(context.createConfigIssue(Groups.COUCHBASE.name(), "config.connection.envConfigs", ValidationErrors.COUCHBASE_VALIDATION_04, new Object[]{var10.toString(), var10}));
               }
            }
         }
      }

      LOG.debug("Creating CouchbaseEnvironment");
      this.env = builder.build();
      LOG.debug("Connecting to cluster with nodes {}", connection.couchbase.nodes);
      this.cluster = CouchbaseCluster.create(this.env, new String[]{connection.couchbase.nodes});
      if (connection.credentials.version == AuthenticationType.USER) {
         try {
            LOG.debug("Using user authentication");
            this.cluster.authenticate(connection.credentials.userName.get(), connection.credentials.userPassword.get());
         } catch (Exception var8) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_01, var8, new Object[]{"config.connection.userPassword", var8.getMessage()}));
            issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.connection.credentials.userPassword", ValidationErrors.COUCHBASE_VALIDATION_01, new Object[]{var8.toString(), var8}));
         }
      }

   }

   public AsyncBucket bucket(String bucket) {
      LOG.debug("Getting bucket: {}", bucket);
      return (AsyncBucket)this.buckets.get(bucket);
   }

   public void openBucket(String bucket, String bucketPassword) {
      LOG.debug("Opening bucket: {}", bucket);
      this.buckets.computeIfAbsent(bucket, (key) -> {
         try {
            if (this.authenticationType == AuthenticationType.BUCKET) {
               try {
                  LOG.debug("Using bucket authentication");
                  LOG.debug("Opening bucket {}", bucket);
                  return this.cluster.openBucket(bucket, bucketPassword).async();
               } catch (InvalidPasswordException var5) {
                  LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_01, var5, new Object[]{var5.getMessage()}));
                  throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_01, new Object[]{var5.toString(), var5});
               }
            } else {
               try {
                  LOG.debug("Opening bucket {}", bucket);
                  return this.cluster.openBucket(bucket).async();
               } catch (InvalidPasswordException var6) {
                  LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_01, var6, new Object[]{var6.getMessage()}));
                  throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_01, new Object[]{var6.toString(), var6});
               }
            }
         } catch (BucketDoesNotExistException var7) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_02, var7, new Object[]{var7.getMessage()}));
            throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_02, new Object[]{var7.toString(), var7});
         } catch (Exception var8) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_00, var8, new Object[]{var8.getMessage()}));
            throw new StageException(ValidationErrors.COUCHBASE_VALIDATION_00, new Object[]{var8.toString(), var8});
         }
      });
   }

   public static synchronized Couchbase2Connector getInstance(CouchbaseConnection connection, List issues, Stage.Context context) {
      Map runnerSharedMap = context.getStageRunnerSharedMap();
      if (runnerSharedMap.containsKey("couchbase_client")) {
         LOG.debug("Using existing instance of Couchbase2Connector");
      } else {
         LOG.debug("Couchbase2Connector not yet instantiated. Creating new instance");
         validateConfig(connection, issues, context);
         if (issues.isEmpty()) {
            runnerSharedMap.put("couchbase_client", new Couchbase2Connector(connection, issues, context));
         }
      }

      return (Couchbase2Connector)runnerSharedMap.get("couchbase_client");
   }

   public Scheduler getScheduler() {
      return this.env.scheduler();
   }

   public synchronized void close() {
      if (!this.isClosed) {
         if (!this.buckets.isEmpty()) {
            LOG.debug("Closing Couchbase bucket");
            this.buckets.forEach((name, bucket) -> {
               bucket.close();
            });
         }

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
         connection.tls.init(context, Groups.COUCHBASE.name(), "config.connection.tls.", issues);
      }

      if (connection.credentials.version == null) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_15, new Object[]{"config.connection.credentials.version"}));
         issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.connection.credentials.version", ValidationErrors.COUCHBASE_VALIDATION_15, new Object[0]));
      }

      if (connection.credentials.version == AuthenticationType.USER) {
         if (connection.credentials.userName == null) {
            LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_11, new Object[]{"config.connection.credentials.userName"}));
            issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.connection.credentials.userName", ValidationErrors.COUCHBASE_VALIDATION_11, new Object[0]));
         }

         if (connection.credentials.userPassword == null) {
            LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_12, new Object[]{"config.connection.credentials.userPassword"}));
            issues.add(context.createConfigIssue(Groups.CREDENTIALS.name(), "config.connection.credentials.userPassword", ValidationErrors.COUCHBASE_VALIDATION_12, new Object[0]));
         }
      }

   }
}
