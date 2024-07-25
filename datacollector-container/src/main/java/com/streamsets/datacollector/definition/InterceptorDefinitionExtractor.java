package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.InterceptorDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.InterceptorDef;
import java.util.ArrayList;
import java.util.List;

public class InterceptorDefinitionExtractor {
   private static final InterceptorDefinitionExtractor EXTRACTOR = new InterceptorDefinitionExtractor() {
   };

   public static InterceptorDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public InterceptorDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      List errors = this.validate(libraryDef, klass);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid Interceptor definition: {}", new Object[]{errors}));
      } else {
         InterceptorDef def = (InterceptorDef)klass.getAnnotation(InterceptorDef.class);
         int version = def.version();
         Class defaultCreator = def.creator();
         return new InterceptorDefinition(libraryDef, klass, libraryDef.getClassLoader(), version, defaultCreator);
      }
   }

   private List validate(StageLibraryDefinition libraryDef, Class klass) {
      List errors = new ArrayList();
      InterceptorDef def = (InterceptorDef)klass.getAnnotation(InterceptorDef.class);
      if (def == null) {
         errors.add(new ErrorMessage(DefinitionError.DEF_300, new Object[]{klass.getCanonicalName()}));
         return errors;
      } else {
         return errors;
      }
   }
}
