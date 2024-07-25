package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SingleLineLiveFileReader implements LiveFileReader {
   private static final Logger LOG = LoggerFactory.getLogger(SingleLineLiveFileReader.class);
   static final long REFRESH_INTERVAL = (long)Integer.parseInt(System.getProperty("LiveFileReader.refresh.ms", "500"));
   private static final long YIELD_INTERVAL = (long)Integer.parseInt(System.getProperty("LiveFileReader.yield.ms", "10"));
   private final RollMode rollMode;
   private final LiveFile originalFile;
   private String tag;
   private LiveFile currentFile;
   private final Charset charset;
   private long offset;
   private boolean truncateMode;
   private final SeekableByteChannel channel;
   private final ByteBuffer buffer;
   private final byte[] chunkBytes;
   private boolean open;
   private long lastLiveFileRefresh;
   private int lastPosCheckedForEol;
   private boolean rolled;

   public SingleLineLiveFileReader(RollMode rollMode, String tag, LiveFile file, Charset charset, long offset, int maxLineLen) throws IOException {
      Utils.checkNotNull(rollMode, "rollMode");
      Utils.checkNotNull(file, "file");
      Utils.checkNotNull(charset, "charset");
      Utils.checkArgument(maxLineLen > 1, "maxLineLen must greater than 1");
      this.validateCharset(charset, '\n', "\\n");
      this.validateCharset(charset, '\r', "\\r");
      this.rollMode = rollMode;
      this.tag = tag;
      this.originalFile = file;
      this.charset = charset;
      this.offset = Math.abs(offset);
      this.truncateMode = offset < 0L;
      this.currentFile = this.originalFile.refresh();
      if (!this.currentFile.equals(this.originalFile)) {
         LOG.debug("Original file '{}' refreshed to '{}'", file, this.currentFile);
      }

      this.channel = Files.newByteChannel(this.currentFile.getPath(), StandardOpenOption.READ);
      this.open = true;

      long actualSize;
      try {
         actualSize = this.channel.size();
      } catch (IOException var12) {
         this.closeChannel();
         throw var12;
      }

      if (offset > actualSize) {
         this.channel.close();
         throw new IOException(Utils.format("File '{}', offset '{}' beyond file size '{}'", new Object[]{this.currentFile.getPath(), offset, actualSize}));
      } else {
         try {
            this.channel.position(this.offset);
         } catch (IOException var11) {
            this.closeChannel();
            throw var11;
         }

         LOG.debug("File '{}', positioned at offset '{}'", this.currentFile, offset);
         this.buffer = ByteBuffer.allocate(maxLineLen);
         this.chunkBytes = new byte[maxLineLen];
         this.lastPosCheckedForEol = 0;
      }
   }

   private void closeChannel() {
      if (this.open) {
         try {
            this.open = false;
            this.channel.close();
         } catch (IOException var2) {
         }
      }

   }

   private void validateCharset(Charset charset, char c, String cStr) {
      ByteBuffer bf = charset.encode("" + c);
      if (bf.limit() != 1) {
         throw new IllegalArgumentException(Utils.format("Charset '{}' does not encode character '{}' in one byte", new Object[]{charset, cStr}));
      } else {
         byte b = bf.get();
         if (b != (byte)c) {
            throw new IllegalArgumentException(Utils.format("Charset '{}' does not encode character '{}' as '{}'", new Object[]{charset, cStr, c}));
         }
      }
   }

   public LiveFile getLiveFile() {
      return this.currentFile;
   }

   public Charset getCharset() {
      return this.charset;
   }

   public long getOffset() {
      Utils.checkState(this.open, Utils.formatL("LiveFileReder for '{}' is not open", new Object[]{this.currentFile}));
      return this.truncateMode ? -this.offset : this.offset;
   }

   public boolean hasNext() throws IOException {
      Utils.checkState(this.open, Utils.formatL("LiveFileReader for '{}' is not open", new Object[]{this.currentFile}));
      return this.buffer.position() > 0 || !this.isEof();
   }

   public LiveFileChunk next(long waitMillis) throws IOException {
      Utils.checkArgument(waitMillis >= 0L, "waitMillis must equal or greater than zero");
      Utils.checkState(this.open, Utils.formatL("LiveFileReader for '{}' is not open", new Object[]{this.currentFile}));
      LiveFileChunk liveFileChunk = null;
      long start = System.currentTimeMillis() + waitMillis;

      try {
         while(this.hasNext()) {
            if (this.truncateMode) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("File '{}' at offset '{} in fast forward mode", this.currentFile, this.channel.position());
               }

               this.truncateMode = this.fastForward();
            }

            if (!this.truncateMode) {
               liveFileChunk = this.readChunk();
               if (LOG.isTraceEnabled()) {
                  LOG.trace("File '{}' at offset '{} got chunk '{}'", new Object[]{this.currentFile, this.channel.position(), liveFileChunk != null});
               }

               if (liveFileChunk != null) {
                  break;
               }
            }

            if (System.currentTimeMillis() - start >= 0L) {
               if (LOG.isTraceEnabled()) {
                  LOG.trace("File '{}' at offset '{} timed out while waiting for chunk", this.currentFile, this.channel.position());
               }
               break;
            }

            if (!ThreadUtil.sleep(YIELD_INTERVAL)) {
               LOG.trace("File '{}' at offset '{} interrupted while yielding CPU", this.currentFile, this.channel.position());
               break;
            }
         }

         this.offset = this.channel.position() - (long)this.buffer.position();
         return liveFileChunk;
      } catch (IOException var7) {
         this.closeChannel();
         throw var7;
      }
   }

   public void close() throws IOException {
      if (this.open) {
         this.open = false;
         this.channel.close();
      }

   }

   private boolean fastForward() throws IOException {
      try {
         this.buffer.clear();
         boolean stillTruncate;
         if (this.channel.read(this.buffer) <= -1 && !this.isEof()) {
            stillTruncate = true;
            this.offset = this.channel.position();
         } else {
            this.buffer.flip();
            int firstEolIdx = this.findEndOfFirstLine(this.buffer);
            if (firstEolIdx > -1) {
               this.buffer.position(firstEolIdx + 1);
               this.buffer.compact();
               stillTruncate = false;
               this.offset = this.channel.position() - (long)this.buffer.position();
            } else {
               stillTruncate = true;
               this.offset = this.channel.position();
            }
         }

         return stillTruncate;
      } catch (IOException var3) {
         this.closeChannel();
         throw var3;
      }
   }

   private LiveFileChunk readChunk() throws IOException {
      try {
         LiveFileChunk liveFileChunk = null;
         if (this.channel.read(this.buffer) > 0 || this.buffer.limit() - this.buffer.position() > 0 || this.isEof()) {
            this.buffer.flip();
            int lastEolIdx = this.isEof() ? this.buffer.limit() : this.findEndOfLastLine(this.buffer);
            int chunkSize;
            if (lastEolIdx > -1) {
               chunkSize = lastEolIdx - this.buffer.position();
               this.buffer.get(this.chunkBytes, 0, chunkSize);
               liveFileChunk = new LiveFileChunk(this.tag, this.currentFile, this.charset, this.chunkBytes, this.offset, chunkSize, false);
            } else if (this.buffer.limit() == this.buffer.capacity()) {
               chunkSize = this.buffer.limit() - this.buffer.position();
               this.buffer.get(this.chunkBytes, 0, chunkSize);
               liveFileChunk = new LiveFileChunk(this.tag, this.currentFile, this.charset, this.chunkBytes, this.offset, chunkSize, true);
               this.truncateMode = true;
            } else {
               liveFileChunk = null;
            }

            this.buffer.compact();
            this.lastPosCheckedForEol = this.buffer.position();
         }

         return liveFileChunk;
      } catch (IOException var4) {
         this.closeChannel();
         throw var4;
      }
   }

   private boolean isEof() throws IOException {
      try {
         if (!this.rolled && this.originalFile.equals(this.currentFile) && System.currentTimeMillis() - this.lastLiveFileRefresh > REFRESH_INTERVAL) {
            this.currentFile = this.originalFile.refresh();
            if (!this.currentFile.equals(this.originalFile)) {
               LOG.debug("Original file '{}' refreshed to '{}'", this.originalFile, this.currentFile);
            }

            this.rolled = this.rollMode.isFileRolled(this.currentFile);
            this.lastLiveFileRefresh = System.currentTimeMillis();
         }

         return this.rolled && this.channel.position() >= this.channel.size();
      } catch (IOException var2) {
         this.closeChannel();
         throw var2;
      }
   }

   private int findEndOfLastLine(ByteBuffer buffer) {
      for(int i = buffer.limit() - 1; i > this.lastPosCheckedForEol; --i) {
         if (buffer.get(i) == 10) {
            return i + 1;
         }
      }

      return -1;
   }

   private int findEndOfFirstLine(ByteBuffer buffer) {
      for(int i = buffer.position(); i < buffer.limit(); ++i) {
         if (buffer.get(i) == 10) {
            return i;
         }

         if (buffer.get(i) == 13) {
            if (i + 1 < buffer.limit() && buffer.get(i + 1) == 10) {
               return i + 1;
            }

            return i;
         }
      }

      return -1;
   }
}
