package com.streamsets.pipeline.lib.jdbc.multithread.cache;

import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.TableReadContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcELEvalContext;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableReadContextLoader extends CacheLoader<TableRuntimeContext, TableReadContext> {
   private static final Logger LOGGER = LoggerFactory.getLogger(JdbcTableReadContextLoader.class);
   private final ConnectionManager connectionManager;
   private final TableJdbcELEvalContext tableJdbcELEvalContext;
   private final Map offsets;
   private final int fetchSize;
   private final int queryTimeout;
   private final String quoteChar;
   private final boolean isReconnect;
   private final Stage.Context context;

   public JdbcTableReadContextLoader(ConnectionManager connectionManager, Map offsets, int fetchSize, int queryTimeout, String quoteChar, TableJdbcELEvalContext tableJdbcELEvalContext, boolean isReconnect, Stage.Context context) {
      this.connectionManager = connectionManager;
      this.offsets = offsets;
      this.fetchSize = fetchSize;
      this.queryTimeout = queryTimeout;
      this.quoteChar = quoteChar;
      this.tableJdbcELEvalContext = tableJdbcELEvalContext;
      this.isReconnect = isReconnect;
      this.context = context;
   }

   public TableReadContext load(TableRuntimeContext tableRuntimeContext) throws StageException, SQLException {
      boolean nonIncremental = tableRuntimeContext.isUsingNonIncrementalLoad();
      Pair queryAndParamValToSet;
      if (nonIncremental) {
         String baseTableQuery = OffsetQueryUtil.buildBaseTableQuery(tableRuntimeContext, this.quoteChar);
         queryAndParamValToSet = Pair.of(baseTableQuery, Collections.emptyList());
      } else {
         queryAndParamValToSet = OffsetQueryUtil.buildAndReturnQueryAndParamValToSet(tableRuntimeContext, (String)this.offsets.get(tableRuntimeContext.getOffsetKey()), this.quoteChar, this.tableJdbcELEvalContext);
      }

      if (this.isReconnect) {
         LOGGER.debug("close the connection");
         this.connectionManager.closeConnection();
      }

      return new TableReadContext(this.connectionManager.getVendor(), this.connectionManager.getConnection(), (String)queryAndParamValToSet.getLeft(), (List)queryAndParamValToSet.getRight(), this.fetchSize, this.queryTimeout, nonIncremental, this.context);
   }
}
