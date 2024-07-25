package com.streamsets.pipeline.stage.bigquery.enterprise.executor;

import com.google.api.gax.core.CredentialsProvider;
import com.google.cloud.RetryOption;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryException;
import com.google.cloud.bigquery.Job;
import com.google.cloud.bigquery.JobId;
import com.google.cloud.bigquery.JobInfo;
import com.google.cloud.bigquery.JobStatistics;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.stage.bigquery.enterprise.lib.BigQueryConnectionPoolFactory;
import com.streamsets.pipeline.stage.bigquery.enterprise.lib.BigQueryStagesCommon;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.threeten.bp.Duration;

public class BigQueryExecutor extends BaseExecutor {
   static final Logger LOG = LoggerFactory.getLogger(BigQueryExecutor.class);
   private GenericObjectPool bigQueryServicePool;
   private ErrorRecordHandler errorRecordHandler;
   BigQueryExecutorConfig conf;
   CredentialsProvider credentialsProvider;

   BigQueryExecutor(BigQueryExecutorConfig conf) {
      this.conf = conf;
   }

   public List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         this.validateQueries(issues);
      }

      if (issues.isEmpty() && this.conf.proxyConfig.isEnableProxy()) {
         this.conf.proxyConfig.init(this.getContext(), issues);
      }

      if (issues.isEmpty()) {
         this.conf.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
            this.credentialsProvider = provider;
         });
         BigQueryStagesCommon.getBigQueryService(this.getContext(), this.conf.credentials, this.conf.proxyConfig, issues);
      }

      if (issues.isEmpty()) {
         this.initConnectionPool();
         this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      }

      return issues;
   }

   private void initConnectionPool() {
      Map sharedMap = ((Target.Context)this.getContext()).getStageRunnerSharedMap();
      if (((Target.Context)this.getContext()).getRunnerId() == 0) {
         BigQueryConnectionPoolFactory connectionPoolFactory = new BigQueryConnectionPoolFactory(this.conf.credentials.getProjectId(), this.credentialsProvider, this.conf.proxyConfig);
         GenericObjectPoolConfig connectionPoolConfig = new GenericObjectPoolConfig();
         int poolSize = this.conf.connectionPoolSize == 0 ? ((Target.Context)this.getContext()).getRunnerCount() : this.conf.connectionPoolSize;
         connectionPoolConfig.setMaxTotal(poolSize);
         connectionPoolConfig.setMinIdle(poolSize);
         sharedMap.put("BIGQUERY_CONNECTION_POOL", new GenericObjectPool(connectionPoolFactory, connectionPoolConfig));
      }

      this.bigQueryServicePool = (GenericObjectPool)sharedMap.get("BIGQUERY_CONNECTION_POOL");
   }

   private void validateQueries(List issues) {
      if (this.conf.queries.isEmpty()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.QUERIES.name(), "conf.queries", Errors.BIGQUERY_EXECUTOR_02, new Object[0]));
      }

      Iterator var2 = this.conf.queries.iterator();

      while(var2.hasNext()) {
         String query = (String)var2.next();
         if (query.trim().isEmpty()) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.QUERIES.name(), "conf.queries", Errors.BIGQUERY_EXECUTOR_02, new Object[0]));
            break;
         }
      }

   }

   public void write(Batch batch) throws StageException {
      BigQuery bigQueryService;
      try {
         bigQueryService = (BigQuery)this.bigQueryServicePool.borrowObject();
      } catch (Exception var8) {
         throw new StageException(Errors.BIGQUERY_EXECUTOR_07, new Object[]{var8.getMessage()});
      }

      try {
         if (this.conf.queryMode == QueryMode.SEQUENTIAL) {
            this.runQueriesSequentially(batch, bigQueryService);
         } else if (this.conf.queryMode == QueryMode.PARALLEL) {
            this.runQueriesInParallel(batch, bigQueryService);
         }
      } finally {
         this.bigQueryServicePool.returnObject(bigQueryService);
      }

   }

   private void runQueriesSequentially(Batch batch, BigQuery bigQueryService) {
      Iterator var3 = this.conf.queries.iterator();

      while(var3.hasNext()) {
         String query = (String)var3.next();
         Iterator records = batch.getRecords();
         List queryJobs = new ArrayList();

         while(records.hasNext()) {
            Record currentRecord = (Record)records.next();

            try {
               queryJobs.add(Pair.of(currentRecord, this.runQueryInJobAndSendEvents(query, currentRecord, bigQueryService)));
            } catch (StageException var9) {
               this.errorRecordHandler.onError(new OnRecordErrorException(currentRecord, var9.getErrorCode(), var9.getParams()));
            }
         }

         this.waitJobsForCompletionAndSendEvents(queryJobs);
      }

   }

   private void runQueriesInParallel(Batch batch, BigQuery bigQueryService) {
      Iterator records = batch.getRecords();
      List queryJobs = new ArrayList();

      while(records.hasNext()) {
         Record currentRecord = (Record)records.next();
         Iterator var6 = this.conf.queries.iterator();

         while(var6.hasNext()) {
            String query = (String)var6.next();

            try {
               queryJobs.add(Pair.of(currentRecord, this.runQueryInJobAndSendEvents(query, currentRecord, bigQueryService)));
            } catch (StageException var9) {
               this.errorRecordHandler.onError(new OnRecordErrorException(currentRecord, var9.getErrorCode(), var9.getParams()));
            }
         }
      }

      this.waitJobsForCompletionAndSendEvents(queryJobs);
   }

   private void waitJobsForCompletionAndSendEvents(List queryJobs) {
      Iterator var2 = queryJobs.iterator();

      while(var2.hasNext()) {
         Pair queryJob = (Pair)var2.next();
         Record currentRecord = (Record)queryJob.getLeft();
         Job job = (Job)queryJob.getRight();

         try {
            this.waitJobForCompletionAndSendEvents(job);
         } catch (StageException var7) {
            this.errorRecordHandler.onError(new OnRecordErrorException(currentRecord, var7.getErrorCode(), var7.getParams()));
         }
      }

   }

   private Job runQueryInJobAndSendEvents(String query, Record currentRecord, BigQuery bigQueryService) throws StageException {
      query = this.evalQueryEl(query, currentRecord);

      try {
         return this.runQueryInJob(query, bigQueryService);
      } catch (StageException var5) {
         FailedQueryEvent.eventCreator.create((Target.Context)this.getContext()).with("query", query).createAndSend();
         throw var5;
      }
   }

   private void waitJobForCompletionAndSendEvents(Job queryJob) throws StageException {
      String query = ((QueryJobConfiguration)queryJob.getConfiguration()).getQuery();

      try {
         long totalRows = this.waitJobForCompletion(queryJob);
         EventCreator.EventBuilder successEventBuilder = SuccessfulQueryEvent.eventCreator.create((Target.Context)this.getContext());
         if (this.conf.queryResultCount) {
            successEventBuilder.with("query-result", totalRows);
         }

         successEventBuilder.with("query", query).createAndSend();
      } catch (StageException var6) {
         FailedQueryEvent.eventCreator.create((Target.Context)this.getContext()).with("query", query).createAndSend();
         throw var6;
      }
   }

   private String evalQueryEl(String query, Record currentRecord) {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      ELEval eval = ((Target.Context)this.getContext()).createELEval("queries");
      RecordEL.setRecordInContext(variables, currentRecord);
      return (String)eval.eval(variables, query, String.class);
   }

   private Job runQueryInJob(String query, BigQuery bigQueryService) throws StageException {
      QueryJobConfiguration queryConfig = QueryJobConfiguration.newBuilder(query).setUseQueryCache(this.conf.useQueryCache).setUseLegacySql(this.conf.useLegacySql).build();
      JobInfo jobInfo = JobInfo.newBuilder(queryConfig).setJobId(JobId.of(UUID.randomUUID().toString())).build();
      Job queryJob = bigQueryService.create(jobInfo, new BigQuery.JobOption[0]);
      this.assertJobStatus(queryJob);
      return queryJob;
   }

   private long waitJobForCompletion(Job queryJob) throws StageException {
      try {
         Job completedJob = queryJob.waitFor(new RetryOption[]{RetryOption.initialRetryDelay(Duration.ofSeconds(1L)), RetryOption.totalTimeout(Duration.ofSeconds(this.conf.timeout))});
         this.assertJobStatus(completedJob);
         return this.getAffectedRows(completedJob);
      } catch (InterruptedException var3) {
         LOG.error(Utils.format(String.valueOf(Errors.BIGQUERY_EXECUTOR_06), new Object[]{queryJob.getJobId()}));
         Thread.currentThread().interrupt();
         throw new StageException(Errors.BIGQUERY_EXECUTOR_06, new Object[]{queryJob.getJobId()});
      } catch (BigQueryException var4) {
         throw new StageException(Errors.BIGQUERY_EXECUTOR_03, new Object[]{var4.getError()});
      }
   }

   private void assertJobStatus(Job job) throws StageException {
      if (job == null) {
         LOG.error("Job no longer exists");
         throw new StageException(Errors.BIGQUERY_EXECUTOR_05, new Object[0]);
      } else if (job.getStatus().getError() != null) {
         String errorMsg = job.getStatus().getError().toString();
         LOG.error("Query Job execution error: {}", errorMsg);
         throw new StageException(Errors.BIGQUERY_EXECUTOR_03, new Object[]{errorMsg});
      }
   }

   private long getAffectedRows(Job completedJob) throws InterruptedException {
      Long affectedRows = ((JobStatistics.QueryStatistics)completedJob.getStatistics()).getNumDmlAffectedRows();
      return affectedRows != null ? affectedRows : completedJob.getQueryResults(new BigQuery.QueryResultsOption[0]).getTotalRows();
   }
}
