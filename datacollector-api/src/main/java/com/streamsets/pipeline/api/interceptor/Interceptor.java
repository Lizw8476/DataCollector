package com.streamsets.pipeline.api.interceptor;

import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.Configuration;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.MetricContext;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public interface Interceptor {
   List init(Context var1);

   List intercept(List var1) throws StageException;

   void destroy();

   public interface Context extends MetricContext {
      ConfigIssue createConfigIssue(ErrorCode var1, Object... var2);

      /** @deprecated */
      @Deprecated
      String getConfig(String var1);

      Configuration getConfiguration();

      BlobStore getBlobStore();

      Object createStage(String var1, Class var2);

      boolean isPreview();

      String getSdcId();

      String getStageInstanceName();

      String getPipelineId();
   }
}
