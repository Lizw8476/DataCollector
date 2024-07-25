package com.streamsets.pipeline.common;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.common.redis.RedisConnection;
import com.streamsets.pipeline.stage.common.redis.RedisConnectionGroups;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

@StageDef(
   version = 1,
   label = "Redis Connection Verifier",
   description = "Verifies connections for Redis",
   upgraderDef = "upgrader/RedisConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(RedisConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_REDIS",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class RedisConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(RedisConnection.class);
   private static final String REDIS_PROTO_PATTERN = "^redis((s?)|(-socket)|(-sentinel)):\\/\\/.*";
   private static final int REDIS_TIMEOUT = 60;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_REDIS",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public RedisConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      if (!this.connection.uri.matches("^redis((s?)|(-socket)|(-sentinel)):\\/\\/.*")) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("REDIS", "connection.uri", Errors.REDIS_00, new Object[]{this.connection.uri}));
      }

      if (issues.isEmpty()) {
         JedisPoolConfig poolConfig = new JedisPoolConfig();

         try {
            JedisPool pool = new JedisPool(poolConfig, URI.create(this.connection.uri), 60000);

            try {
               Jedis jedis = pool.getResource();

               try {
                  String userInfo = URI.create(this.connection.uri).getUserInfo();
                  if (userInfo != null && userInfo.split(":", 2).length > 0) {
                     jedis.clientSetname(userInfo.split(":", 2)[0]);
                  }

                  jedis.ping();
               } catch (Throwable var9) {
                  if (jedis != null) {
                     try {
                        jedis.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (jedis != null) {
                  jedis.close();
               }
            } catch (Throwable var10) {
               try {
                  pool.close();
               } catch (Throwable var7) {
                  var10.addSuppressed(var7);
               }

               throw var10;
            }

            pool.close();
         } catch (Exception var11) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue("REDIS", "connection.uri", Errors.REDIS_01, new Object[]{this.connection.uri, var11.getMessage()}));
         }
      }

      return issues;
   }
}
