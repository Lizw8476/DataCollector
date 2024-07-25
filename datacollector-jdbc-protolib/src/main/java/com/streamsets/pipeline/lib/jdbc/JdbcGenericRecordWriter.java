package com.streamsets.pipeline.lib.jdbc;

import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Charsets;
import com.google.common.collect.ImmutableList;
import com.google.common.hash.Funnel;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.streamsets.pipeline.api.ErrorCode;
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
import java.sql.BatchUpdateException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.sql.DataSource;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcGenericRecordWriter extends JdbcBaseRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcGenericRecordWriter.class);
   private static final List EMPTY_STRING_LIST = ImmutableList.of("");
   private final boolean caseSensitive;
   private final boolean sortedColumns;
   private final Timer queryTimer;
   private final Timer commitTimer;
   private static final HashFunction columnHashFunction = Hashing.goodFastHash(64);
   private static final Funnel<Map<String, String>> stringMapFunnel = (map, into) -> {
      Iterator var2 = map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         into.putString((CharSequence)entry.getKey(), Charsets.UTF_8).putString((CharSequence)entry.getValue(), Charsets.UTF_8);
      }

   };

   public JdbcGenericRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, boolean rollbackOnError, List customMappings, int defaultOpCode, UnsupportedOperationAction unsupportedAction, List generatedColumnMappings, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, boolean sortedColumns, Stage.Context context, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      super(connectionString, dataSource, schema, tableName, rollbackOnError, customMappings, defaultOpCode, unsupportedAction, recordReader, generatedColumnMappings, caseSensitive, customDataSqlStateCodes, errorCodeRetriever);
      this.caseSensitive = caseSensitive;
      this.sortedColumns = sortedColumns;
      this.queryTimer = context.createTimer("Query Timer");
      this.commitTimer = context.createTimer("Commit Timer");
   }

   public List writePerRecord(Iterator recordIterator) throws StageException {
      return this.write(recordIterator, true);
   }

   public List writeBatch(Iterator recordIterator) throws StageException {
      return this.write(recordIterator, false);
   }

   public List write(Iterator recordIterator, boolean perRecord) throws StageException {
      List errorRecords = new LinkedList();

      try {
         Connection connection = this.getDataSource().getConnection();

         try {
            int prevOpCode = -1;
            HashCode prevColumnHash = null;
            LinkedList queue = new LinkedList();
            boolean firstRecord = true;

            while(true) {
               if (!recordIterator.hasNext()) {
                  this.processQueue(queue, errorRecords, connection, prevOpCode, perRecord);
                  Timer.Context t = this.commitTimer.time();

                  try {
                     connection.commit();
                  } catch (Throwable var20) {
                     if (t != null) {
                        try {
                           t.close();
                        } catch (Throwable var19) {
                           var20.addSuppressed(var19);
                        }
                     }

                     throw var20;
                  }

                  if (t != null) {
                     t.close();
                  }
                  break;
               }

               Record record = (Record)recordIterator.next();
               int opCode = this.getOperationCode(record, errorRecords);
               if (firstRecord) {
                  firstRecord = false;
                  if (!CollectionUtils.disjunction(record.getEscapedFieldPaths(), this.getColumnsToFields().values()).equals(EMPTY_STRING_LIST)) {
                     this.createDefaultFieldMappings(connection);
                     this.createCustomFieldMappings();
                  }
               }

               Map filteredColumnsToField = this.recordReader.getFilteredColumnsToFields(record, opCode, this.getColumnsToFields(), this.getPrimaryKeyColumns());
               Map<String, String> columnsToParameters = this.recordReader.getColumnsToParameters(record, opCode, this.getColumnsToParameters(), filteredColumnsToField, this.sortedColumns);
               HashCode columnHash = columnHashFunction.newHasher().putObject(columnsToParameters, stringMapFunnel).hash();
               boolean opCodeValid = opCode > 0;
               boolean opCodeUnchanged = opCode == prevOpCode;
               boolean supportedOpCode = opCode == 2 || opCode == 1 && columnHash.equals(prevColumnHash);
               boolean canEnqueue = opCodeValid && opCodeUnchanged && supportedOpCode;
               if (canEnqueue) {
                  queue.add(Pair.of(record, columnsToParameters));
               }

               if (opCodeValid && !canEnqueue) {
                  this.processQueue(queue, errorRecords, connection, prevOpCode, perRecord);
                  if (!queue.isEmpty()) {
                     throw new IllegalStateException(Utils.format("Queue processed, but was not empty upon completion ({} remaining items).", new Object[]{queue.size()}));
                  }

                  queue.add(Pair.of(record, columnsToParameters));
                  prevOpCode = opCode;
                  prevColumnHash = columnHash;
               }
            }
         } catch (Throwable var21) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var18) {
                  var21.addSuppressed(var18);
               }
            }

            throw var21;
         }

         if (connection != null) {
            connection.close();
         }

         return errorRecords;
      } catch (SQLException var22) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var22);
         ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var22);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var22, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var22});
      }
   }

   private void processQueue(LinkedList queue, List errorRecords, Connection connection, int opCode, boolean perRecord) throws StageException {
      if (!queue.isEmpty()) {
         PreparedStatement statement = null;
         LinkedList queueRecord = new LinkedList();
         Iterator var8 = queue.iterator();

         while(var8.hasNext()) {
            Pair recordValue = (Pair)var8.next();
            if (opCode > 0) {
               Record record = (Record)recordValue.getKey();
               Map columnsToParameters = (Map)recordValue.getValue();
               queueRecord.add(record);
               if (columnsToParameters.isEmpty()) {
                  errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_90, new Object[]{this.getTableName()}));
               } else {
                  try {
                     if (statement == null) {
                        statement = this.jdbcUtil.getPreparedStatement(this.getGeneratedColumnMappings(), this.generateQuery(opCode, columnsToParameters, record), connection);
                     }

                     this.setParameters(opCode, columnsToParameters, record, connection, statement);
                     if (!perRecord) {
                        statement.addBatch();
                     } else {
                        this.executeAndAddGeneratedKeysIfNeeded(new LinkedList(Arrays.asList(record)), errorRecords, statement, this.queryTimer);
                        statement = null;
                     }
                  } catch (SQLException var15) {
                     errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_14, new Object[]{var15.getSQLState(), var15.getErrorCode(), var15.getMessage(), ErrorInformationRetriever.retrieveErrorCause(var15), var15}));
                  } catch (OnRecordErrorException var16) {
                     errorRecords.add(var16);
                  }
               }
            }
         }

         try {
            Timer.Context t;
            if (!perRecord && statement != null) {
               try {
                  t = this.queryTimer.time();

                  try {
                     statement.executeBatch();
                  } catch (Throwable var18) {
                     if (t != null) {
                        try {
                           t.close();
                        } catch (Throwable var14) {
                           var18.addSuppressed(var14);
                        }
                     }

                     throw var18;
                  }

                  if (t != null) {
                     t.close();
                  }

                  if (this.getGeneratedColumnMappings() != null && !this.getGeneratedColumnMappings().isEmpty()) {
                     ResultSet generatedKeys = statement.getGeneratedKeys();
                     this.writeGeneratedColumns(statement, queueRecord.iterator(), errorRecords, generatedKeys);
                  }
               } catch (SQLException var19) {
                  if (this.getRollbackOnError()) {
                     connection.rollback();
                  }

                  this.handleBatchUpdateException(queueRecord, var19, errorRecords);
               }
            }

            t = this.commitTimer.time();

            try {
               connection.commit();
            } catch (Throwable var17) {
               if (t != null) {
                  try {
                     t.close();
                  } catch (Throwable var13) {
                     var17.addSuppressed(var13);
                  }
               }

               throw var17;
            }

            if (t != null) {
               t.close();
            }
         } catch (SQLException var20) {
            this.handleSqlException(var20);
         }

         queue.clear();
      }
   }

   @VisibleForTesting
   int setParameters(int opCode, Map columnsToParameters, Record record, Connection connection, PreparedStatement statement) throws OnRecordErrorException {
      int paramIdx = 1;
      if (opCode != 2) {
         paramIdx = this.setParamsToStatement(paramIdx, statement, columnsToParameters, record, connection, opCode);
      }

      if (opCode != 1) {
         paramIdx = this.setPrimaryKeys(paramIdx, record, statement, opCode);
      }

      return paramIdx;
   }

   private void handleBatchUpdateException(Collection failedRecords, SQLException e, List errorRecords) throws StageException {
      if (this.jdbcUtil.isDataError(this.getCustomDataSqlStateCodes(), this.getConnectionString(), e)) {
         String formattedError = JdbcErrors.JDBC_79.getMessage();
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(e);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_79, e, new Object[]{errorInformation}));
         LOG.debug(ErrorLogFormatter.formatException(JdbcErrors.JDBC_79, e, new Object[]{errorInformation}));
         if (!this.getRollbackOnError() && e instanceof BatchUpdateException && ((BatchUpdateException)e).getUpdateCounts().length > 0) {
            BatchUpdateException bue = (BatchUpdateException)e;
            int i = 0;

            for(Iterator var13 = failedRecords.iterator(); var13.hasNext(); ++i) {
               Record record = (Record)var13.next();
               if (i >= bue.getUpdateCounts().length || bue.getUpdateCounts()[i] == -3) {
                  String formattedException = ErrorInformationRetriever.retrieveErrorCause(e);
                  LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_14, e, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedException}));
                  errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_14, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedException, e}));
               }
            }
         } else {
            Iterator var6 = failedRecords.iterator();

            while(var6.hasNext()) {
               Record record = (Record)var6.next();
               String formattedException = ErrorInformationRetriever.retrieveErrorCause(e);
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_14, e, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedException}));
               errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_14, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedException, e}));
            }
         }
      } else {
         this.handleSqlException(e);
      }

   }

   private String generateQuery(int opCode, Map columns, Record record) throws OnRecordErrorException {
      List primaryKeyParams = new LinkedList();
      Iterator var5 = this.getPrimaryKeyColumns().iterator();

      String key;
      while(var5.hasNext()) {
         key = (String)var5.next();
         if (!Objects.isNull(columns.get(key))) {
            primaryKeyParams.add((String)columns.get(key));
         }
      }

      key = this.jdbcUtil.generateQuery(opCode, this.getTableName(), this.getPrimaryKeyColumns(), primaryKeyParams, columns, 1, this.caseSensitive, false, record, false);
      LOG.debug("Generated query: {}", key);
      return key;
   }

   // $FF: synthetic method
   private static Funnel<Map<String, String>> $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "lambda$static$dc642486$1":
            if (lambda.getImplMethodKind() == 6 && lambda.getFunctionalInterfaceClass().equals("com/google/common/hash/Funnel") && lambda.getFunctionalInterfaceMethodName().equals("funnel") && lambda.getFunctionalInterfaceMethodSignature().equals("(Ljava/lang/Object;Lcom/google/common/hash/PrimitiveSink;)V") && lambda.getImplClass().equals("com/streamsets/pipeline/lib/jdbc/JdbcGenericRecordWriter") && lambda.getImplMethodSignature().equals("(Ljava/util/Map;Lcom/google/common/hash/PrimitiveSink;)V")) {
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
