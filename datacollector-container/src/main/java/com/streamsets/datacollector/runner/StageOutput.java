package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;
import java.util.Map;

public class StageOutput {
   private final String instanceName;
   private final Map<String, List<Record>> output;
   private final List<Record> errorRecords;
   private final List<ErrorMessage> stageErrors;
   private final List<Record> eventRecords;

   @SuppressWarnings("unchecked")
   public StageOutput(
           String instanceName,
           Map<String, List<Record>> output,
           ErrorSink errorSink,
           EventSink eventSink
   ) throws StageException {
      this(
              instanceName,
              output,
              errorSink.getErrorRecords(instanceName),
              errorSink.getStageErrors().get(instanceName),
              eventSink.getStageEvents(instanceName)
      );
   }

   public StageOutput(
           String instanceName,
           Map<String, List<Record>> output,
           List<Record> errorRecords,
           List<ErrorMessage> stageErrors,
           List<Record> eventRecords
   ) {
      this.instanceName = instanceName;
      this.output = output;
      this.errorRecords = errorRecords;
      this.stageErrors = stageErrors;
      this.eventRecords = eventRecords;
   }

   public String getInstanceName() {
      return instanceName;
   }

   public Map<String, List<Record>> getOutput() {
      return output;
   }

   public List<Record> getErrorRecords() {
      return errorRecords;
   }

   public List<ErrorMessage> getStageErrors() {
      return stageErrors;
   }

   public List<Record> getEventRecords() {
      return eventRecords;
   }

   @Override
   public String toString() {
      return Utils.format("StageOutput[instance='{}' lanes='{}']", instanceName, output.keySet());
   }
}
