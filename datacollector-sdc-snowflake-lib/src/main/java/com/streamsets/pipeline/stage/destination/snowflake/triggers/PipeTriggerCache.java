package com.streamsets.pipeline.stage.destination.snowflake.triggers;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.net.URL;
import java.security.PrivateKey;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.ExecutionException;
import javax.sql.DataSource;
import net.snowflake.ingest.SimpleIngestManager;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PipeTriggerCache implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(PipeTriggerCache.class);
   private final String user;
   private final String role;
   private final String database;
   private final String stageDatabase;
   private final String stageSchema;
   private final String stage;
   private final String schemaName;
   private final String pipePrefix;
   private final DataSource dataSource;
   private final boolean isUpperCase;
   private final String fileFormat;
   private final String onErrorConfig;
   private final LoadingCache cache;

   PipeTriggerCache(final String accountIdentifier, final String user, String role, final PrivateKey privateKey, String database, String schemeName, String stageDatabase, String stageSchema, String stage, final URL url, String pipePrefix, DataSource dataSource, boolean isUpperCase, int cacheSize, String fileFormat, String onErrorConfig) {
      this.user = user;
      this.role = role;
      this.database = database;
      this.stageDatabase = stageDatabase;
      this.stageSchema = stageSchema;
      this.stage = stage;
      this.schemaName = schemeName;
      this.pipePrefix = pipePrefix;
      this.dataSource = dataSource;
      this.isUpperCase = isUpperCase;
      this.fileFormat = fileFormat;
      this.onErrorConfig = onErrorConfig;
      this.cache = CacheBuilder.newBuilder().maximumSize((long)cacheSize).build(new CacheLoader() {
         public @NotNull PipeTrigger load(@NotNull String tableName) throws Exception {
            PipeTriggerCache.this.createPipeIfNotExists(tableName);
            SimpleIngestManager ingestManager = new SimpleIngestManager(accountIdentifier, user, PipeTriggerCache.this.getPipeName(tableName), privateKey, url.getProtocol(), url.getHost(), url.getPort());
            return new PipeTrigger(ingestManager);
         }
      });
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      try {
         return ((PipeTrigger)this.cache.get(tableDef.getName())).process(tableDef, stagedFile);
      } catch (ExecutionException var6) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
         String pipeName = this.getPipeName(tableDef.getName());
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_69, var6, new Object[]{pipeName, stagedFile, errorInformation}));
         throw new StageException(Errors.SNOWFLAKE_69, new Object[]{pipeName, stagedFile, errorInformation});
      }
   }

   private String getPipeName(String table) {
      return String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.database, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.schemaName, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.pipePrefix + "_" + table, this.isUpperCase));
   }

   private String getFQTableName(String table) {
      return String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.database, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.schemaName, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(table, this.isUpperCase));
   }

   private String getFQStageName() {
      return String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.stageDatabase, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.stageSchema, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.stage, this.isUpperCase));
   }

   private String getFQFileFormatName() {
      return String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.database, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.schemaName, this.isUpperCase), SqlSchemaUtils.getQuotedEntityName(this.fileFormat, this.isUpperCase));
   }

   private void createPipeIfNotExists(String table) throws SQLException {
      String pipeName = this.getPipeName(table);

      try {
         Connection conn = this.dataSource.getConnection();

         try {
            Statement s = conn.createStatement();

            try {
               this.switchToRoleIfNeeded(s);
               String createStatement = String.format("CREATE PIPE IF NOT EXISTS %s AS COPY INTO %s FROM @%s FILE_FORMAT = ( FORMAT_NAME = '%s' ) %s\n", pipeName, this.getFQTableName(table), this.getFQStageName(), this.getFQFileFormatName(), this.onErrorConfig.equals("DEFAULT") ? "" : "ON_ERROR = " + this.onErrorConfig);
               LOG.info("Creating pipe using: '{}'", createStatement);
               s.execute(createStatement);
            } catch (Throwable var9) {
               if (s != null) {
                  try {
                     s.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (s != null) {
               s.close();
            }
         } catch (Throwable var10) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var7) {
                  var10.addSuppressed(var7);
               }
            }

            throw var10;
         }

         if (conn != null) {
            conn.close();
         }

      } catch (SQLException var11) {
         LOG.error("Error while creating pipe: " + pipeName, var11);
         throw var11;
      }
   }

   private void switchToRoleIfNeeded(Statement s) throws SQLException {
      String newRole = null;
      if (!StringUtils.isEmpty(this.role)) {
         newRole = this.role;
      } else {
         String defaultRole = this.getDefaultRole(s);
         if (!StringUtils.isEmpty(defaultRole)) {
            newRole = defaultRole;
         }
      }

      if (!StringUtils.isEmpty(newRole)) {
         LOG.info("Switching to role {}.", newRole);
         s.execute(String.format("USE ROLE %s\n", newRole));
      }

   }

   private String getDefaultRole(Statement s) throws SQLException {
      String defaultRole = null;
      ResultSet rs = s.executeQuery(String.format("DESCRIBE USER %s\n", this.user));

      try {
         while(rs.next()) {
            String property = rs.getString("property");
            if ("DEFAULT_ROLE".equals(property)) {
               defaultRole = rs.getString("value");
               if (defaultRole.equals("null")) {
                  defaultRole = null;
               }
               break;
            }
         }
      } catch (Throwable var7) {
         if (rs != null) {
            try {
               rs.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (rs != null) {
         rs.close();
      }

      return defaultRole;
   }
}
