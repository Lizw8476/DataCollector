package com.streamsets.pipeline.stage.origin.startJob;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.startJob.StartJobCommon;
import com.streamsets.pipeline.lib.startJob.StartJobConfig;
import com.streamsets.pipeline.lib.startJob.StartJobErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartJobSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(StartJobSource.class);
   private final StartJobCommon startJobCommon;
   private final StartJobConfig conf;
   private DefaultErrorRecordHandler errorRecordHandler;

   StartJobSource(StartJobConfig conf) {
      this.startJobCommon = new StartJobCommon(conf);
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.startJobCommon.init(issues, this.errorRecordHandler, this.getContext());
      this.startJobCommon.validateSearchModes(issues, this.conf.jobIdConfigList);
      return issues;
   }

   public String produce(String s, int i, BatchMaker batchMaker) throws StageException {
      Executor executor = Executors.newCachedThreadPool();
      List startJobFutures = this.startJobCommon.getStartJobFutures(executor, null);

      try {
         LinkedHashMap outputField = this.startJobCommon.startJobInParallel(startJobFutures);
         Record outputRecord = CommonUtil.createOrchestratorTaskRecord(null, this.getContext(), this.conf.taskName, outputField);
         batchMaker.addRecord(outputRecord, new String[0]);
      } catch (Exception var8) {
         LOG.error(var8.toString(), var8);
         this.errorRecordHandler.onError(StartJobErrors.START_JOB_08, new Object[]{var8.toString(), var8});
      }

      return null;
   }
}
