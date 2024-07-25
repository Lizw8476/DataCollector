package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class DBTask implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(DBTask.class);
   private final String query;
   private final Record record;
   private final ErrorRecordHandler errorRecordHandler;
   private final JdbcQueryExecutorConfig config;

   public DBTask(Map.Entry queryAndRecord, ErrorRecordHandler errorRecordHandler, JdbcQueryExecutorConfig config) {
      LOG.trace("DBTask: create thread {} query {} ", Thread.currentThread().getName(), queryAndRecord.getKey());
      this.query = (String)queryAndRecord.getKey();
      this.record = (Record)queryAndRecord.getValue();
      this.errorRecordHandler = errorRecordHandler;
      this.config = config;
   }

   public Void call() {
      LOG.debug("thread {} query {} ", Thread.currentThread().getName(), this.query);

      try {
         Connection conn = this.config.getConnection();

         try {
            try {
               Statement stmt = conn.createStatement();

               try {
                  stmt.execute(this.query);
                  if (!this.config.getHikariConfigBean().isAutoCommit()) {
                     conn.commit();
                  }
               } catch (Throwable var11) {
                  if (stmt != null) {
                     try {
                        stmt.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (stmt != null) {
                  stmt.close();
               }
            } catch (SQLException var12) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
               LOG.trace(ErrorLogFormatter.formatException(JdbcErrors.JDBC_02, var12, new Object[]{this.query, errorInformation}));
               synchronized(this.errorRecordHandler) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(this.record, JdbcErrors.JDBC_02, new Object[]{this.query, errorInformation}));
               }
            }
         } catch (Throwable var13) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var8) {
                  var13.addSuppressed(var8);
               }
            }

            throw var13;
         }

         if (conn != null) {
            conn.close();
         }
      } catch (SQLException var14) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var14);
         ErrorCode errorCode = this.config.getErrorCodeRetriever().getErrorCodeFromException(var14);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var14, new Object[]{errorInformation}));
         synchronized(this.errorRecordHandler) {
            this.errorRecordHandler.onError(new OnRecordErrorException(this.record, errorCode, new Object[]{errorInformation}));
         }
      }

      return null;
   }
}
