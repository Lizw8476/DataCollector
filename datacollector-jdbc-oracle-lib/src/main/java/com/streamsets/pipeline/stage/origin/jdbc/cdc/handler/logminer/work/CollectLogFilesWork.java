package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.MinerWork;
import java.util.ArrayList;
import java.util.List;

public class CollectLogFilesWork extends MinerWork {
   private final List onlineLogs = new ArrayList();
   private final List standbyLogs = new ArrayList();
   private final List archivedLogs = new ArrayList();

   public void clear() {
      this.getOnlineLogs().clear();
      this.getStandbyLogs().clear();
      this.getArchivedLogs().clear();
   }

   public List getOnlineLogs() {
      return this.onlineLogs;
   }

   public List getStandbyLogs() {
      return this.standbyLogs;
   }

   public List getArchivedLogs() {
      return this.archivedLogs;
   }
}
