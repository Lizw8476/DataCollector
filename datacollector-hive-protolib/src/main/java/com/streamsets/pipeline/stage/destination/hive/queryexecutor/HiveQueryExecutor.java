package com.streamsets.pipeline.stage.destination.hive.queryexecutor;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.TimeZone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HiveQueryExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(HiveQueryExecutor.class);
   private HiveQueryExecutorConfig config;
   private ErrorRecordHandler errorRecordHandler;
   private ELEval queriesElEval;
   private ELVars elVars;
   private Calendar calendar;
   private static final Joiner NEW_LINE_JOINER = Joiner.on("\n");

   public HiveQueryExecutor(HiveQueryExecutorConfig config) {
      this.config = config;
   }

   public List init() {
      List issues = super.init();
      this.elVars = ((Target.Context)this.getContext()).createELVars();
      this.calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.config.timeZoneID)));
      TimeEL.setCalendarInContext(this.elVars, this.calendar);
      TimeNowEL.setTimeNowInContext(this.elVars, this.calendar.getTime());
      Iterator var2 = this.config.queries.iterator();

      while(var2.hasNext()) {
         String query = (String)var2.next();

         try {
            ((Target.Context)this.getContext()).parseEL(query);
         } catch (ELEvalException var5) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.QUERY.name(), "config.queries", QueryExecErrors.QUERY_EXECUTOR_002, new Object[]{var5.getMessage(), var5}));
         }
      }

      this.config.init(this.getContext(), "config.hiveConfigBean", issues);
      this.queriesElEval = ((Target.Context)this.getContext()).createELEval("queries");
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      TimeEL.setCalendarInContext(variables, this.calendar);
      TimeNowEL.setTimeNowInContext(variables, this.calendar.getTime());

      while(it.hasNext()) {
         Record record = (Record)it.next();
         RecordEL.setRecordInContext(variables, record);

         try {
            List queriesToExecute = this.getEvaluatedQueriesForTheRecord(record, variables);
            this.executeQueries(record, queriesToExecute);
         } catch (OnRecordErrorException var6) {
            LOG.error("Error when processing record: {}", var6.toString(), var6);
            this.errorRecordHandler.onError(var6);
         }
      }

   }

   private List getEvaluatedQueriesForTheRecord(Record record, ELVars variables) throws OnRecordErrorException {
      List evaluatedQueries = new ArrayList();
      List badQueriesAndErrors = new ArrayList();
      Iterator var5 = this.config.queries.iterator();

      while(var5.hasNext()) {
         String confQuery = (String)var5.next();

         try {
            String query = (String)this.queriesElEval.eval(variables, confQuery, String.class);
            evaluatedQueries.add(query);
         } catch (ELEvalException var8) {
            LOG.error("Error evaluating Query : {}, Reason: ", confQuery, var8);
            badQueriesAndErrors.add(Utils.format("Query Failed to Evaluate: {}. Error: {}", new Object[]{confQuery, var8}));
         }
      }

      if (!badQueriesAndErrors.isEmpty()) {
         throw new OnRecordErrorException(record, QueryExecErrors.QUERY_EXECUTOR_002, new Object[]{NEW_LINE_JOINER.join(badQueriesAndErrors)});
      } else {
         return evaluatedQueries;
      }
   }

   private void executeQueries(Record record, List queriesToExecute) throws StageException {
      List remainingQueriesToExecute = new ArrayList();
      remainingQueriesToExecute.addAll(queriesToExecute);
      List failedQueriesToReason = new ArrayList();
      Iterator var5 = queriesToExecute.iterator();

      while(var5.hasNext()) {
         String query = (String)var5.next();
         remainingQueriesToExecute.remove(query);

         try {
            Statement st = this.config.hiveConfigBean.getHiveConnection().createStatement();

            try {
               LOG.debug("Executing Query {}", query);
               st.execute(query);
               HiveQueryExecutorEvents.successfulQuery.create((Target.Context)this.getContext()).with("query", query).createAndSend();
            } catch (Throwable var11) {
               if (st != null) {
                  try {
                     st.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (st != null) {
               st.close();
            }
         } catch (SQLException var12) {
            LOG.error("Failed to execute query: {}", query, var12);
            EventCreator.EventBuilder failedQueryEventBuilder = HiveQueryExecutorEvents.failedQuery.create((Target.Context)this.getContext()).with("query", query);
            failedQueriesToReason.add(Utils.format("Failed to execute query '{}'. Reason: {}", new Object[]{query, var12}));
            if (this.config.stopOnQueryFailure && !remainingQueriesToExecute.isEmpty()) {
               failedQueryEventBuilder.withStringList("unexecuted-queries", remainingQueriesToExecute);
            }

            failedQueryEventBuilder.createAndSend();
            if (this.config.stopOnQueryFailure) {
               break;
            }
         }
      }

      if (!failedQueriesToReason.isEmpty()) {
         throw new OnRecordErrorException(record, QueryExecErrors.QUERY_EXECUTOR_001, new Object[]{NEW_LINE_JOINER.join(failedQueriesToReason)});
      }
   }

   public void destroy() {
      this.config.destroy();
      super.destroy();
   }
}
