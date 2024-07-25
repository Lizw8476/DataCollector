package com.streamsets.pipeline.stage.origin.startPipeline;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.startPipeline.PipelineIdConfig;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineCommon;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineConfig;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineErrors;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineSupplier;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartPipelineSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(StartPipelineSource.class);
   private final StartPipelineCommon startPipelineCommon;
   private final StartPipelineConfig conf;
   private DefaultErrorRecordHandler errorRecordHandler;

   StartPipelineSource(StartPipelineConfig conf) {
      this.startPipelineCommon = new StartPipelineCommon(conf);
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      return this.startPipelineCommon.init(issues, this.errorRecordHandler, this.getContext());
   }

   public String produce(String s, int i, BatchMaker batchMaker) throws StageException {
      List startPipelineFutures = new ArrayList();
      Executor executor = Executors.newCachedThreadPool();
      Iterator var6 = this.conf.pipelineIdConfigList.iterator();

      while(var6.hasNext()) {
         PipelineIdConfig pipelineIdConfig = (PipelineIdConfig)var6.next();
         StartPipelineSupplier startPipelineSupplier = this.startPipelineCommon.getStartPipelineSupplier(pipelineIdConfig, null);
         CompletableFuture future = CompletableFuture.supplyAsync(startPipelineSupplier, executor);
         startPipelineFutures.add(future);
      }

      try {
         LinkedHashMap outputField = this.startPipelineCommon.startPipelineInParallel(startPipelineFutures);
         Record outputRecord = CommonUtil.createOrchestratorTaskRecord(null, this.getContext(), this.conf.taskName, outputField);
         batchMaker.addRecord(outputRecord, new String[0]);
      } catch (Exception var10) {
         LOG.error(var10.toString(), var10);
         this.errorRecordHandler.onError(StartPipelineErrors.START_PIPELINE_04, new Object[]{var10.toString(), var10});
      }

      return null;
   }
}
