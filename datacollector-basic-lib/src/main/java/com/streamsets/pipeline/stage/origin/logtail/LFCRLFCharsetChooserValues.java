package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.config.CharsetChooserValues;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;

public class LFCRLFCharsetChooserValues extends CharsetChooserValues {
   public LFCRLFCharsetChooserValues() {
      super(new LFCRLFFilter());
   }

   private static class LFCRLFFilter implements CharsetChooserValues.Filter {
      private LFCRLFFilter() {
      }

      public boolean accept(Charset charset) {
         if (charset.canEncode()) {
            try {
               ByteBuffer bf = charset.encode("\n");
               if (bf.limit() == 1 && bf.get() == 10) {
                  bf = charset.encode("\r");
                  return bf.limit() == 1 && bf.get() == 13;
               } else {
                  return false;
               }
            } catch (Exception var3) {
               return false;
            }
         } else {
            return false;
         }
      }

      // $FF: synthetic method
      LFCRLFFilter(Object x0) {
         this();
      }
   }
}
