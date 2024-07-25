package com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver;

import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.JdbcRunnableBuilder;
import com.streamsets.pipeline.lib.jdbc.multithread.SQLServerCTRunnableBuilder;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.cache.SQLServerCTContextLoader;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.AbstractTableJdbcSource;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcConfigBean;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLServerCTSource extends AbstractTableJdbcSource {
   private static final Logger LOG = LoggerFactory.getLogger(SQLServerCTSource.class);
   public static final String OFFSET_VERSION = "$com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver.SQLServerCTSource.offset.version$";
   public static final String OFFSET_VERSION_1 = "1";
   private final CTTableJdbcConfigBean ctTableJdbcConfigBean;
   private PrimaryKeyWarehouse primaryKeyWarehouse;

   public SQLServerCTSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, CTTableJdbcConfigBean ctTableJdbcConfigBean, TableJdbcConfigBean tableJdbcConfigBean) {
      this(hikariConfigBean, commonSourceConfigBean, ctTableJdbcConfigBean, tableJdbcConfigBean, UtilsProvider.getTableContextUtil());
   }

   public SQLServerCTSource(HikariPoolConfigBean hikariConfigBean, CommonSourceConfigBean commonSourceConfigBean, CTTableJdbcConfigBean ctTableJdbcConfigBean, TableJdbcConfigBean tableJdbcConfigBean, TableContextUtil tableContextUtil) {
      super(hikariConfigBean, commonSourceConfigBean, tableJdbcConfigBean, tableContextUtil);
      this.ctTableJdbcConfigBean = ctTableJdbcConfigBean;
   }

   protected void validateTableJdbcConfigBean(PushSource.Context context, DatabaseVendor vendor, List issues) {
   }

   protected void handleLastOffset(Map lastOffsets) throws StageException {
      if (lastOffsets != null) {
         OffsetQueryUtil.validateV1Offset(this.getAllTableContexts(), this.getOffsets());
         this.getOffsets().putAll(lastOffsets);
         this.getOffsets().forEach((tableName, tableOffset) -> {
            ((PushSource.Context)this.getContext()).commitOffset(tableName, tableOffset);
         });
      }
   }

   protected Map listTablesForConfig(PushSource.Context context, List issues, ConnectionManager connectionManager) throws SQLException, StageException {
      Map allTableContexts = new HashMap();
      Connection connection = connectionManager.getConnection();
      this.primaryKeyWarehouse = new PrimaryKeyWarehouse(connection);
      Iterator var6 = this.ctTableJdbcConfigBean.tableConfigs.iterator();

      while(var6.hasNext()) {
         CTTableConfigBean tableConfigBean = (CTTableConfigBean)var6.next();
         allTableContexts.putAll(this.tableContextUtil.listCTTablesForConfig(connection, tableConfigBean, this.primaryKeyWarehouse));
      }

      return allTableContexts;
   }

   protected CacheLoader getTableReadContextCache(ConnectionManager connectionManager, Map offsets) {
      return new SQLServerCTContextLoader(connectionManager, offsets, this.ctTableJdbcConfigBean.fetchSize, this.ctTableJdbcConfigBean.includeJoin, this.getContext());
   }

   public void updateMaxOffsetsForTable(TableContext tableContext) {
      try {
         String schema = "[" + tableContext.getSchema() + "]";
         String tableName = "[" + tableContext.getTableName() + "]";
         tableContext.updateOffsetColumnToMaxValues(JdbcUtil.getMaximumOffsetValues(tableContext.getVendor(), this.connectionManager.getConnection(), schema, tableName, tableContext.getQuoteChar(), tableContext.getOffsetColumns()));
      } catch (SQLException var4) {
         if (!var4.getMessage().contains(String.format("Invalid column name '%s'", "SYS_CHANGE_VERSION"))) {
            LOG.error("SQLException attempting to update max offsets for TableContext {}: {}", new Object[]{tableContext, var4.getMessage(), var4});
         }
      }

   }

   protected JdbcRunnableBuilder createJdbcRunnableBuilder() {
      return new SQLServerCTRunnableBuilder();
   }
}
