package com.streamsets.pipeline.lib.parser.parquet;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.Channels;
import org.apache.parquet.io.DelegatingSeekableInputStream;
import org.apache.parquet.io.InputFile;
import org.apache.parquet.io.SeekableInputStream;

public class ParquetRandomAccessReader implements InputFile {
   private final File file;

   public ParquetRandomAccessReader(File file) {
      this.file = file;
   }

   public long getLength() throws IOException {
      return this.file.length();
   }

   public SeekableInputStream newStream() throws FileNotFoundException {
      return new ParquetSeekableInputStream(new RandomAccessFile(this.file, "r"));
   }

   static class ParquetSeekableInputStream extends DelegatingSeekableInputStream {
      private final RandomAccessFile randomAccessFile;

      public ParquetSeekableInputStream(RandomAccessFile randomAccessFile) {
         super(Channels.newInputStream(randomAccessFile.getChannel()));
         this.randomAccessFile = randomAccessFile;
      }

      public long getPos() throws IOException {
         return this.randomAccessFile.getFilePointer();
      }

      public void seek(long pos) throws IOException {
         this.randomAccessFile.seek(pos);
      }
   }
}
