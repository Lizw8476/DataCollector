package com.streamsets.datacollector.runner;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FullPipeBatch implements PipeBatch {
   private static final Logger LOG = LoggerFactory.getLogger(FullPipeBatch.class);
   private final String sourceEntity;
   private final String lastOffset;
   private final int batchSize;

   private final Map<String, List<Record>> fullPayload;
   private final Set<String> processedStages;
   private final List<StageOutput> stageOutputSnapshot;
   private final ErrorSink errorSink;
   private final EventSink eventSink;
   private final ProcessedSink processedSink;
   private final SourceResponseSink sourceResponseSink;
   private String newOffset;
   private int inputRecords;
   private int outputRecords;
   private RateLimiter rateLimiter;
   private boolean isIdleBatch;

   public FullPipeBatch(String sourceEntity, String lastOffset, int batchSize, boolean snapshotStagesOutput) {
      this.sourceEntity = sourceEntity;
      this.lastOffset = lastOffset;
      this.batchSize = batchSize;
      this.fullPayload = new HashMap();
      this.processedStages = new HashSet();
      this.stageOutputSnapshot = snapshotStagesOutput ? new ArrayList() : null;
      this.errorSink = new ErrorSink();
      this.eventSink = new EventSink();
      this.processedSink = new ProcessedSink();
      this.sourceResponseSink = new SourceResponseSinkImpl();
   }

   @VisibleForTesting
   Map getFullPayload() {
      return this.fullPayload;
   }

   public int getBatchSize() {
      return this.batchSize;
   }

   public String getPreviousOffset() {
      return this.lastOffset;
   }

   public void setNewOffset(String offset) {
      this.newOffset = offset;
   }

   public String getNewOffset() {
      return this.newOffset;
   }

   public void setRateLimiter(@Nullable RateLimiter rateLimiter) {
      this.rateLimiter = rateLimiter;
   }

   public BatchImpl getBatch(Pipe pipe) throws StageException {
      List records = new ArrayList();
      List inputLanes = pipe.getInputLanes();
      Iterator var4 = inputLanes.iterator();

      while(var4.hasNext()) {
         String inputLane = (String)var4.next();
         records.addAll((Collection)this.fullPayload.get(inputLane));
      }

      if (pipe.getStage().getDefinition().getType().isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR})) {
         this.outputRecords += records.size();
      }

      records = this.intercept(records, pipe.getStage().getPreInterceptors());
      return new BatchImpl(pipe.getStage().getInfo().getInstanceName(), this.sourceEntity, this.lastOffset, records);
   }

   public BatchMakerImpl startStage(StagePipe pipe) {
      String stageName = pipe.getStage().getInfo().getInstanceName();
      Preconditions.checkState(!this.processedStages.contains(stageName), Utils.formatL("The stage '{}' has been processed already", new Object[]{stageName}));
      this.processedStages.add(stageName);
      this.errorSink.registerInterceptorsForStage(stageName, pipe.getStage().getPreInterceptors());
      this.eventSink.registerInterceptorsForStage(stageName, pipe.getStage().getPostInterceptors());
      Iterator var3 = pipe.getOutputLanes().iterator();

      while(var3.hasNext()) {
         String output = (String)var3.next();
         this.fullPayload.put(output, null);
      }

      int recordAllowance = pipe.getStage().getDefinition().getType() == StageType.SOURCE ? this.getBatchSize() : Integer.MAX_VALUE;
      BatchMakerImpl batchMaker = new BatchMakerImpl(pipe, this.stageOutputSnapshot != null, recordAllowance);
      batchMaker.setRateLimiter(this.rateLimiter);
      return batchMaker;
   }

   public void skipStage(Pipe pipe) {
      String stageName = pipe.getStage().getInfo().getInstanceName();
      if (pipe instanceof StagePipe) {
         this.errorSink.registerInterceptorsForStage(stageName, pipe.getStage().getPreInterceptors());
         this.eventSink.registerInterceptorsForStage(stageName, pipe.getStage().getPostInterceptors());
      }

      pipe.getOutputLanes().stream().forEach((lane) -> {
         this.fullPayload.put((String)lane, Collections.emptyList());
      });
      pipe.getEventLanes().stream().forEach((lane) -> {
         this.fullPayload.putIfAbsent((String)lane, Collections.emptyList());
      });
   }

   public void completeStage(BatchMakerImpl batchMaker) throws StageException {
      StagePipe pipe = batchMaker.getStagePipe();
      if (pipe.getStage().getDefinition().getType() == StageType.SOURCE) {
         this.inputRecords += batchMaker.getSize() + this.errorSink.getErrorRecords(pipe.getStage().getInfo().getInstanceName()).size();
      }

      Map stageOutput = batchMaker.getStageOutput();
      List interceptors = pipe.getStage().getPostInterceptors();
      List stageLaneNames = pipe.getStage().getConfiguration().getOutputLanes();

      for(int i = 0; i < stageLaneNames.size(); ++i) {
         String stageLaneName = (String)stageLaneNames.get(i);
         String pipeLaneName = (String)pipe.getOutputLanes().get(i);
         List records = (List)stageOutput.get(stageLaneName);
         this.fullPayload.put(pipeLaneName, this.intercept(records, interceptors));
      }

      if (this.stageOutputSnapshot != null) {
         String instanceName = pipe.getStage().getInfo().getInstanceName();
         Map records = new HashMap();
         Iterator var12 = batchMaker.getStageOutputSnapshot().entrySet().iterator();

         while(var12.hasNext()) {
            Map.Entry entry = (Map.Entry)var12.next();
            records.put((String)entry.getKey(), this.intercept((List)entry.getValue(), interceptors));
         }

         this.stageOutputSnapshot.add(new StageOutput(instanceName, records, this.errorSink, this.eventSink));
      }

      if (pipe.getStage().getDefinition().getType().isOneOf(new StageType[]{StageType.TARGET, StageType.EXECUTOR})) {
         this.outputRecords -= this.errorSink.getErrorRecords(pipe.getStage().getInfo().getInstanceName()).size();
      }

      this.completeStage(pipe);
   }

   public void completeStage(StagePipe pipe) throws StageException {
      List inputLanes = pipe.getInputLanes();
      Iterator var3 = inputLanes.iterator();

      while(var3.hasNext()) {
         String inputLane = (String)var3.next();
         this.fullPayload.remove(inputLane);
      }

      if (pipe.getEventLanes().size() == 1) {
         this.fullPayload.put((String)pipe.getEventLanes().get(0), this.eventSink.getStageEvents(pipe.getStage().getInfo().getInstanceName()));
      }

   }

   public Map getLaneOutputRecords(List pipeLanes) {
      Map snapshot = new HashMap();
      Iterator var3 = pipeLanes.iterator();

      while(var3.hasNext()) {
         String pipeLane = (String)var3.next();
         snapshot.put(pipeLane, (List)this.fullPayload.get(pipeLane));
      }

      return snapshot;
   }

   private List createSnapshot(List records) {
      List list = new ArrayList(records.size());
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();
         list.add(((RecordImpl)record).clone());
      }

      return list;
   }

   private Map createSnapshot(Map output) {
      Map copy = new HashMap();
      Iterator var3 = output.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         copy.put((String)entry.getKey(), this.createSnapshot((List)entry.getValue()));
      }

      return copy;
   }

   public void overrideStageOutput(StagePipe pipe, StageOutput stageOutput) {
      this.startStage(pipe);
      Iterator var3 = pipe.getOutputLanes().iterator();

      while(var3.hasNext()) {
         String pipeLaneName = (String)var3.next();
         String stageLaneName = LaneResolver.removePostFixFromLane(pipeLaneName);
         this.fullPayload.put(pipeLaneName, (List)stageOutput.getOutput().get(stageLaneName));
      }

      if (pipe.getEventLanes().size() == 1) {
         this.fullPayload.put((String)pipe.getEventLanes().get(0), stageOutput.getEventRecords());
      }

      if (this.stageOutputSnapshot != null) {
         this.stageOutputSnapshot.add(new StageOutput(stageOutput.getInstanceName(), this.createSnapshot(stageOutput.getOutput()), stageOutput.getErrorRecords(), stageOutput.getStageErrors(), stageOutput.getEventRecords()));
      }

   }

   public List getSnapshotsOfAllStagesOutput() {
      return this.stageOutputSnapshot;
   }

   public List createFailureSnapshot() {
      Map<String, Map<String, List<Record>>> salvagedStageOutputs = new LinkedHashMap<>();
      this.fullPayload.forEach((lane, records) -> {
         if (lane.endsWith("::m")) {
            String[] parts = lane.split("::");
            Utils.checkState(parts.length == 3, "Invalid multiplexer lane name: " + lane);
            String stageName = parts[1];
            parts = parts[0].split("--");
            Utils.checkState(parts.length == 2, "Invalid multiplexer lane name: " + lane);
            String laneName = parts[0];
            Map stageOutput = (Map)salvagedStageOutputs.computeIfAbsent(stageName, (name) -> {
               return new LinkedHashMap();
            });
            stageOutput.putIfAbsent(laneName, records);
         }
      });
      List stageOutputSnapshot = new ArrayList();
      salvagedStageOutputs.forEach((stageName, outputs) -> {
         try {
            stageOutputSnapshot.add(new StageOutput(stageName, outputs, this.errorSink, this.eventSink));
         } catch (StageException var5) {
            LOG.debug("Ignoring exception during failure snapshot generation: {}", var5.toString(), var5);
         }

      });
      return stageOutputSnapshot;
   }

   public ErrorSink getErrorSink() {
      return this.errorSink;
   }

   public EventSink getEventSink() {
      return this.eventSink;
   }

   public ProcessedSink getProcessedSink() {
      return this.processedSink;
   }

   public SourceResponseSink getSourceResponseSink() {
      return this.sourceResponseSink;
   }

   public void moveLane(String inputLane, String outputLane) {
      this.fullPayload.put(outputLane, (List)Preconditions.checkNotNull((List)this.fullPayload.remove(inputLane), Utils.formatL("Stream '{}' does not exist", new Object[]{inputLane})));
   }

   public void moveLaneCopying(String inputLane, List outputLanes) {
      List records = (List)Preconditions.checkNotNull((List)this.fullPayload.remove(inputLane), Utils.formatL("Stream '{}' does not exist", new Object[]{inputLane}));
      boolean firstOutputLane = true;
      Iterator var5 = outputLanes.iterator();

      while(var5.hasNext()) {
         String lane = (String)var5.next();
         Preconditions.checkState(!this.fullPayload.containsKey(lane), Utils.formatL("Lane '{}' already exists", new Object[]{lane}));
         if (firstOutputLane) {
            this.fullPayload.put(lane, records);
            firstOutputLane = false;
         } else {
            this.fullPayload.put(lane, this.createCopy(records));
         }
      }

   }

   private List createCopy(List records) {
      List list = new ArrayList(records.size());
      Iterator var3 = records.iterator();

      while(var3.hasNext()) {
         Record record = (Record)var3.next();
         list.add(((RecordImpl)record).clone());
      }

      return list;
   }

   public int getInputRecords() {
      return this.inputRecords;
   }

   public int getOutputRecords() {
      return this.outputRecords;
   }

   public int getErrorRecords() {
      return this.errorSink.getTotalErrorRecords();
   }

   public int getErrorMessages() {
      return this.errorSink.getTotalErrorMessages();
   }

   public String toString() {
      return Utils.format("PipeBatch[previousOffset='{}' currentOffset='{}' batchSize='{}' keepSnapshot='{}' errorRecords='{}]'", new Object[]{this.lastOffset, this.newOffset, this.batchSize, this.stageOutputSnapshot != null, this.errorSink.size()});
   }

   private List intercept(List records, List interceptors) throws StageException {
      Interceptor interceptor;
      for(Iterator var3 = interceptors.iterator(); var3.hasNext(); records = interceptor.intercept(records)) {
         interceptor = (Interceptor)var3.next();
      }

      return records;
   }

   public void setIdleBatch(boolean idleBatch) {
      this.isIdleBatch = idleBatch;
   }

   public boolean isIdleBatch() {
      return this.isIdleBatch;
   }
}
