package com.streamsets.datacollector.inspector;

import com.streamsets.datacollector.inspector.model.HealthCategoryResult;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;

public interface HealthCategory {
   String getName();

   HealthCategoryResult inspectHealth(Context var1);

   public interface Context {
      Configuration getConfiguration();

      RuntimeInfo getRuntimeInfo();
   }
}
