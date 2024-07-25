package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.RawSourceDefinition;
import com.streamsets.pipeline.api.RawSource;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class RawSourceDefinitionExtractor {
   private static final RawSourceDefinitionExtractor EXTRACTOR = new RawSourceDefinitionExtractor() {
   };

   public static RawSourceDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public List validate(Class klass, Object contextMsg) {
      return new ArrayList();
   }

   public RawSourceDefinition extract(Class klass, Object contextMsg) {
      List errors = this.validate(klass, contextMsg);
      if (errors.isEmpty()) {
         RawSourceDefinition rDef = null;
         RawSource rawSource = (RawSource)klass.getAnnotation(RawSource.class);
         if (rawSource != null) {
            Class rsKlass = rawSource.rawSourcePreviewer();
            List configDefs = (new ConfigDefinitionExtractor()).extract(rsKlass, Collections.emptyList(), Utils.formatL("{} RawSource='{}'", new Object[]{contextMsg, rsKlass.getSimpleName()}));
            rDef = new RawSourceDefinition(rawSource.rawSourcePreviewer().getName(), rawSource.mimeType(), configDefs);
         }

         return rDef;
      } else {
         throw new IllegalArgumentException(Utils.format("Invalid RawSourceDefinition: {}", new Object[]{errors}));
      }
   }
}
