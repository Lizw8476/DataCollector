package com.streamsets.pipeline.lib.io;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public class MultiLineLiveFileReader implements LiveFileReader {
   private final String tag;
   private final LiveFileReader reader;
   private final Pattern pattern;
   private boolean incompleteMultiLineTruncated;
   private final StringBuilder incompleteMultiLine;
   private long incompleteMultiLineOffset;

   public MultiLineLiveFileReader(String tag, LiveFileReader reader, Pattern mainLinePattern) {
      this.tag = tag;
      this.reader = reader;
      this.pattern = mainLinePattern;
      this.incompleteMultiLine = new StringBuilder(2048);
   }

   public LiveFile getLiveFile() {
      return this.reader.getLiveFile();
   }

   public Charset getCharset() {
      return this.reader.getCharset();
   }

   public long getOffset() {
      return this.reader.getOffset() - (long)this.incompleteMultiLine.length();
   }

   public boolean hasNext() throws IOException {
      return this.reader.hasNext() || this.incompleteMultiLine.length() != 0;
   }

   public LiveFileChunk next(long waitMillis) throws IOException {
      LiveFileChunk chunk = null;
      if (!this.reader.hasNext()) {
         if (this.incompleteMultiLine.length() > 0) {
            chunk = new LiveFileChunk(this.tag, this.reader.getLiveFile(), this.reader.getCharset(), ImmutableList.of(new FileLine(this.incompleteMultiLineOffset, this.incompleteMultiLine.toString())), this.incompleteMultiLineTruncated);
            this.incompleteMultiLine.setLength(0);
         }
      } else {
         LiveFileChunk newChunk = this.reader.next(waitMillis);
         if (newChunk != null) {
            chunk = this.resolveChunk(newChunk);
         }
      }

      return chunk;
   }

   int findNextMainLine(LiveFileChunk chunk, int startIdx) {
      List lines = chunk.getLines();
      int found = -1;

      for(int i = startIdx; found == -1 && i < lines.size(); ++i) {
         if (this.pattern.matcher(((FileLine)lines.get(i)).getText().trim()).matches()) {
            found = i;
         }
      }

      return found;
   }

   LiveFileChunk resolveChunk(LiveFileChunk chunk) {
      List completeLines = new ArrayList();
      List chunkLines = chunk.getLines();
      if (this.incompleteMultiLine.length() == 0) {
         this.incompleteMultiLineOffset = chunk.getOffset();
         this.incompleteMultiLineTruncated = chunk.isTruncated();
      }

      this.incompleteMultiLineTruncated |= chunk.isTruncated();
      int pos = 0;

      int i;
      for(int idx = this.findNextMainLine(chunk, pos); idx > -1; idx = this.findNextMainLine(chunk, pos)) {
         for(i = pos; i < idx; ++i) {
            this.incompleteMultiLine.append(((FileLine)chunkLines.get(i)).getText());
         }

         if (this.incompleteMultiLine.length() != 0) {
            completeLines.add(new FileLine(this.incompleteMultiLineOffset, this.incompleteMultiLine.toString()));
            this.incompleteMultiLineOffset += (long)this.incompleteMultiLine.length();
            this.incompleteMultiLine.setLength(0);
            this.incompleteMultiLineTruncated = false;
         }

         this.incompleteMultiLine.append(((FileLine)chunkLines.get(idx)).getText());
         pos = idx + 1;
      }

      for(i = pos; i < chunkLines.size(); ++i) {
         this.incompleteMultiLine.append(((FileLine)chunkLines.get(i)).getText());
      }

      if (completeLines.isEmpty()) {
         chunk = null;
      } else {
         chunk = new LiveFileChunk(chunk.getTag(), chunk.getFile(), chunk.getCharset(), completeLines, this.incompleteMultiLineTruncated);
      }

      return chunk;
   }

   public void close() throws IOException {
      this.reader.close();
   }
}
