package com.streamsets.pipeline.stage.processor.startPipeline;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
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

public class StartPipelineProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(StartPipelineProcessor.class);
   private final StartPipelineCommon startPipelineCommon;
   private final StartPipelineConfig conf;
   private DefaultErrorRecordHandler errorRecordHandler;

   StartPipelineProcessor(StartPipelineConfig conf) {
      this.startPipelineCommon = new StartPipelineCommon(conf);
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return this.startPipelineCommon.init(issues, this.errorRecordHandler, this.getContext());
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      List startPipelineFutures = new ArrayList();
      Executor executor = Executors.newCachedThreadPool();
      Iterator it = batch.getRecords();
      Record firstRecord = null;

      while(it.hasNext()) {
         Record record = (Record)it.next();
         if (firstRecord == null) {
            firstRecord = record;
         }

         try {
            Iterator var8 = this.conf.pipelineIdConfigList.iterator();

            while(var8.hasNext()) {
               PipelineIdConfig pipelineIdConfig = (PipelineIdConfig)var8.next();
               StartPipelineSupplier startPipelineSupplier = this.startPipelineCommon.getStartPipelineSupplier(pipelineIdConfig, record);
               CompletableFuture future = CompletableFuture.supplyAsync(startPipelineSupplier, executor);
               startPipelineFutures.add(future);
            }
         } catch (OnRecordErrorException var13) {
            LOG.error(var13.toString(), var13);
            this.errorRecordHandler.onError(var13);
         }
      }

      if (!startPipelineFutures.isEmpty()) {
         try {
            LinkedHashMap outputField = this.startPipelineCommon.startPipelineInParallel(startPipelineFutures);
            firstRecord = CommonUtil.createOrchestratorTaskRecord(firstRecord, this.getContext(), this.conf.taskName, outputField);
            batchMaker.addRecord(firstRecord);
         } catch (Exception var12) {
            LOG.error(var12.toString(), var12);
            this.errorRecordHandler.onError(StartPipelineErrors.START_PIPELINE_04, new Object[]{var12.toString(), var12});
         }

      }
   }
}
