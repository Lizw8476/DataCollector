package com.streamsets.datacollector.stagelibrary;

public interface ClassLoaderReleaser {
   ClassLoaderReleaser NOOP_RELEASER = (classLoader) -> {
   };

   void releaseStageClassLoader(ClassLoader var1);
}
