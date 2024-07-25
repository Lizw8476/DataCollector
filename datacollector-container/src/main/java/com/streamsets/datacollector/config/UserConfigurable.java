package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.Config;
import java.util.List;

public interface UserConfigurable {
   Config getConfig(String var1);

   List getConfiguration();
}
