package com.streamsets.pipeline.stage.destination.mapreduce;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.converter.AvroParquetConstants;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.mapreduce.config.JobConfig;
import com.streamsets.pipeline.stage.destination.mapreduce.config.MapReduceConfig;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert.AvroConversionCommonConstants;
import com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroorc.AvroOrcConstants;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.util.ReflectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapReduceExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(MapReduceExecutor.class);
   private final MapReduceConfig mapReduceConfig;
   private final JobConfig jobConfig;
   private ErrorRecordHandler errorRecordHandler;
   @VisibleForTesting
   public boolean waitForCompletition;

   public MapReduceExecutor(MapReduceConfig mapReduceConfig, JobConfig jobConfig) {
      this.mapReduceConfig = mapReduceConfig;
      this.jobConfig = jobConfig;
      this.waitForCompletition = false;
   }

   public List init() {
      List issues = super.init();
      issues.addAll(this.mapReduceConfig.init(this.getContext(), "mapReduceConfig"));
      issues.addAll(this.jobConfig.init(this.getContext(), "jobConfig"));
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      return issues;
   }

   public void write(Batch batch) throws StageException {
      EvalContext eval = new EvalContext(this.getContext());
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         eval.setRecord(record);
         Job job = null;

         try {
            Configuration jobConfiguration = new Configuration(this.mapReduceConfig.getConfiguration());
            Iterator var7 = this.jobConfig.jobConfigs.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry entry = (Map.Entry)var7.next();
               String key = eval.evaluateToString("jobConfigs", (String)entry.getKey(), true);
               String value = eval.evaluateToString("jobConfigs", (String)entry.getValue(), false);
               jobConfiguration.set(key, value);
            }

            switch (this.jobConfig.jobType) {
               case AVRO_PARQUET:
                  jobConfiguration.set(AvroConversionCommonConstants.INPUT_FILE, eval.evaluateToString("inputFile", this.jobConfig.avroConversionCommonConfig.inputFile, true));
                  jobConfiguration.set(AvroConversionCommonConstants.OUTPUT_DIR, eval.evaluateToString("outputDirectory", this.jobConfig.avroConversionCommonConfig.outputDirectory, true));
                  jobConfiguration.setBoolean(AvroConversionCommonConstants.KEEP_INPUT_FILE, this.jobConfig.avroConversionCommonConfig.keepInputFile);
                  jobConfiguration.set(AvroParquetConstants.COMPRESSION_CODEC_NAME, eval.evaluateToString("compressionCodec", this.jobConfig.avroParquetConfig.compressionCodec, false));
                  jobConfiguration.setInt(AvroParquetConstants.ROW_GROUP_SIZE, this.jobConfig.avroParquetConfig.rowGroupSize);
                  jobConfiguration.setInt(AvroParquetConstants.PAGE_SIZE, this.jobConfig.avroParquetConfig.pageSize);
                  jobConfiguration.setInt(AvroParquetConstants.DICTIONARY_PAGE_SIZE, this.jobConfig.avroParquetConfig.dictionaryPageSize);
                  jobConfiguration.setInt(AvroParquetConstants.MAX_PADDING_SIZE, this.jobConfig.avroParquetConfig.maxPaddingSize);
                  jobConfiguration.setBoolean(AvroConversionCommonConstants.OVERWRITE_TMP_FILE, this.jobConfig.avroConversionCommonConfig.overwriteTmpFile);
                  jobConfiguration.set(AvroParquetConstants.TIMEZONE, this.jobConfig.avroParquetConfig.timeZoneID);
                  break;
               case AVRO_ORC:
                  jobConfiguration.set(AvroConversionCommonConstants.INPUT_FILE, eval.evaluateToString("inputFile", this.jobConfig.avroConversionCommonConfig.inputFile, true));
                  jobConfiguration.set(AvroConversionCommonConstants.OUTPUT_DIR, eval.evaluateToString("outputDirectory", this.jobConfig.avroConversionCommonConfig.outputDirectory, true));
                  jobConfiguration.setBoolean(AvroConversionCommonConstants.KEEP_INPUT_FILE, this.jobConfig.avroConversionCommonConfig.keepInputFile);
                  jobConfiguration.setBoolean(AvroConversionCommonConstants.OVERWRITE_TMP_FILE, this.jobConfig.avroConversionCommonConfig.overwriteTmpFile);
                  jobConfiguration.setInt(AvroOrcConstants.ORC_BATCH_SIZE, this.jobConfig.avroOrcConfig.orcBatchSize);
               case CUSTOM:
                  break;
               default:
                  throw new UnsupportedOperationException("Unsupported JobType: " + this.jobConfig.jobType);
            }

            job = this.createAndSubmitJob(jobConfiguration);
         } catch (InterruptedException | ELEvalException | IOException var11) {
            LOG.error("Can't submit mapreduce job", var11);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, MapReduceErrors.MAPREDUCE_0005, new Object[]{var11.getMessage(), var11}));
         }

         if (job != null) {
            MapReduceExecutorEvents.JOB_CREATED.create((Target.Context)this.getContext()).with("tracking-url", job.getTrackingURL()).with("job-id", job.getJobID().toString()).createAndSend();
         }
      }

   }

   private Job createAndSubmitJob(Configuration configuration) throws IOException, InterruptedException {
      return (Job)this.mapReduceConfig.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
         Callable jobCreator = (Callable)ReflectionUtils.newInstance(this.jobConfig.getJobCreator(), configuration);
         Job job = (Job)jobCreator.call();
         job.setJobName(this.jobConfig.jobName);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Using the following configuration object for mapreduce job.");
            Iterator var4 = configuration.iterator();

            while(var4.hasNext()) {
               Map.Entry entry = (Map.Entry)var4.next();
               LOG.trace("  Config: {}={}", entry.getKey(), entry.getValue());
            }
         }

         job.submit();
         if (this.waitForCompletition) {
            job.waitForCompletion(true);
         }

         return job;
      });
   }

   private static class EvalContext {
      private ELVars variables;
      private Map evals;
      private Stage.Context context;

      public EvalContext(Stage.Context context) {
         this.context = context;
         this.variables = context.createELVars();
         this.evals = new HashMap();
      }

      public void setRecord(Record record) {
         RecordEL.setRecordInContext(this.variables, record);
      }

      public String evaluateToString(String name, String expr, boolean failOnEmptyString) throws ELEvalException {
         String evaluated = (String)this.evaluate(name, expr, String.class);
         if (failOnEmptyString && StringUtils.isEmpty(evaluated)) {
            throw new ELEvalException(MapReduceErrors.MAPREDUCE_0007, new Object[]{expr, name});
         } else {
            return evaluated;
         }
      }

      public Object evaluate(String name, String expr, Class klass) throws ELEvalException {
         return this.getEval(name).eval(this.variables, expr, klass);
      }

      public ELEval getEval(String name) {
         if (this.evals.containsKey(name)) {
            return (ELEval)this.evals.get(name);
         } else {
            ELEval eval = this.context.createELEval(name);
            this.evals.put(name, eval);
            return eval;
         }
      }
   }
}
