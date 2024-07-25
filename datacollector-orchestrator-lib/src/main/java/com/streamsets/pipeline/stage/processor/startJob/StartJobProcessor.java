package com.streamsets.pipeline.stage.processor.startJob;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.startJob.StartJobCommon;
import com.streamsets.pipeline.lib.startJob.StartJobConfig;
import com.streamsets.pipeline.lib.startJob.StartJobErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartJobProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(StartJobProcessor.class);
   private final StartJobCommon startJobCommon;
   private final StartJobConfig conf;
   private ErrorRecordHandler errorRecordHandler;

   StartJobProcessor(StartJobConfig conf) {
      this.conf = conf;
      this.startJobCommon = new StartJobCommon(conf);
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.startJobCommon.init(issues, this.errorRecordHandler, this.getContext());
      this.startJobCommon.validateSearchModes(issues, this.conf.jobIdConfigList);
      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      List startJobFutures = new ArrayList();
      Executor executor = Executors.newCachedThreadPool();
      Iterator it = batch.getRecords();
      Record firstRecord = null;

      while(it.hasNext()) {
         Record record = (Record)it.next();
         if (firstRecord == null) {
            firstRecord = record;
         }

         try {
            startJobFutures.addAll(this.startJobCommon.getStartJobFutures(executor, record));
         } catch (OnRecordErrorException var10) {
            LOG.error(var10.toString(), var10);
            this.errorRecordHandler.onError(var10);
         }
      }

      if (!startJobFutures.isEmpty()) {
         try {
            LinkedHashMap outputField = this.startJobCommon.startJobInParallel(startJobFutures);
            firstRecord = CommonUtil.createOrchestratorTaskRecord(firstRecord, this.getContext(), this.conf.taskName, outputField);
            batchMaker.addRecord(firstRecord);
         } catch (Exception var9) {
            LOG.error(var9.toString(), var9);
            this.errorRecordHandler.onError(StartJobErrors.START_JOB_08, new Object[]{var9.toString(), var9});
         }

      }
   }
}
