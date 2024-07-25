package com.streamsets.pipeline.lib.jdbc;

import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Charsets;
import com.google.common.hash.Funnel;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import java.lang.invoke.SerializedLambda;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import javax.sql.DataSource;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcMultiRowRecordWriter extends JdbcBaseRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcMultiRowRecordWriter.class);
   private static final HashFunction columnHashFunction = Hashing.goodFastHash(64);
   private static final Funnel<Map<String, String>> stringMapFunnel = (map, into) -> {
      Iterator var2 = map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         into.putString((CharSequence)entry.getKey(), Charsets.UTF_8).putString((CharSequence)entry.getValue(), Charsets.UTF_8);
      }

   };
   public static final int UNLIMITED_PARAMETERS = -1;
   protected final boolean caseSensitive;
   private int maxPrepStmtParameters;
   private final Timer queryTimer;
   private final Timer commitTimer;
   private final boolean includeReturningOnInsert;

   public JdbcMultiRowRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, boolean rollbackOnError, List customMappings, int maxPrepStmtParameters, int defaultOpCode, UnsupportedOperationAction unsupportedAction, List generatedColumnMappings, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, Stage.Context context, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      super(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, defaultOpCode, unsupportedAction, recordReader, generatedColumnMappings, caseSensitive, customDataSqlStateCodes, errorCodeRetriever);
      this.maxPrepStmtParameters = maxPrepStmtParameters == -1 ? Integer.MAX_VALUE : maxPrepStmtParameters;
      this.caseSensitive = caseSensitive;
      this.queryTimer = context.createTimer("Query Timer");
      this.commitTimer = context.createTimer("Commit Timer");
      this.includeReturningOnInsert = this.isMariaDB;
   }

   public List<OnRecordErrorException> writePerRecord(Iterator recordIterator) throws StageException {
      throw new UnsupportedOperationException("Multiple Row Record Writer operation is not supported to SQL Server");
   }

   public List<OnRecordErrorException> writeBatch(Iterator recordIterator) throws StageException {
      List errorRecords = new LinkedList();
      Connection connection = null;

      try {
         connection = this.getDataSource().getConnection();
         if (this.getColumnsToParameters().isEmpty()) {
            throw new StageException(JdbcErrors.JDBC_22, new Object[0]);
         }

         int maxRowsPerBatch = this.maxPrepStmtParameters / this.getColumnsToParameters().size();
         int prevOpCode = -1;
         HashCode prevColumnHash = null;
         LinkedList queue = new LinkedList();

         while(recordIterator.hasNext()) {
            Record record = (Record)recordIterator.next();
            int opCode = this.getOperationCode(record, errorRecords);
            Map filteredColumnsToField = this.recordReader.getFilteredColumnsToFields(record, opCode, this.getColumnsToFields(), this.getPrimaryKeyColumns());
            SortedMap<String, String> columnsToParameters = (SortedMap)this.recordReader.getColumnsToParameters(record, opCode, this.getColumnsToParameters(), filteredColumnsToField, true);
            HashCode columnHash = columnHashFunction.newHasher().putObject(columnsToParameters, stringMapFunnel).hash();
            boolean opCodeValid = opCode > 0;
            boolean opCodeUnchanged = opCode == prevOpCode;
            boolean supportedOpCode = opCode == 2 || opCode == 1 && columnHash.equals(prevColumnHash);
            boolean canEnqueue = opCodeValid && opCodeUnchanged && supportedOpCode;
            if (canEnqueue) {
               queue.add(Pair.of(record, columnsToParameters));
            }

            if (opCodeValid && !canEnqueue) {
               this.processQueue(queue, errorRecords, connection, maxRowsPerBatch, prevOpCode);
               if (!queue.isEmpty()) {
                  throw new IllegalStateException(Utils.format("Queue processed, but was not empty upon completion ({} remaining items).", new Object[]{queue.size()}));
               }

               queue.add(Pair.of(record, columnsToParameters));
               prevOpCode = opCode;
               prevColumnHash = columnHash;
            }
         }

         this.processQueue(queue, errorRecords, connection, maxRowsPerBatch, prevOpCode);
         Timer.Context t = this.commitTimer.time();

         try {
            connection.commit();
         } catch (Throwable var28) {
            if (t != null) {
               try {
                  t.close();
               } catch (Throwable var27) {
                  var28.addSuppressed(var27);
               }
            }

            throw var28;
         }

         if (t != null) {
            t.close();
         }
      } catch (SQLException var29) {
         this.handleSqlException(var29);
      } finally {
         if (connection != null) {
            try {
               connection.close();
            } catch (SQLException var26) {
               this.handleSqlException(var26);
            }
         }

      }

      return errorRecords;
   }

   private void processQueue(LinkedList queue, List errorRecords, Connection connection, int maxRowsPerBatch, int opCode) throws StageException {
      if (!queue.isEmpty()) {
         int initialQueueSize = queue.size();
         int rowCount = 0;
         SortedMap columnsToParameters = new TreeMap((Map)((Pair)queue.getFirst()).getValue());
         if (columnsToParameters.isEmpty()) {
            while(!queue.isEmpty()) {
               Record record = (Record)((Pair)queue.removeFirst()).getKey();
               errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_90, new Object[]{this.getTableName()}));
            }

         } else if (opCode != 1 && this.getPrimaryKeyColumns().isEmpty()) {
            List primaryKeyColumns = this.getPrimaryKeyColumns();
            LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_60, new Object[]{primaryKeyColumns}));

            while(!queue.isEmpty()) {
               Record record = (Record)((Pair)queue.removeFirst()).getKey();
               errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_60, new Object[]{primaryKeyColumns}));
            }

         } else {
            String query = this.generateQueryForMultiRow(opCode, columnsToParameters, this.getPrimaryKeyColumns(), Math.min(maxRowsPerBatch, queue.size()));
            LinkedList removed = new LinkedList();

            PreparedStatement statement;
            int paramIdx;
            try {
               statement = this.jdbcUtil.getPreparedStatement(this.getGeneratedColumnMappings(), query, connection);

               try {
                  paramIdx = 1;

                  while(!queue.isEmpty()) {
                     Record r = (Record)((Pair)queue.removeFirst()).getKey();
                     if (opCode != 2) {
                        paramIdx = this.setParamsToStatement(paramIdx, statement, columnsToParameters, r, connection, opCode);
                     }

                     if (opCode != 1 && opCode != 8) {
                        paramIdx = this.setPrimaryKeys(paramIdx, r, statement, opCode);
                     }

                     removed.add(r);
                     ++rowCount;
                     if (rowCount == maxRowsPerBatch) {
                        this.processBatch(removed, errorRecords, statement, connection);
                        rowCount = 0;
                        paramIdx = 1;
                        removed.clear();
                     }
                  }
               } catch (Throwable var19) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var16) {
                        var19.addSuppressed(var16);
                     }
                  }

                  throw var19;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (SQLException var20) {
               this.handleSqlException(var20, removed, errorRecords);
               if (queue.size() != initialQueueSize) {
                  this.processQueue(queue, errorRecords, connection, maxRowsPerBatch, opCode);
               }
            }

            if (!removed.isEmpty() && rowCount < maxRowsPerBatch) {
               query = this.generateQueryForMultiRow(opCode, columnsToParameters, this.getPrimaryKeyColumns(), removed.size());

               try {
                  statement = this.jdbcUtil.getPreparedStatement(this.getGeneratedColumnMappings(), query, connection);

                  try {
                     paramIdx = 1;
                     Iterator var24 = removed.iterator();

                     while(true) {
                        if (!var24.hasNext()) {
                           this.processBatch(removed, errorRecords, statement, connection);
                           break;
                        }

                        Record r = (Record)var24.next();
                        if (opCode != 2) {
                           paramIdx = this.setParamsToStatement(paramIdx, statement, columnsToParameters, r, connection, opCode);
                        }

                        if (opCode != 1 && opCode != 8) {
                           paramIdx = this.setPrimaryKeys(paramIdx, r, statement, opCode);
                        }
                     }
                  } catch (Throwable var17) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var15) {
                           var17.addSuppressed(var15);
                        }
                     }

                     throw var17;
                  }

                  if (statement != null) {
                     statement.close();
                  }
               } catch (SQLException var18) {
                  this.handleSqlException(var18, removed, errorRecords);
               }
            }

         }
      }
   }

   private void processBatch(LinkedList queue, List errorRecords, PreparedStatement statement, Connection connection) throws SQLException {
      try {
         LOG.debug("Executing query: {}", statement);
         this.executeAndAddGeneratedKeysIfNeeded(queue, errorRecords, statement, this.queryTimer);
      } catch (SQLException var6) {
         if (this.getRollbackOnError()) {
            LOG.debug("Error due to {}. Rollback the batch.", var6.getMessage());
            connection.rollback();
         }

         throw var6;
      }
   }

   private void handleSqlException(SQLException exception, List inputRecords, List errors) throws StageException {
      if (!this.jdbcUtil.isDataError(this.getCustomDataSqlStateCodes(), this.getConnectionString(), exception)) {
         super.handleSqlException(exception);
      } else {
         String formattedError = ErrorInformationRetriever.retrieveErrorCause(exception);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_89, exception, new Object[]{formattedError}));
         Iterator var5 = inputRecords.iterator();

         while(var5.hasNext()) {
            Record inputRecord = (Record)var5.next();
            errors.add(new OnRecordErrorException(inputRecord, JdbcErrors.JDBC_89, new Object[]{formattedError}));
         }

      }
   }

   @VisibleForTesting
   String generateQueryForMultiRow(int opCode, SortedMap columns, List primaryKeys, int numRecords) throws OnRecordErrorException {
      String query = this.jdbcUtil.generateQuery(opCode, this.getTableName(), primaryKeys, this.getPrimaryKeyParams(), columns, numRecords, this.caseSensitive, true, null, this.includeReturningOnInsert);
      LOG.debug("Generated multi-row operation query: {}", query);
      return query;
   }

   // $FF: synthetic method
   private static Funnel<Map<String, String>> $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "lambda$static$dc642486$1":
            if (lambda.getImplMethodKind() == 6 && lambda.getFunctionalInterfaceClass().equals("com/google/common/hash/Funnel") && lambda.getFunctionalInterfaceMethodName().equals("funnel") && lambda.getFunctionalInterfaceMethodSignature().equals("(Ljava/lang/Object;Lcom/google/common/hash/PrimitiveSink;)V") && lambda.getImplClass().equals("com/streamsets/pipeline/lib/jdbc/JdbcMultiRowRecordWriter") && lambda.getImplMethodSignature().equals("(Ljava/util/Map;Lcom/google/common/hash/PrimitiveSink;)V")) {
               return (map, into) -> {
                  Iterator var2 = map.entrySet().iterator();

                  while(var2.hasNext()) {
                     Map.Entry entry = (Map.Entry)var2.next();
                     into.putString((CharSequence)entry.getKey(), Charsets.UTF_8).putString((CharSequence)entry.getValue(), Charsets.UTF_8);
                  }

               };
            }
         default:
            throw new IllegalArgumentException("Invalid lambda deserialization");
      }
   }
}
