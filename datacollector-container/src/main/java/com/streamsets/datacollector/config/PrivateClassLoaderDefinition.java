package com.streamsets.datacollector.config;

public interface PrivateClassLoaderDefinition {
   String getName();

   ClassLoader getStageClassLoader();

   boolean isPrivateClassLoader();
}
