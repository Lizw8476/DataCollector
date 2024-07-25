package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.zaxxer.hikari.HikariDataSource;
import java.util.List;

public final class JdbcRecordReaderWriterFactory {
   private JdbcRecordReaderWriterFactory() {
   }

   public static JdbcRecordWriter createJdbcRecordWriter(String connectionString, HikariDataSource dataSource, String schema, String tableName, List customMappings, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, int defaultOpCode, UnsupportedOperationAction unsupportedAction, DuplicateKeyAction duplicateKeyAction, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, RecordReaderWriterType recordReaderWriterType, Stage.Context context, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      return (JdbcRecordWriter)(defaultOpCode == 9 ? new JdbcLoadRecordWriter(connectionString, dataSource, schema, tableName, customMappings, duplicateKeyAction, recordReader, caseSensitive, customDataSqlStateCodes, errorCodeRetriever) : createJdbcRecordWriter(connectionString, dataSource, schema, tableName, customMappings, null, rollbackOnError, useMultiRowOp, maxPrepStmtParameters, defaultOpCode, unsupportedAction, recordReader, caseSensitive, customDataSqlStateCodes, recordReaderWriterType, context, errorCodeRetriever));
   }

   public static JdbcRecordWriter createJdbcRecordWriter(String connectionString, HikariDataSource dataSource, String schema, String tableName, List customMappings, List generatedColumnMappings, boolean rollbackOnError, boolean useMultiRowOp, int maxPrepStmtParameters, int defaultOpCode, UnsupportedOperationAction unsupportedAction, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, RecordReaderWriterType recordReaderWriterType, Stage.Context context, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      Object recordWriter;
      if (recordReaderWriterType == RecordReaderWriterType.ORACLE) {
         recordWriter = new OracleMultiRowRecordWriter(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, maxPrepStmtParameters, defaultOpCode, unsupportedAction, generatedColumnMappings, recordReader, caseSensitive, customDataSqlStateCodes, context);
      } else if (useMultiRowOp) {
         recordWriter = new JdbcMultiRowRecordWriter(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, maxPrepStmtParameters, defaultOpCode, unsupportedAction, generatedColumnMappings, recordReader, caseSensitive, customDataSqlStateCodes, context, errorCodeRetriever);
      } else {
         recordWriter = new JdbcGenericRecordWriter(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, defaultOpCode, unsupportedAction, generatedColumnMappings, recordReader, caseSensitive, customDataSqlStateCodes, true, context, errorCodeRetriever);
      }

      return (JdbcRecordWriter)recordWriter;
   }

   public static JdbcRecordReader createRecordReader(ChangeLogFormat changeLogFormat) {
      Object recordReader;
      switch (changeLogFormat) {
         case MSSQL:
            recordReader = new JdbcMicrosoftRecordReader();
            break;
         case OracleCDC:
            recordReader = new JdbcOracleCDCRecordReader();
            break;
         case NONE:
            recordReader = new JdbcRecordReader();
            break;
         case MySQLBinLog:
            recordReader = new JdbcMySqlBinLogRecordReader();
            break;
         case MongoDBOpLog:
            recordReader = new JdbcMongoDBOplogRecordReader();
            break;
         default:
            throw new IllegalStateException("Unrecognized format specified: " + changeLogFormat);
      }

      return (JdbcRecordReader)recordReader;
   }
}
