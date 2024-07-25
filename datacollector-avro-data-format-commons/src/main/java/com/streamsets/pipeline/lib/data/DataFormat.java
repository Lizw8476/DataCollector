package com.streamsets.pipeline.lib.data;

import java.util.Map;
import java.util.Set;

public interface DataFormat {
   Set getModes();

   Map getConfigs();

   DataFactory create(DataFactory.Settings var1);
}
