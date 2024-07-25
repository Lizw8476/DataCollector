package com.streamsets.pipeline.lib.parser;

import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;

public class StringBuilderPoolFactory extends BasePooledObjectFactory<StringBuilder> {
   private final int maxObjectLength;

   public StringBuilderPoolFactory(int maxObjectLength) {
      this.maxObjectLength = maxObjectLength;
   }

   public StringBuilder create() throws Exception {
      return new StringBuilder(this.maxObjectLength);
   }

   public PooledObject wrap(StringBuilder stringBuilder) {
      return new DefaultPooledObject(stringBuilder);
   }
}
