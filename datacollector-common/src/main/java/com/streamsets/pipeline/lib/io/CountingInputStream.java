package com.streamsets.pipeline.lib.io;

import java.io.IOException;
import java.io.InputStream;
import org.apache.commons.io.input.ProxyInputStream;

public class CountingInputStream extends ProxyInputStream {
   private long pos;
   private long count;
   private long markLimit = 0L;
   private long readAfterMark = 0L;

   public CountingInputStream(InputStream proxy) {
      super(proxy);
   }

   public long skip(long ln) throws IOException {
      long skip = super.skip(ln);
      this.count += skip;
      this.pos += skip;
      this.updateMarkState(skip);
      return skip;
   }

   protected void afterRead(int n) {
      if (n != -1) {
         this.count += (long)n;
         this.pos += (long)n;
         this.updateMarkState((long)n);
      }

   }

   private void updateMarkState(long n) {
      if (this.markLimit > 0L) {
         this.readAfterMark += n;
         if (this.readAfterMark > this.markLimit) {
            this.markLimit = 0L;
            this.readAfterMark = 0L;
         }
      }

   }

   public long getPos() {
      return this.pos;
   }

   public long getCount() {
      return this.count;
   }

   public long resetCount() {
      long tmp = this.count;
      this.count = 0L;
      this.markLimit = 0L;
      this.readAfterMark = 0L;
      return tmp;
   }

   public void mark(int idx) {
      super.mark(idx);
      this.markLimit = (long)idx;
      this.readAfterMark = 0L;
   }

   public void reset() throws IOException {
      super.reset();
      this.count -= this.readAfterMark;
      this.pos -= this.readAfterMark;
   }
}
