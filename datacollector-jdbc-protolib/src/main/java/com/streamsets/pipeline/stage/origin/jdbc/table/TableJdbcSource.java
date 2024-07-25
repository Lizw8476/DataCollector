package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategy;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.util.OffsetUtil;
import com.streamsets.pipeline.stage.origin.jdbc.AbstractTableJdbcSource;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableJdbcSource extends AbstractTableJdbcSource {
   public static final String OFFSET_VERSION = "$com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcSource.offset.version$";
   public static final String OFFSET_VERSION_1 = "1";
   public static final String OFFSET_VERSION_2 = "2";
   private static final Logger LOG = LoggerFactory.getLogger(TableJdbcSource.class);

   public TableJdbcSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, TableJdbcConfigBean tableJdbcConfigBean) {
      this(hikariConfigBean, commonSourceConfigBean, tableJdbcConfigBean, UtilsProvider.getTableContextUtil());
   }

   public TableJdbcSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, TableJdbcConfigBean tableJdbcConfigBean, TableContextUtil tableContextUtil) {
      super(hikariConfigBean, commonSourceConfigBean, tableJdbcConfigBean, tableContextUtil);
   }

   protected void checkConnectionAndBootstrap(Stage.Context context, List issues) {
      super.checkConnectionAndBootstrap(context, issues);
   }

   public void validateTableJdbcConfigBean(PushSource.Context context, DatabaseVendor vendor, List issues) {
      issues = this.tableJdbcConfigBean.validateConfigs(context, vendor, issues);
      if (this.tableJdbcConfigBean.numberOfThreads > this.hikariConfigBean.maximumPoolSize) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.maximumPoolSize", JdbcInitErrors.JDBC_INIT_27, new Object[]{this.hikariConfigBean.maximumPoolSize, this.tableJdbcConfigBean.numberOfThreads}));
      }

      if (this.tableJdbcConfigBean.numberOfThreads < this.hikariConfigBean.minIdle) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.ADVANCED.name(), "hikariConfigBean.minIdle", JdbcInitErrors.JDBC_INIT_30, new Object[]{this.hikariConfigBean.minIdle, this.tableJdbcConfigBean.numberOfThreads}));
      }

   }

   protected CacheLoader getTableReadContextCache(ConnectionManager connectionManager, Map offsets) {
      return null;
   }

   protected Map listTablesForConfig(PushSource.Context context, List issues, ConnectionManager connectionManager) throws SQLException, StageException {
      Map allTableContexts = new HashMap();

      try {
         PrimaryKeyWarehouse primaryKeyWarehouse = new PrimaryKeyWarehouse(connectionManager.getConnection());
         int numberOfTables = this.tableJdbcConfigBean.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES ? this.tableJdbcConfigBean.maxNumberOfTables : -1;
         Iterator var11 = this.tableJdbcConfigBean.getTableConfigs().iterator();

         while(var11.hasNext()) {
            TableConfigBean tableConfigBean = (TableConfigBean)var11.next();
            allTableContexts.putAll(this.tableContextUtil.listTablesForConfig(this.hikariConfigBean.getVendor(), (PushSource.Context)this.getContext(), issues, connectionManager.getConnection(), tableConfigBean, new TableJdbcELEvalContext(context, context.createELVars()), this.tableJdbcConfigBean.quoteChar, primaryKeyWarehouse, numberOfTables));
         }

         return allTableContexts;
      } catch (SQLException var9) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var9);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var9, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var9});
      }
   }

   @VisibleForTesting
   protected void handleLastOffset(Map lastOffsets) throws StageException {
      if (lastOffsets != null) {
         if (lastOffsets.containsKey("$com.streamsets.datacollector.pollsource.offset$")) {
            String innerTableOffsetsAsString = (String)lastOffsets.get("$com.streamsets.datacollector.pollsource.offset$");
            if (innerTableOffsetsAsString != null) {
               try {
                  this.getOffsets().putAll(OffsetUtil.deserializeOffsetMap(innerTableOffsetsAsString));
               } catch (IOException var6) {
                  LOG.error("Error when deserializing", var6);
                  throw new StageException(JdbcErrors.JDBC_61, new Object[]{var6});
               }
            }

            this.getOffsets().forEach((tableName, tableOffset) -> {
               ((PushSource.Context)this.getContext()).commitOffset(tableName, tableOffset);
            });
            this.upgradeFromV1();
            ((PushSource.Context)this.getContext()).commitOffset("$com.streamsets.datacollector.pollsource.offset$", null);
         } else {
            String offsetVersion = (String)lastOffsets.remove("$com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcSource.offset.version$");
            if (!"2".equals(offsetVersion)) {
               if ("1".equals(offsetVersion) || Strings.isNullOrEmpty(offsetVersion)) {
                  this.getOffsets().putAll(lastOffsets);
                  this.upgradeFromV1();
               }
            } else {
               Map<String, String> newCommitOffsets = new HashMap();
               this.getTableOrderProvider().initializeFromV2Offsets(lastOffsets, newCommitOffsets);
               Iterator var4 = lastOffsets.keySet().iterator();

               while(var4.hasNext()) {
                  String offsetKey = (String)var4.next();
                  if (!"$com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcSource.offset.version$".equals(offsetKey)) {
                     ((PushSource.Context)this.getContext()).commitOffset(offsetKey, null);
                  }
               }

               this.getOffsets().putAll(newCommitOffsets);
               newCommitOffsets.forEach((key, value) -> {
                  ((PushSource.Context)this.getContext()).commitOffset(key, value);
               });
            }
         }

         ((PushSource.Context)this.getContext()).commitOffset("$com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcSource.offset.version$", "2");
      }

   }

   private void upgradeFromV1() throws StageException {
      Set<String> offsetKeysToRemove = this.getTableOrderProvider().initializeFromV1Offsets(this.getOffsets());
      if (offsetKeysToRemove != null && offsetKeysToRemove.size() > 0) {
         LOG.info("Removing now outdated offset keys: {}", offsetKeysToRemove);
         offsetKeysToRemove.forEach((tableName) -> {
            ((PushSource.Context)this.getContext()).commitOffset(tableName, null);
         });
      }

   }
}
