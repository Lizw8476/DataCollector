package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.pipeline.api.lineage.LineagePublisherDef;

public abstract class LineagePublisherDefinitionExtractor {
   private static final LineagePublisherDefinitionExtractor EXTRACTOR = new LineagePublisherDefinitionExtractor() {
   };

   public static LineagePublisherDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public LineagePublisherDefinition extract(StageLibraryDefinition libraryDef, Class klass) {
      LineagePublisherDef sDef = (LineagePublisherDef)klass.getAnnotation(LineagePublisherDef.class);
      String name = StageDefinitionExtractor.getStageName(klass);
      String label = sDef.label();
      String description = sDef.description();
      return new LineagePublisherDefinition(libraryDef, libraryDef == null ? null : libraryDef.getClassLoader(), klass, name, label, description);
   }
}
