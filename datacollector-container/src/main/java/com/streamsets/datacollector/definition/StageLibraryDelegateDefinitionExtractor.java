package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.config.StageLibraryDelegateDefinitition;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegate;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegateDef;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;

public class StageLibraryDelegateDefinitionExtractor {
   private static final StageLibraryDelegateDefinitionExtractor EXTRACTOR = new StageLibraryDelegateDefinitionExtractor() {
   };

   public static StageLibraryDelegateDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public StageLibraryDelegateDefinitition extract(StageLibraryDefinition libraryDef, Class klass) {
      List errors = this.validate(libraryDef, klass);
      if (!errors.isEmpty()) {
         throw new IllegalArgumentException(Utils.format("Invalid stage library definition: {}", new Object[]{errors}));
      } else {
         StageLibraryDelegateDef def = (StageLibraryDelegateDef)klass.getAnnotation(StageLibraryDelegateDef.class);
         Class exportedInterface = def.value();
         return new StageLibraryDelegateDefinitition(libraryDef, klass, exportedInterface, libraryDef.getClassLoader());
      }
   }

   private List validate(StageLibraryDefinition libraryDef, Class klass) {
      List errors = new ArrayList();
      StageLibraryDelegateDef def = (StageLibraryDelegateDef)klass.getAnnotation(StageLibraryDelegateDef.class);
      if (def == null) {
         errors.add(new ErrorMessage(DefinitionError.DEF_300, new Object[]{klass.getCanonicalName()}));
         return errors;
      } else {
         if (!def.value().isAssignableFrom(klass)) {
            errors.add(new ErrorMessage(DefinitionError.DEF_500, new Object[]{klass.getCanonicalName(), def.value().getCanonicalName()}));
         }

         if (!StageLibraryDelegate.class.isAssignableFrom(klass)) {
            errors.add(new ErrorMessage(DefinitionError.DEF_500, new Object[]{klass.getCanonicalName(), StageLibraryDelegate.class.getCanonicalName()}));
         }

         return errors;
      }
   }
}
