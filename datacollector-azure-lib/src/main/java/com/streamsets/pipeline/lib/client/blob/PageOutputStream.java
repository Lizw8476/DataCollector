package com.streamsets.pipeline.lib.client.blob;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.client.Errors;
import java.io.IOException;
import java.io.OutputStream;
import org.apache.commons.compress.utils.FixedLengthBlockOutputStream;

public class PageOutputStream extends FixedLengthBlockOutputStream {
   public PageOutputStream(OutputStream os) {
      super(os, 512);
   }

   public void close() throws IOException {
      try {
         super.close();
      } catch (RuntimeException var2) {
         if (var2.getMessage().contains("Status code 416")) {
            throw new StageException(Errors.ADLS_16, new Object[]{var2});
         } else {
            throw var2;
         }
      }
   }
}
