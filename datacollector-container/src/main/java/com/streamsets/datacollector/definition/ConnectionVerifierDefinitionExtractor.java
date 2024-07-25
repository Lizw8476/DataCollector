package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.pipeline.api.ConnectionVerifierDef;

public abstract class ConnectionVerifierDefinitionExtractor {
   private static final ConnectionVerifierDefinitionExtractor EXTRACTOR = new ConnectionVerifierDefinitionExtractor() {
   };

   public static ConnectionVerifierDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public ConnectionVerifierDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      ConnectionVerifierDef verifierDef = (ConnectionVerifierDef)klass.getAnnotation(ConnectionVerifierDef.class);
      return new ConnectionVerifierDefinition(klass.getCanonicalName(), verifierDef.connectionFieldName(), verifierDef.connectionSelectionFieldName(), verifierDef.verifierType(), libraryDef.getName());
   }
}
