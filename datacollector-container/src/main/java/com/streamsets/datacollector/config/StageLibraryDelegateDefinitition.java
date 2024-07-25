package com.streamsets.datacollector.config;

public class StageLibraryDelegateDefinitition {
   private final StageLibraryDefinition libraryDefinition;
   private final Class klass;
   private final ClassLoader classLoader;
   private final Class exportedInterface;

   public StageLibraryDelegateDefinitition(StageLibraryDefinition libraryDefinition, Class klass, Class exportedInterface, ClassLoader classLoader) {
      this.libraryDefinition = libraryDefinition;
      this.klass = klass;
      this.exportedInterface = exportedInterface;
      this.classLoader = classLoader;
   }

   public StageLibraryDefinition getLibraryDefinition() {
      return this.libraryDefinition;
   }

   public Class getKlass() {
      return this.klass;
   }

   public ClassLoader getClassLoader() {
      return this.classLoader;
   }

   public Class getExportedInterface() {
      return this.exportedInterface;
   }
}
