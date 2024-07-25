package com.streamsets.pipeline.lib.generator;

import com.streamsets.pipeline.lib.data.DataFactory;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import org.apache.commons.io.IOUtils;

public abstract class DataGeneratorFactory extends DataFactory {
   protected DataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataGenerator getGenerator(File file) throws IOException {
      FileOutputStream fileOutputStream = null;

      DataGenerator var3;
      try {
         fileOutputStream = new FileOutputStream(file);
         var3 = this.getGenerator((OutputStream)fileOutputStream);
      } catch (IOException var7) {
         throw var7;
      } finally {
         IOUtils.closeQuietly(fileOutputStream);
      }

      return var3;
   }

   public DataGenerator getGenerator(OutputStream os, StreamCloseEventHandler streamCloseEventHandler) throws IOException {
      if (streamCloseEventHandler != null) {
         throw new UnsupportedOperationException();
      } else {
         return this.getGenerator(os);
      }
   }

   public abstract DataGenerator getGenerator(OutputStream var1) throws IOException;

   public Writer createWriter(OutputStream os) {
      return new OutputStreamWriter(os, this.getSettings().getCharset());
   }
}
