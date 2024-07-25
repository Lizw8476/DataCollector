package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.CredentialStoreDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;

public abstract class CredentialStoreDefinitionExtractor {
   private static final CredentialStoreDefinitionExtractor EXTRACTOR = new CredentialStoreDefinitionExtractor() {
   };

   public static CredentialStoreDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public CredentialStoreDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      CredentialStoreDef def = (CredentialStoreDef)klass.getAnnotation(CredentialStoreDef.class);
      String name = StageDefinitionExtractor.getStageName(klass);
      String label = def.label();
      String description = def.description();
      return new CredentialStoreDefinition(libraryDef, klass, name, label, description);
   }
}
