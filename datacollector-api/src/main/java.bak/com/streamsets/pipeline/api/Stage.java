package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import java.util.List;
import java.util.Map;

public interface Stage extends ProtoConfigurableEntity {
   List init(Info var1, Context var2);

   void destroy();

   public interface ConfigIssue {
   }

   public interface Context extends ProtoConfigurableEntity.Context {
      String getEnvironmentVersion();

      ExecutionMode getExecutionMode();

      /** @deprecated */
      @Deprecated
      long getPipelineMaxMemory();

      boolean isPreview();

      UserContext getUserContext();

      Info getStageInfo();

      List getPipelineInfo();

      void reportError(Exception var1);

      void reportError(String var1);

      void reportError(ErrorCode var1, Object... var2);

      OnRecordError getOnErrorRecord();

      long getLastBatchTime();

      boolean isStopped();

      boolean isErrorStage();

      EventRecord createEventRecord(String var1, int var2, String var3);

      LineageEvent createLineageEvent(LineageEventType var1);

      void publishLineageEvent(LineageEvent var1);

      String getSdcId();

      /** @deprecated */
      @Deprecated
      void finishPipeline();

      void finishPipeline(boolean var1);

      String getPipelineId();

      Map getStageRunnerSharedMap();

      Object getService(Class var1);
   }

   public interface UserContext {
      String getUser();

      List getGroups();

      default String getEmail() {
         return null;
      }

      String getAliasName();
   }

   public interface Info {
      String getName();

      int getVersion();

      String getInstanceName();

      String getLabel();
   }
}
