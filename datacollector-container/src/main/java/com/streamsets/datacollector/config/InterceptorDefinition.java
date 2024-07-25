package com.streamsets.datacollector.config;

public class InterceptorDefinition implements PrivateClassLoaderDefinition {
   private final StageLibraryDefinition libraryDefinition;
   private final Class klass;
   private final ClassLoader classLoader;
   private final int version;
   private final Class defaultCreator;

   public InterceptorDefinition(StageLibraryDefinition libraryDefinition, Class klass, ClassLoader classLoader, int version, Class defaultCreator) {
      this.libraryDefinition = libraryDefinition;
      this.klass = klass;
      this.classLoader = classLoader;
      this.version = version;
      this.defaultCreator = defaultCreator;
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

   public int getVersion() {
      return this.version;
   }

   public Class getDefaultCreator() {
      return this.defaultCreator;
   }

   public String getName() {
      return this.klass.getName();
   }

   public ClassLoader getStageClassLoader() {
      return this.classLoader;
   }

   public boolean isPrivateClassLoader() {
      return false;
   }
}
