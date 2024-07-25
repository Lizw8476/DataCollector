package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Stage;
import java.io.Closeable;
import javax.script.ScriptEngine;
import org.slf4j.Logger;

public final class ScriptStageUtil {
   private ScriptStageUtil() {
   }

   public static void closeEngine(ScriptEngine engine, Stage.Info stageInfo, Logger logger) {
      if (logger.isTraceEnabled()) {
         logger.trace("About to close {} engine for {} stage instance {}", new Object[]{engine.getFactory().getEngineName(), stageInfo.getName(), stageInfo.getInstanceName()});
      }

      try {
         if (engine instanceof AutoCloseable) {
            ((AutoCloseable)engine).close();
         } else if (engine instanceof Closeable) {
            ((Closeable)engine).close();
         }
      } catch (Exception var4) {
         logger.error(Errors.SCRIPTING_11.getMessage(), new Object[]{var4.getClass().getSimpleName(), var4.getMessage(), var4});
      }

   }
}
