package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.ErrorCode;
import java.util.List;

public interface LineagePublisher {
   List init(Context var1);

   boolean publishEvents(List var1);

   void destroy();

   public interface Context {
      String getId();

      ConfigIssue createConfigIssue(ErrorCode var1, Object... var2);

      String getConfig(String var1);
   }

   public interface ConfigIssue {
   }
}
