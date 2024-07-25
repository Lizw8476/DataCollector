package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.JdbcBaseRunnable;
import com.streamsets.pipeline.lib.jdbc.multithread.JdbcRunnableBuilder;
import com.streamsets.pipeline.lib.jdbc.multithread.SQLServerCDCRunnableBuilder;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.cache.SQLServerCDCContextLoader;
import com.streamsets.pipeline.lib.jdbc.multithread.util.MSQueryUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.AbstractTableJdbcSource;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.DatabaseTable;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyMetaData;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver.SQLServerCTSource;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLServerCDCSource extends AbstractTableJdbcSource {
   private static final Logger LOG = LoggerFactory.getLogger(SQLServerCTSource.class);
   public static final String OFFSET_VERSION = "$com.streamsets.pipeline.stage.origin.jdbc.CDC.sqlserver.SQLServerCDCSource.offset.version$";
   public static final String OFFSET_VERSION_1 = "1";
   private final CDCTableJdbcConfigBean cdcTableJdbcConfigBean;
   private PrimaryKeyWarehouse primaryKeyWarehouse;

   public SQLServerCDCSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, CDCTableJdbcConfigBean cdcTableJdbcConfigBean, TableJdbcConfigBean tableJdbcConfigBean) {
      this(hikariConfigBean, commonSourceConfigBean, cdcTableJdbcConfigBean, tableJdbcConfigBean, UtilsProvider.getTableContextUtil());
   }

   public SQLServerCDCSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, CDCTableJdbcConfigBean cdcTableJdbcConfigBean, TableJdbcConfigBean tableJdbcConfigBean, TableContextUtil tableContextUtil) {
      super(hikariConfigBean, commonSourceConfigBean, tableJdbcConfigBean, tableContextUtil);
      this.cdcTableJdbcConfigBean = cdcTableJdbcConfigBean;
      this.isReconnect = cdcTableJdbcConfigBean == null ? false : cdcTableJdbcConfigBean.isReconnect;
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.sourceTableInfoMap = this.listSourceTables();
         this.setPrimaryKeysInformation();
      }

      return issues;
   }

   protected void handleLastOffset(Map lastOffsets) throws StageException {
      if (lastOffsets != null) {
         Iterator var2 = lastOffsets.keySet().iterator();

         while(var2.hasNext()) {
            String key = (String)var2.next();
            if (!key.equals("$com.streamsets.datacollector.pollsource.offset$")) {
               if (lastOffsets.get(key) != null) {
                  this.getOffsets().put(key, (String)lastOffsets.get(key));
               } else {
                  LOG.warn("last offset value is null: '{}'", key);
               }
            }
         }

         if (!lastOffsets.containsKey("$com.streamsets.pipeline.stage.origin.jdbc.CDC.sqlserver.SQLServerCDCSource.offset.version$")) {
            ((PushSource.Context)this.getContext()).commitOffset("$com.streamsets.pipeline.stage.origin.jdbc.CDC.sqlserver.SQLServerCDCSource.offset.version$", "1");
         }
      }

      OffsetQueryUtil.validateV1Offset(this.getAllTableContexts(), this.getOffsets());
      this.manageOffsets();
   }

   private void manageOffsets() {
      if (this.cdcTableJdbcConfigBean.automaticallyResetOffsetAfterCleanup) {
         (new SQLServerCDCOffsetManager(this.connectionManager, (PushSource.Context)this.getContext(), this.jdbcUtil)).manageOffsets(this.getOffsets());
      }

   }

   protected void checkRunnablesSQLErrors() {
      Iterator var1 = this.getRunnables().iterator();

      while(var1.hasNext()) {
         JdbcBaseRunnable runnable = (JdbcBaseRunnable)var1.next();
         int numSQLErrors = runnable.getNumSQLErrors();
         if (numSQLErrors > 0) {
            this.manageOffsets();
            break;
         }
      }

   }

   protected void validateTableJdbcConfigBean(PushSource.Context context, DatabaseVendor vendor, List issues) {
   }

   protected Map listTablesForConfig(PushSource.Context context, List issues, ConnectionManager connectionManager) throws SQLException, StageException {
      Map allTableContexts = new HashMap();
      Iterator var5 = this.cdcTableJdbcConfigBean.tableConfigs.iterator();

      while(var5.hasNext()) {
         CDCTableConfigBean tableConfigBean = (CDCTableConfigBean)var5.next();
         allTableContexts.putAll(this.tableContextUtil.listCDCTablesForConfig(connectionManager.getConnection(), tableConfigBean, this.commonSourceConfigBean.enableSchemaChanges, this.cdcTableJdbcConfigBean.recordFormat));
      }

      return allTableContexts;
   }

   private Map listSourceTables() {
      Map sourceTables = new HashMap();
      String query = MSQueryUtil.buildCDCSourceTableQuery(this.cdcTableJdbcConfigBean.tableConfigs);

      try {
         PreparedStatement ps = this.connectionManager.getConnection().prepareStatement(query);

         try {
            ResultSet rs = ps.executeQuery();

            try {
               LOG.debug("Executing Query: {}", query);

               while(!rs.isClosed() && rs.next()) {
                  if (rs.isClosed()) {
                     LOG.trace("ResultSet is closed");
                  }

                  String captureInstanceName = rs.getString("capture_instance");
                  String schema = rs.getString("source_schema_name");
                  String table = rs.getString("source_name");
                  SourceTableInfo sourceTableInfo = new SourceTableInfo();
                  sourceTableInfo.schemaName = schema;
                  sourceTableInfo.tableName = table;
                  sourceTables.put(captureInstanceName, sourceTableInfo);
               }

               this.jdbcUtil.closeQuietly(rs);
               this.jdbcUtil.closeQuietly(ps);
            } catch (Throwable var18) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var17) {
                     var18.addSuppressed(var17);
                  }
               }

               throw var18;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var19) {
            if (ps != null) {
               try {
                  ps.close();
               } catch (Throwable var16) {
                  var19.addSuppressed(var16);
               }
            }

            throw var19;
         }

         if (ps != null) {
            ps.close();
         }
      } catch (SQLException var20) {
         LOG.error("Failed to get source table infos: ", var20);
      } finally {
         this.connectionManager.closeConnection();
      }

      return sourceTables;
   }

   private void setPrimaryKeysInformation() {
      try {
         Connection connection = this.connectionManager.getConnection();

         try {
            this.primaryKeyWarehouse = new PrimaryKeyWarehouse(connection);
            Iterator var18 = this.sourceTableInfoMap.entrySet().iterator();

            while(var18.hasNext()) {
               Map.Entry tableInformation = (Map.Entry)var18.next();
               String fullTableName = "cdc." + (String)tableInformation.getKey() + "_CT";
               if (this.allTableContexts.containsKey(fullTableName)) {
                  SourceTableInfo sourceTableInfo = (SourceTableInfo)tableInformation.getValue();
                  DatabaseTable databaseTable = new DatabaseTable(sourceTableInfo.schemaName, sourceTableInfo.tableName, "[");
                  PrimaryKeyMetaData primaryKeysMetaData = this.primaryKeyWarehouse.getPrimaryKeyMetaData(databaseTable);
                  List primaryKeys = this.jdbcUtil.getPrimaryKeys(connection, sourceTableInfo.schemaName, sourceTableInfo.tableName);
                  ((TableContext)this.allTableContexts.get(fullTableName)).setPrimaryKeysInformation(primaryKeys, primaryKeysMetaData);
               }
            }
         } catch (Throwable var15) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException var16) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var16);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var16, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var16});
      } finally {
         this.connectionManager.closeConnection();
      }

   }

   protected CacheLoader getTableReadContextCache(ConnectionManager connectionManager, Map offsets) {
      return new SQLServerCDCContextLoader(connectionManager, this.getOffsets(), this.cdcTableJdbcConfigBean.fetchSize, this.commonSourceConfigBean.allowLateTable, this.commonSourceConfigBean.enableSchemaChanges, this.cdcTableJdbcConfigBean.useTable, this.commonSourceConfigBean.txnWindow, this.cdcTableJdbcConfigBean.isReconnect, this.getContext());
   }

   public void updateMaxOffsetsForTable(TableContext tableContext) {
      if (!tableContext.isPartitionable()) {
         tableContext.updateOffsetColumnToMaxValues(new HashMap());
      } else {
         Set offsetColumns = new HashSet(tableContext.getOffsetColumns());
         offsetColumns.remove("__$sdc.txn_window");

         try {
            tableContext.updateOffsetColumnToMaxValues(JdbcUtil.getMaximumOffsetValues(tableContext.getVendor(), this.connectionManager.getConnection(), tableContext.getSchema(), tableContext.getTableName(), tableContext.getQuoteChar(), offsetColumns));
         } catch (SQLException var4) {
            throw new StageException(SQLServerErrors.SQL_SERVER_02, new Object[]{tableContext.getSchema(), tableContext.getTableName(), String.join(";", offsetColumns), var4.getErrorCode(), var4.getSQLState(), var4.getMessage(), var4});
         }
      }
   }

   protected JdbcRunnableBuilder createJdbcRunnableBuilder() {
      return new SQLServerCDCRunnableBuilder();
   }

   public class SourceTableInfo {
      public String schemaName;
      public String tableName;
   }
}
