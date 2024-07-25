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
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

public class SQLServerCTContextLoader extends CacheLoader<TableRuntimeContext, TableReadContext> {
   private final ConnectionManager connectionManager;
   private final Map offsets;
   private final int fetchSize;
   private final boolean includeJoin;
   private final Stage.Context context;

   public SQLServerCTContextLoader(ConnectionManager connectionManager, Map offsets, int fetchSize, boolean includeJoin, Stage.Context context) {
      this.connectionManager = connectionManager;
      this.offsets = offsets;
      this.fetchSize = fetchSize;
      this.includeJoin = includeJoin;
      this.context = context;
   }

   public static String getMSSQLQualifiedTableName(String schema, String tableName) {
      tableName = "[" + tableName + "]";
      return StringUtils.isEmpty(schema) ? tableName : "[" + schema + "]." + tableName;
   }

   public TableReadContext load(TableRuntimeContext tableRuntimeContext) throws Exception {
      TableContext tableContext = tableRuntimeContext.getSourceTableContext();
      Map offset = OffsetQueryUtil.getColumnsToOffsetMapFromOffsetFormat((String)this.offsets.get(tableRuntimeContext.getOffsetKey()));
      String query = MSQueryUtil.buildQuery(offset, this.fetchSize, getMSSQLQualifiedTableName(tableContext.getSchema(), tableContext.getTableName()), tableContext.getOffsetColumns(), this.includeJoin, tableContext.getOffset());
      Pair queryAndParamValToSet = Pair.of(query, new ArrayList());
      Connection connection = this.connectionManager.getConnection();
      TableReadContext tableReadContext = new TableReadContext(DatabaseVendor.SQL_SERVER, connection, (String)queryAndParamValToSet.getLeft(), (List)queryAndParamValToSet.getRight(), this.fetchSize, 0, this.context);
      return tableReadContext;
   }
}
