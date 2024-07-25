package com.streamsets.pipeline;

import java.util.List;

public class ContainerClassLoader extends SDCClassLoader {
   public ContainerClassLoader(String type, String name, List urls, ClassLoader parent, String[] blacklistedPackages, SystemPackage systemPackage, ApplicationPackage applicationPackage, boolean isPrivate, boolean parentIsAPIClassLoader, boolean isStageLibClassLoader) {
      super(type, name, urls, parent, blacklistedPackages, systemPackage, applicationPackage, isPrivate, parentIsAPIClassLoader, isStageLibClassLoader);
   }
}
