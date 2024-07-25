package com.streamsets.pipeline.lib.jdbc;

import com.google.common.base.Joiner;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcLoadRecordWriter extends JdbcBaseRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcLoadRecordWriter.class);
   private final DuplicateKeyAction duplicateKeyAction;
   protected final ExecutorService loadOutputExecutor;

   public JdbcLoadRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, List customMappings, DuplicateKeyAction duplicateKeyAction, JdbcRecordReader recordReader, boolean caseSensitive, List customDataSqlStateCodes, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      super(connectionString, dataSource, schema, tableName, false, customMappings, 9, UnsupportedOperationAction.SEND_TO_ERROR, recordReader, null, caseSensitive, customDataSqlStateCodes, errorCodeRetriever);
      this.duplicateKeyAction = duplicateKeyAction;
      String threadName = "JDBC LOAD DATA Stream " + this.getTableName();
      this.loadOutputExecutor = Executors.newSingleThreadExecutor((new ThreadFactoryBuilder()).setNameFormat(threadName).build());
   }

   public void deinit() {
      this.loadOutputExecutor.shutdown();
   }

   public List writePerRecord(Iterator recordIterator) throws StageException {
      throw new UnsupportedOperationException("JdbcLoadRecordWriter supports only batch write.");
   }

   public List writeBatch(Iterator recordIterator) throws StageException {
      List errorRecords = new LinkedList();
      if (!recordIterator.hasNext()) {
         return errorRecords;
      } else {
         Record first = (Record)recordIterator.next();
         SortedMap columnsToParameters = (SortedMap)this.recordReader.getColumnsToParameters(first, 9, this.getColumnsToParameters(), this.getColumnsToFields(), true);
         if (columnsToParameters.isEmpty()) {
            throw new StageException(JdbcErrors.JDBC_22, new Object[0]);
         } else {
            Set columnNames = columnsToParameters.keySet();
            String loadSql = "LOAD DATA LOCAL INFILE '' " + this.duplicateKeyAction.getKeyword() + " INTO TABLE " + this.getTableName() + " (" + Joiner.on(", ").join(columnNames) + ")";

            try {
               Connection connection = this.getDataSource().getConnection();

               try {
                  Connection conn = (Connection)connection.unwrap(Connection.class);
                  PreparedStatement statement = conn.prepareStatement(loadSql);

                  try {
                     PipedInputStream is = new PipedInputStream();
                     PipedOutputStream os = new PipedOutputStream(is);
                     Method invokeMethod = this.getInvokeMethod(statement);
                     invokeMethod.invoke(statement, is);
                     Future future = this.loadOutputExecutor.submit(() -> {
                        try {
                           OutputStreamWriter writer = new OutputStreamWriter(os);

                           try {
                              CSVPrinter printer = new CSVPrinter(writer, CSVFormat.MYSQL);

                              for(Record record = first; record != null; record = recordIterator.hasNext() ? (Record)recordIterator.next() : null) {
                                 int opCode = this.getOperationCode(record, errorRecords);
                                 if (opCode == 9) {
                                    Iterator var10 = columnNames.iterator();

                                    while(var10.hasNext()) {
                                       String column = (String)var10.next();
                                       Field field = record.get((String)this.getColumnsToFields().get(column));
                                       printer.print(field.getValue());
                                    }

                                    printer.println();
                                 } else if (opCode > 0) {
                                    LOG.debug("Sending record to error due to unsupported operation {}", opCode);
                                    errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{opCode}));
                                 }
                              }
                           } catch (Throwable var14) {
                              try {
                                 writer.close();
                              } catch (Throwable var13) {
                                 var14.addSuppressed(var13);
                              }

                              throw var14;
                           }

                           writer.close();
                        } catch (IOException var15) {
                           throw new RuntimeException(var15);
                        }
                     });
                     if (LOG.isDebugEnabled()) {
                        LOG.debug("Executing query: {}", statement.toString());
                     }

                     statement.execute();
                     future.get();
                  } catch (Throwable var16) {
                     if (statement != null) {
                        try {
                           statement.close();
                        } catch (Throwable var15) {
                           var16.addSuppressed(var15);
                        }
                     }

                     throw var16;
                  }

                  if (statement != null) {
                     statement.close();
                  }

                  connection.commit();
               } catch (Throwable var17) {
                  if (connection != null) {
                     try {
                        connection.close();
                     } catch (Throwable var14) {
                        var17.addSuppressed(var14);
                     }
                  }

                  throw var17;
               }

               if (connection != null) {
                  connection.close();
               }
            } catch (SQLException var18) {
               this.handleSqlException(var18);
            } catch (Exception var19) {
               throw new StageException(JdbcErrors.JDBC_58, new Object[]{var19.getMessage(), var19});
            }

            return errorRecords;
         }
      }
   }

   public Method getInvokeMethod(PreparedStatement statement) throws NoSuchMethodException {
      return statement.getClass().getMethod("setLocalInfileInputStream", InputStream.class);
   }
}
