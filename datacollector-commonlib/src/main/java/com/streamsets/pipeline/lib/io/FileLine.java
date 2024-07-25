package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class FileLine {
   private final byte[] buffer;
   private final long fileOffset;
   private final Charset charset;
   private final int offsetInChunk;
   private final int length;
   private String line;

   FileLine(long offsetOfBuffer, String str) {
      this.buffer = null;
      this.charset = StandardCharsets.UTF_8;
      this.fileOffset = offsetOfBuffer;
      this.offsetInChunk = 0;
      this.line = str;
      this.length = str.length();
   }

   FileLine(LiveFileChunk chunk, int offsetInChunk, int length) {
      this.charset = chunk.getCharset();
      this.fileOffset = chunk.getOffset() + (long)offsetInChunk;
      this.buffer = chunk.getBuffer();
      this.offsetInChunk = offsetInChunk;
      this.length = length;
   }

   public String getText() {
      if (this.line == null) {
         this.line = new String(this.buffer, this.offsetInChunk, this.length, this.charset);
      }

      return this.line;
   }

   public Charset getCharset() {
      return this.charset;
   }

   public long getFileOffset() {
      return this.fileOffset;
   }

   public byte[] getBuffer() {
      return this.buffer;
   }

   public int getOffset() {
      return this.offsetInChunk;
   }

   public int getLength() {
      return this.length;
   }

   public String toString() {
      return Utils.format("FileLine='{}'", new Object[]{this.getText()});
   }
}
