package com.streamsets.datacollector.runner.production;

import com.streamsets.datacollector.config.ErrorRecordPolicy;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.record.HeaderImpl;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.runner.BatchImpl;
import com.streamsets.datacollector.runner.ErrorSink;
import com.streamsets.datacollector.runner.EventSink;
import com.streamsets.datacollector.runner.ProcessedSink;
import com.streamsets.datacollector.runner.StagePipe;
import com.streamsets.datacollector.runner.StageRuntime;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BadRecordsHandler {
   private final ErrorRecordPolicy errorRecordPolicy;
   private final RuntimeInfo runtimeInfo;
   private final String pipelineName;
   private final StageRuntime errorStage;
   private static final Logger LOG = LoggerFactory.getLogger(BadRecordsHandler.class);

   public BadRecordsHandler(ErrorRecordPolicy errorRecordPolicy, RuntimeInfo runtimeInfo, StageRuntime errorStage, String pipelineName) {
      this.errorRecordPolicy = errorRecordPolicy;
      this.runtimeInfo = runtimeInfo;
      this.errorStage = errorStage;
      this.pipelineName = pipelineName;
   }

   public String getInstanceName() {
      return this.errorStage.getInfo().getInstanceName();
   }

   public List<Issue> init(StagePipe.Context context) {
      return this.errorStage.init();
   }

   public void handle(String sourceEntity, String sourceOffset, ErrorSink errorSink, SourceResponseSink sourceResponseSink) throws StageException {
      List badRecords = this.getBadRecords(errorSink);
      if (!badRecords.isEmpty()) {
         synchronized(this.errorStage) {
            this.errorStage.execute(sourceOffset, -1, new BatchImpl("errorStage", sourceEntity, sourceOffset, badRecords), null, null, new EventSink(), null, sourceResponseSink);
         }
      }
   }

   public void destroy() {
      this.errorStage.getStage().destroy();
   }

   private List getBadRecords(ErrorSink errorSink) {
      List badRecords = new ArrayList();
      Iterator var3 = errorSink.getErrorRecords().entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         Iterator var5 = ((List)entry.getValue()).iterator();

         while(var5.hasNext()) {
            Record record = (Record)var5.next();
            RecordImpl errorRecord;
            switch (this.errorRecordPolicy) {
               case ORIGINAL_RECORD:
                  errorRecord = null;
                  if (record == null) {
                     LOG.error(ContainerError.CONTAINER_01900.getMessage());
                  } else {
                     HeaderImpl recordHeader = ((RecordImpl)record).getHeader();
                     if (recordHeader == null) {
                        LOG.error(ContainerError.CONTAINER_01901.getMessage(), record);
                     } else if (recordHeader.isMapNull()) {
                        LOG.error(ContainerError.CONTAINER_01902.getMessage(), record);
                     } else if (recordHeader.isMapEmpty()) {
                        LOG.error(ContainerError.CONTAINER_01903.getMessage(), record);
                     } else {
                        try {
                           errorRecord = (RecordImpl)recordHeader.getSourceRecord();
                        } catch (NullPointerException var10) {
                           LOG.error(ContainerError.CONTAINER_01904.getMessage(), record);
                        }

                        if (errorRecord == null) {
                           LOG.error(ContainerError.CONTAINER_01905.getMessage(), record);
                        }
                     }
                  }
                  break;
               case STAGE_RECORD:
                  errorRecord = (RecordImpl)record;
                  break;
               default:
                  throw new IllegalArgumentException("Unknown error record policy: " + this.errorRecordPolicy);
            }

            if (errorRecord != null) {
               errorRecord.getHeader().copyErrorFrom(record);
               errorRecord.getHeader().setErrorContext(this.runtimeInfo.getId(), this.pipelineName);
               badRecords.add(errorRecord);
            }
         }
      }

      return badRecords;
   }
}
