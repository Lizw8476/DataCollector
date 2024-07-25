package com.streamsets.datacollector.util;

import com.streamsets.pipeline.util.SystemProcess;
import java.io.File;
import java.util.List;

public class SystemProcessFactory {
   public SystemProcess create(String name, File tempDir, List args) {
      return new SystemProcessImpl(name, tempDir, args);
   }
}
