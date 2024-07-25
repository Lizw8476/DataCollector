package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.ext.io.OverrunException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.InputStream;

public class OverrunInputStream extends CountingInputStream {
   private final int readLimit;
   private boolean enabled;

   public OverrunInputStream(InputStream in, int readLimit, boolean enabled) {
      super(in);
      this.readLimit = readLimit;
      this.enabled = enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled && this.readLimit > 0;
      if (enabled) {
         this.resetCount();
      }

   }

   public boolean isEnabled() {
      return this.enabled;
   }

   protected synchronized void afterRead(int n) {
      super.afterRead(n);
      if (this.isEnabled() && this.getCount() > (long)this.readLimit) {
         try {
            ExceptionUtils.throwUndeclared(new OverrunException(Utils.format("Reader exceeded the read limit '{}'", new Object[]{this.readLimit}), this.getPos()));
         } catch (Exception e) {
            throw new RuntimeException(e);
         }
      }

   }
}
