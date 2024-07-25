package com.streamsets.pipeline.api;

import java.io.IOException;
import java.util.Set;

public abstract class FileRef {
   private final int bufferSize;

   public FileRef(int bufferSize) {
      this.bufferSize = bufferSize;
   }

   public abstract Set getSupportedStreamClasses();

   public abstract AutoCloseable createInputStream(ProtoConfigurableEntity.Context var1, Class var2) throws IOException;

   public int getBufferSize() {
      return this.bufferSize;
   }
}
