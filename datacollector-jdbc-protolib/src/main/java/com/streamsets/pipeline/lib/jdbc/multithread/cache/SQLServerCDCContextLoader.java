package com.streamsets.pipeline.lib.jdbc.multithread.cache;

import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableReadContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import com.streamsets.pipeline.lib.jdbc.multithread.util.MSQueryUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import java.util.ArrayList;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLServerCDCContextLoader extends CacheLoader<TableRuntimeContext, TableReadContext> {
   private static final Logger LOGGER = LoggerFactory.getLogger(SQLServerCDCContextLoader.class);
   private final ConnectionManager connectionManager;
   private final Map offsets;
   private final int fetchSize;
   private final boolean allowLateTable;
   private final boolean enableSchemaChanges;
   private final boolean useTable;
   private final boolean isReconnect;
   private int txnWindow;
   private final Stage.Context context;

   public SQLServerCDCContextLoader(ConnectionManager connectionManager, Map offsets, int fetchSize, boolean allowLateTable, boolean enableSchemaChanges, boolean useTable, int txnWindow, boolean isReconnect, Stage.Context context) {
      this.connectionManager = connectionManager;
      this.offsets = offsets;
      this.fetchSize = fetchSize;
      this.allowLateTable = allowLateTable;
      this.enableSchemaChanges = enableSchemaChanges;
      this.useTable = useTable;
      this.txnWindow = txnWindow;
      this.isReconnect = isReconnect;
      this.context = context;
   }

   public TableReadContext load(TableRuntimeContext tableRuntimeContext) throws Exception {
      TableContext tableContext = tableRuntimeContext.getSourceTableContext();
      Map offset = OffsetQueryUtil.getColumnsToOffsetMapFromOffsetFormat((String)this.offsets.get(tableRuntimeContext.getOffsetKey()));
      if (this.txnWindow > 0 && offset.get("__$sdc.txn_window") != null) {
         this.txnWindow = Integer.parseInt((String)offset.get("__$sdc.txn_window"));
      }

      String query = MSQueryUtil.buildCDCQuery(offset, tableContext.getQualifiedName(), tableContext.getOffsetColumnToStartOffset(), this.allowLateTable, this.enableSchemaChanges, this.fetchSize, this.useTable, this.txnWindow);
      if (this.isReconnect) {
         LOGGER.debug("close the connection");
         this.connectionManager.closeConnection();
      }

      TableReadContext tableReadContext = new TableReadContext(DatabaseVendor.SQL_SERVER, this.connectionManager.getConnection(), query, new ArrayList(), this.fetchSize, 0, this.context);
      return tableReadContext;
   }
}
