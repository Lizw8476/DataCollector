package com.streamsets.stage.config.utils;

import java.io.ByteArrayOutputStream;

public class ByRefByteArrayOutputStream extends ByteArrayOutputStream {
   public ByRefByteArrayOutputStream() {
      super(1000000);
   }

   public byte[] getInternalBuffer() {
      return this.buf;
   }
}
