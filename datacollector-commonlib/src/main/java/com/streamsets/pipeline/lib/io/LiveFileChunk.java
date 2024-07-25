package com.streamsets.pipeline.lib.io;

import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public class LiveFileChunk {
   private final String tag;
   private final LiveFile file;
   private final byte[] data;
   private final Charset charset;
   private final long dataOffset;
   private final int length;
   private final boolean truncated;
   private final List lines;

   LiveFileChunk(String tag, LiveFile file, Charset charset, List lines, boolean truncated) {
      this.tag = tag;
      this.file = file;
      this.charset = charset;
      this.data = null;
      this.dataOffset = -1L;
      this.length = -1;
      this.lines = lines;
      this.truncated = truncated;
   }

   LiveFileChunk(String tag, LiveFile file, Charset charset, byte[] data, long dataOffset, int length, boolean truncated) {
      this.tag = tag;
      this.file = file;
      this.data = data;
      this.charset = charset;
      this.dataOffset = dataOffset;
      this.length = length;
      this.lines = this.createLines();
      this.truncated = truncated;
   }

   public String getTag() {
      return this.tag;
   }

   public LiveFile getFile() {
      return this.file;
   }

   public Charset getCharset() {
      return this.charset;
   }

   public byte[] getBuffer() {
      return this.data;
   }

   public Reader getReader() {
      return new InputStreamReader(new ByteArrayInputStream(this.data, 0, this.length), this.charset);
   }

   public long getOffset() {
      return this.dataOffset;
   }

   public int getLength() {
      return this.length;
   }

   public boolean isTruncated() {
      return this.truncated;
   }

   public List getLines() {
      return this.lines;
   }

   private List createLines() {
      List lines = new ArrayList();
      int start = 0;

      for(int i = 0; i < this.length; ++i) {
         if (this.data[i] == 10) {
            lines.add(new FileLine(this, start, i + 1 - start));
            start = i + 1;
         } else if (this.data[i] == 13 && i + 1 < this.length && this.data[i + 1] == 10) {
            lines.add(new FileLine(this, start, i + 2 - start));
            start = i + 2;
            ++i;
         }
      }

      if (start < this.length) {
         lines.add(new FileLine(this, start, this.length - start));
      }

      return lines;
   }
}
