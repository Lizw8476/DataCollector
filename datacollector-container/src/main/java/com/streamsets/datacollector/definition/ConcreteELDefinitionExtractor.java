package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.JvmEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.el.RuntimeEL;
import com.streamsets.pipeline.lib.el.Base64EL;
import com.streamsets.pipeline.lib.el.FileEL;
import com.streamsets.pipeline.lib.el.MathEL;
import com.streamsets.pipeline.lib.el.StringEL;

public class ConcreteELDefinitionExtractor extends ELDefinitionExtractor {
   static final Class[] DEFAULT_EL_DEFS = new Class[]{Base64EL.class, FileEL.class, JvmEL.class, MathEL.class, RuntimeEL.class, StringEL.class, PipelineEL.class, JobEL.class};
   private static final ELDefinitionExtractor EXTRACTOR;

   public static ELDefinitionExtractor get() {
      return EXTRACTOR;
   }

   private ConcreteELDefinitionExtractor(Class[] defaultElDefs) {
      super(defaultElDefs);
   }

   // $FF: synthetic method
   ConcreteELDefinitionExtractor(Class[] x0, Object x1) {
      this(x0);
   }

   static {
      EXTRACTOR = new ConcreteELDefinitionExtractor(DEFAULT_EL_DEFS) {
      };
   }
}
