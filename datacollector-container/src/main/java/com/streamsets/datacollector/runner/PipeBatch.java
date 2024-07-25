package com.streamsets.datacollector.runner;

import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import java.util.List;
import java.util.Map;

public interface PipeBatch {
   int getBatchSize();

   String getPreviousOffset();

   void setNewOffset(String var1);

   BatchMakerImpl startStage(StagePipe var1);

   BatchImpl getBatch(Pipe var1) throws StageException;

   void skipStage(Pipe var1);

   void completeStage(BatchMakerImpl var1) throws StageException;

   void completeStage(StagePipe var1) throws StageException;

   Map getLaneOutputRecords(List var1);

   void overrideStageOutput(StagePipe var1, StageOutput var2);

   List getSnapshotsOfAllStagesOutput();

   ErrorSink getErrorSink();

   EventSink getEventSink();

   ProcessedSink getProcessedSink();

   SourceResponseSink getSourceResponseSink();

   void moveLane(String var1, String var2);

   void moveLaneCopying(String var1, List var2);

   int getInputRecords();

   int getOutputRecords();

   int getErrorRecords();

   int getErrorMessages();

   List createFailureSnapshot();
}
