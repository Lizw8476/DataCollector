package com.streamsets.pipeline.impl;

import java.util.Collections;
import java.util.List;

public class OffsetAndResult {
   private final Object offset;
   private final List result;

   public OffsetAndResult(Object offset, List result) {
      this.offset = offset;
      this.result = result == null ? Collections.emptyList() : result;
   }

   public Object getOffset() {
      return this.offset;
   }

   public List getResult() {
      return this.result;
   }

   public String toString() {
      return "OffsetAndResult{offset='" + this.offset + '\'' + ", result=" + (this.result == null ? "null" : this.result.size()) + '}';
   }
}
