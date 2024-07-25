package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.AssemblerException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;

public abstract class RecordAssembler {
   public abstract boolean submit(Complex var1);

   public abstract void flush() throws AssemblerException;

   public void flushOrFail() {
      try {
         this.flush();
      } catch (AssemblerException var2) {
         if (var2.mustFail) {
            throw var2;
         }

         LogVault.debug((String)"Encountered an error when assembling records: {}", (Throwable)var2);
      }

   }
}
