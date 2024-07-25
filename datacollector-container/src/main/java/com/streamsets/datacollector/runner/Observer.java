package com.streamsets.datacollector.runner;

import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import java.util.List;
import java.util.Map;

public interface Observer {
   void reconfigure();

   boolean isObserving(List var1);

   void observe(Pipe var1, Map var2);

   void setConfiguration(RulesConfigurationChangeRequest var1);

   void setPipelineStartTime(long var1);
}
