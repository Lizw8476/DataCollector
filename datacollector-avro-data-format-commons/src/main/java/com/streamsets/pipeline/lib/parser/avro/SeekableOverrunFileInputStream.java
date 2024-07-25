package com.streamsets.pipeline.lib.parser.avro;

import com.streamsets.pipeline.lib.io.OverrunInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import org.apache.avro.file.SeekableInput;

public class SeekableOverrunFileInputStream extends OverrunInputStream implements SeekableInput {
   private final FileInputStream fileInputStream;

   public SeekableOverrunFileInputStream(FileInputStream fileInputStream, int readLimit, boolean enabled) {
      super(fileInputStream, readLimit, enabled);
      this.fileInputStream = fileInputStream;
   }

   public void seek(long l) throws IOException {
      this.fileInputStream.getChannel().position(l);
   }

   public long tell() throws IOException {
      return this.fileInputStream.getChannel().position();
   }

   public long length() throws IOException {
      return this.fileInputStream.getChannel().size();
   }
}
