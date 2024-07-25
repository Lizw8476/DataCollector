package com.streamsets.datacollector.runner.preview;

import com.streamsets.datacollector.runner.BatchImpl;
import com.streamsets.datacollector.runner.BatchMakerImpl;
import com.streamsets.datacollector.runner.ErrorSink;
import com.streamsets.datacollector.runner.EventSink;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.PipeBatch;
import com.streamsets.datacollector.runner.ProcessedSink;
import com.streamsets.datacollector.runner.SourceResponseSinkImpl;
import com.streamsets.datacollector.runner.StageOutput;
import com.streamsets.datacollector.runner.StagePipe;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StagePreviewPipeBatch implements PipeBatch {
   private final String instanceName;
   private final List inputRecords;
   private final List stageOutputSnapshot;
   private final ErrorSink errorSink;
   private final EventSink eventSink;
   private final ProcessedSink processedSink;
   private final SourceResponseSink sourceResponseSink;

   public StagePreviewPipeBatch(String instanceName, List inputRecords) {
      this.instanceName = instanceName;
      this.inputRecords = inputRecords;
      this.stageOutputSnapshot = new ArrayList();
      this.errorSink = new ErrorSink();
      this.eventSink = new EventSink();
      this.processedSink = new ProcessedSink();
      this.sourceResponseSink = new SourceResponseSinkImpl();
   }

   public int getBatchSize() {
      return -1;
   }

   public String getPreviousOffset() {
      return null;
   }

   public void setNewOffset(String offset) {
      throw new UnsupportedOperationException("setNewOffset()");
   }

   public BatchImpl getBatch(Pipe pipe) {
      return new BatchImpl(this.instanceName, null, null, this.inputRecords);
   }

   public void skipStage(Pipe pipe) {
   }

   public BatchMakerImpl startStage(StagePipe pipe) {
      return new BatchMakerImpl(pipe, true);
   }

   public void completeStage(BatchMakerImpl batchMaker) throws StageException {
      this.stageOutputSnapshot.add(new StageOutput(this.instanceName, batchMaker.getStageOutputSnapshot(), this.errorSink, this.eventSink));
   }

   public void completeStage(StagePipe pipe) {
   }

   public Map getLaneOutputRecords(List pipeLanes) {
      throw new UnsupportedOperationException("getLaneOutputRecords()");
   }

   public void overrideStageOutput(StagePipe pipe, StageOutput stageOutput) {
      throw new UnsupportedOperationException();
   }

   public List getSnapshotsOfAllStagesOutput() {
      return this.stageOutputSnapshot;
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
      throw new UnsupportedOperationException("moveLane()");
   }

   public void moveLaneCopying(String inputLane, List outputLanes) {
      throw new UnsupportedOperationException("moveLaneCopying()");
   }

   public int getInputRecords() {
      return 0;
   }

   public int getOutputRecords() {
      return 0;
   }

   public int getErrorRecords() {
      return 0;
   }

   public int getErrorMessages() {
      return 0;
   }

   public List createFailureSnapshot() {
      throw new UnsupportedOperationException("createFailureSnapshot()");
   }
}
