package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.OracleErrorCodeRetriever;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import java.util.List;
import java.util.SortedMap;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleMultiRowRecordWriter extends JdbcMultiRowRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(OracleMultiRowRecordWriter.class);

   public OracleMultiRowRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, boolean rollbackOnError, List customMappings, int maxPrepStmtParameters, int defaultOpCode, UnsupportedOperationAction unsupportedAction, List generatedColumnMappings, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, Stage.Context context) throws StageException {
      super(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, maxPrepStmtParameters, defaultOpCode, unsupportedAction, generatedColumnMappings, recordReader, caseSensitive, customDataSqlStateCodes, context, OracleErrorCodeRetriever.getInstance());
   }

   String generateQueryForMultiRow(int opCode, SortedMap columns, List primaryKeys, int numRecords) throws OnRecordErrorException {
      String query = this.jdbcUtil.generateOracleQuery(opCode, this.getTableName(), primaryKeys, this.getPrimaryKeyParams(), columns, numRecords, this.caseSensitive, null);
      LOG.debug("Generated Oracle multi-row operation query: {}", query);
      return query;
   }
}
