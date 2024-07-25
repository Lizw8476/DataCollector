package com.streamsets.pipeline.lib.parser;

public abstract class AbstractDataParser implements DataParser {
   protected boolean truncated;

   public void setTruncated() {
      this.truncated = true;
   }
}
