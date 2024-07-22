package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import java.util.Map;

public interface ProtoConfigurableEntity {
   public interface Context extends ConfigIssueContext, ELContext, MetricContext {
      /** @deprecated */
      @Deprecated
      String getConfig(String var1);

      Configuration getConfiguration();

      int getRunnerId();

      int getRunnerCount();

      String getResourcesDirectory();

      Map getPipelineConstants();

      Record createRecord(String var1);

      Record createRecord(String var1, byte[] var2, String var3);
   }

   public interface ELContext {
      void parseEL(String var1) throws ELEvalException;

      ELVars createELVars();

      ELEval createELEval(String var1);

      ELEval createELEval(String var1, Class... var2);
   }
}
