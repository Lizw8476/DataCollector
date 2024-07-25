package com.streamsets.datacollector.config;

public class LineagePublisherDefinition {
   private final StageLibraryDefinition libraryDefinition;
   private final ClassLoader classLoader;
   private final Class klass;
   private final String name;
   private final String label;
   private final String description;

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public LineagePublisherDefinition(StageLibraryDefinition libraryDefinition, ClassLoader classLoader, Class klass, String name, String label, String description) {
      this.libraryDefinition = libraryDefinition;
      this.classLoader = classLoader;
      this.klass = klass;
      this.name = name;
      this.label = label;
      this.description = description;
   }

   public StageLibraryDefinition getLibraryDefinition() {
      return this.libraryDefinition;
   }

   public ClassLoader getClassLoader() {
      return this.classLoader;
   }

   public Class getKlass() {
      return this.klass;
   }

   public String getName() {
      return this.name;
   }
}
