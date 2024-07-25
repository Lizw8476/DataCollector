package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;

public class SimpleAssembler extends RecordAssembler {
   public boolean submit(Complex complex) {
      return false;
   }

   public void flush() {
   }
}
