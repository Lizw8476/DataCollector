package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.util.PipelineException;
import java.util.List;

public interface SnapshotStore {
   SnapshotInfo create(String var1, String var2, String var3, String var4, String var5, boolean var6) throws PipelineException;

   SnapshotInfo save(String var1, String var2, String var3, long var4, List var6) throws PipelineException;

   SnapshotInfo updateLabel(String var1, String var2, String var3, String var4) throws PipelineException;

   Snapshot get(String var1, String var2, String var3) throws PipelineException;

   SnapshotInfo getInfo(String var1, String var2, String var3) throws PipelineException;

   List getSummaryForPipeline(String var1, String var2) throws PipelineException;

   void deleteSnapshot(String var1, String var2, String var3) throws PipelineException;

   SnapshotInfo updateLabelFromRunHistory(String var1, String var2, String var3, String var4) throws PipelineException;

   Snapshot getFromRunHistory(String var1, String var2, String var3) throws PipelineException;

   SnapshotInfo getInfoFromRunHistory(String var1, String var2, String var3) throws PipelineException;

   List getSummaryForPipelineFromRunHistory(String var1, String var2) throws PipelineException;

   void deleteSnapshotFromRunHistory(String var1, String var2, String var3) throws PipelineException;
}
