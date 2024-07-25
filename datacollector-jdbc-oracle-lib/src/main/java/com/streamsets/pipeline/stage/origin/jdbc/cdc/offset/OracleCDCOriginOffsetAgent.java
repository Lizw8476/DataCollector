package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.io.IOUtils;

public class OracleCDCOriginOffsetAgent {
   public static String compress(String source) throws IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
      GZIPOutputStream gzipOutputStream = new GZIPOutputStream(byteArrayOutputStream);
      gzipOutputStream.write(source.getBytes());
      IOUtils.closeQuietly(gzipOutputStream);
      return Base64.encodeBase64String(byteArrayOutputStream.toByteArray());
   }

   public static String uncompress(String source) throws IOException {
      String target = null;
      GZIPInputStream gzipInputStream = null;

      try {
         gzipInputStream = new GZIPInputStream(new ByteArrayInputStream(Base64.decodeBase64(source)));
         target = IOUtils.toString(gzipInputStream);
      } finally {
         IOUtils.closeQuietly(gzipInputStream);
      }

      return target;
   }
}
