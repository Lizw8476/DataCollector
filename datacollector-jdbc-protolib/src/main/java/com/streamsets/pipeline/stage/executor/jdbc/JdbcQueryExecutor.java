package com.streamsets.pipeline.stage.executor.jdbc;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.AbstractMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcQueryExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcQueryExecutor.class);
   private static final String CONFIG_PREFIX = "config.";
   static final String QUERIES_CONFIGURATION = "config.queries";
   private static final String PARALLEL_CONFIGURATION = "config.isParallel";
   private static final String INSERT = "INSERT";
   private static final String DELETE = "DELETE";
   private JdbcQueryExecutorConfig config;
   private ErrorRecordHandler errorRecordHandler;
   private ExecutorService service;

   public JdbcQueryExecutor(JdbcQueryExecutorConfig config) {
      this.config = config;
   }

   public List init() {
      List issues = super.init();
      this.config.init(this.getContext(), issues);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (issues.isEmpty()) {
         this.validateQueries(issues);
         this.validateConnection(issues);
         if (this.config.isParallel()) {
            if (this.config.getHikariConfigBean().maximumPoolSize != this.config.getHikariConfigBean().minIdle) {
               LOG.error(ErrorLogFormatter.formatError(QueryExecErrors.JDBC_QUERY_EXECUTOR_003, new Object[0]));
               issues.add(((Target.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.destination.jdbc.Groups.ADVANCED.name(), "config.isParallel", QueryExecErrors.JDBC_QUERY_EXECUTOR_003, new Object[0]));
            } else {
               this.service = Executors.newFixedThreadPool(this.config.getHikariConfigBean().maximumPoolSize);
            }
         }
      }

      return issues;
   }

   private void validateConnection(List issues) {
      try {
         Connection connection = this.config.getConnection();

         try {
            if (connection == null) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "config.queries", QueryExecErrors.JDBC_QUERY_EXECUTOR_002, new Object[0]));
            }
         } catch (Throwable var6) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException var7) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.JDBC.name(), "config.queries", this.config.getErrorCodeRetriever().getErrorCodeFromException(var7), new Object[]{ErrorInformationRetriever.retrieveErrorCause(var7)}));
      }

   }

   private void validateQueries(List issues) {
      List queries = this.config.getQueries();
      boolean queriesAreEmpty = true;
      Iterator var4 = queries.iterator();

      while(var4.hasNext()) {
         String query = (String)var4.next();
         if (!query.trim().isEmpty()) {
            queriesAreEmpty = false;
            break;
         }
      }

      if (queriesAreEmpty) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.destination.jdbc.Groups.JDBC.name(), "config.queries", QueryExecErrors.JDBC_QUERY_EXECUTOR_007, new Object[0]));
      }

   }

   public void write(Batch batch) {
      if (this.config.isParallel()) {
         this.processInParallel(this.errorRecordHandler, batch);
      } else {
         this.processSerially(this.errorRecordHandler, batch);
      }

   }

   private void processSerially(ErrorRecordHandler errorRecordHandler, Batch batch) {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      ELEval eval = ((Target.Context)this.getContext()).createELEval(this.config.getQueriesVariableName());
      Iterator it = batch.getRecords();

      try {
         Connection connection = this.config.getConnection();

         try {
            while(it.hasNext()) {
               Record record = (Record)it.next();
               RecordEL.setRecordInContext(variables, record);
               Iterator var14 = this.config.getQueries().iterator();

               while(var14.hasNext()) {
                  String query = (String)var14.next();
                  if (!query.trim().isEmpty()) {
                     this.processARecord(connection, errorRecordHandler, (String)eval.eval(variables, query, String.class), record);
                  }
               }
            }

            if (this.config.isBatchCommit()) {
               connection.commit();
            }
         } catch (Throwable var11) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var12) {
         ErrorCode errorCode = this.config.getErrorCodeRetriever().getErrorCodeFromException(var12);
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var12, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation});
      }
   }

   private void processInParallel(ErrorRecordHandler errorRecordHandler, Batch batch) {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      ELEval eval = ((Target.Context)this.getContext()).createELEval(this.config.getQueriesVariableName());
      Iterator it = batch.getRecords();
      List insertsAndDeletes = new LinkedList();
      Set updatesAndOthers = new LinkedHashSet();
      Set deletes = new LinkedHashSet();

      Iterator var11;
      String rawQuery;
      while(it.hasNext()) {
         Record record = (Record)it.next();
         RecordEL.setRecordInContext(variables, record);
         var11 = this.config.getQueries().iterator();

         while(var11.hasNext()) {
            rawQuery = (String)var11.next();
            if (!rawQuery.trim().isEmpty()) {
               String query = ((String)eval.eval(variables, rawQuery, String.class)).trim();
               query = query.replace(query.substring(0, query.indexOf(" ")), query.substring(0, query.indexOf(" ")).toUpperCase());
               if (query.startsWith("INSERT")) {
                  insertsAndDeletes.add(this.service.submit(new DBTask(new AbstractMap.SimpleEntry(query, record), errorRecordHandler, this.config)));
               } else if (query.startsWith("DELETE")) {
                  deletes.add(new AbstractMap.SimpleEntry(query, record));
               } else {
                  updatesAndOthers.add(new AbstractMap.SimpleEntry(query, record));
               }
            }
         }
      }

      this.waitForCompletion(insertsAndDeletes);
      if (!updatesAndOthers.isEmpty()) {
         try {
            Connection connection = this.config.getConnection();

            try {
               var11 = updatesAndOthers.iterator();

               while(true) {
                  if (!var11.hasNext()) {
                     if (!this.config.getHikariConfigBean().isAutoCommit()) {
                        connection.commit();
                     }
                     break;
                  }

                  Map.Entry element = (Map.Entry)var11.next();
                  this.processARecord(connection, errorRecordHandler, (String)element.getKey(), (Record)element.getValue());
               }
            } catch (Throwable var15) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var14) {
                     var15.addSuppressed(var14);
                  }
               }

               throw var15;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException var16) {
            ErrorCode errorCode = this.config.getErrorCodeRetriever().getErrorCodeFromException(var16);
            rawQuery = ErrorInformationRetriever.retrieveErrorCause(var16);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var16, new Object[]{rawQuery}));
            throw new StageException(errorCode, new Object[]{rawQuery});
         }
      }

      if (!deletes.isEmpty()) {
         insertsAndDeletes.clear();
         Iterator var18 = deletes.iterator();

         while(var18.hasNext()) {
            Map.Entry element = (Map.Entry)var18.next();
            DBTask task = new DBTask(element, errorRecordHandler, this.config);
            insertsAndDeletes.add(this.service.submit(task));
         }

         this.waitForCompletion(insertsAndDeletes);
      }

   }

   private void processARecord(Connection connection, ErrorRecordHandler errorRecordHandler, String query, Record record) {
      LOG.trace("Executing query: {}", query);
      ResultSet rs = null;

      try {
         Statement stmt = connection.createStatement();

         try {
            boolean queryResult = stmt.execute(query);
            if (queryResult && this.config.queryResultCount) {
               int count = 0;

               for(rs = stmt.getResultSet(); rs.next(); ++count) {
               }

               JdbcQueryExecutorEvents.successfulQuery.create((Target.Context)this.getContext()).with("query", query).with("query-result", count + " row(s) returned").createAndSend();
            } else if (this.config.queryResultCount) {
               JdbcQueryExecutorEvents.successfulQuery.create((Target.Context)this.getContext()).with("query", query).with("query-result", stmt.getUpdateCount() + " row(s) affected").createAndSend();
            } else {
               JdbcQueryExecutorEvents.successfulQuery.create((Target.Context)this.getContext()).with("query", query).createAndSend();
            }
         } catch (Throwable var20) {
            if (stmt != null) {
               try {
                  stmt.close();
               } catch (Throwable var19) {
                  var20.addSuppressed(var19);
               }
            }

            throw var20;
         }

         if (stmt != null) {
            stmt.close();
         }
      } catch (SQLException var21) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var21);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_02, var21, new Object[]{query, errorInformation}));
         EventCreator.EventBuilder failedQueryEventBuilder = JdbcQueryExecutorEvents.failedQuery.create((Target.Context)this.getContext()).with("query", query);
         errorRecordHandler.onError(new OnRecordErrorException(record, JdbcErrors.JDBC_02, new Object[]{query, errorInformation}));
         failedQueryEventBuilder.createAndSend();
      } finally {
         try {
            if (rs != null) {
               rs.close();
            }
         } catch (SQLException var18) {
            LOG.trace("Failed to close result set", var18);
         }

      }

   }

   private void waitForCompletion(List insertsAndDeletes) {
      try {
         Iterator var2 = insertsAndDeletes.iterator();

         while(var2.hasNext()) {
            Future element = (Future)var2.next();
            element.get();
         }

      } catch (ExecutionException | InterruptedException var4) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var4);
         LOG.error(ErrorLogFormatter.formatException(QueryExecErrors.JDBC_QUERY_EXECUTOR_006, var4, new Object[]{errorInformation}));
         throw new StageException(QueryExecErrors.JDBC_QUERY_EXECUTOR_006, new Object[]{errorInformation, var4});
      }
   }

   public void destroy() {
      this.config.destroy();
      if (this.service != null) {
         this.service.shutdown();
         this.service = null;
      }

      super.destroy();
   }
}
