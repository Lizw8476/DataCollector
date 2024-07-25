package com.streamsets.pipeline.lib.parser.net;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.TooLongFrameException;
import java.nio.charset.Charset;
import java.util.List;

public class DelimitedLengthFieldBasedFrameDecoder extends ByteToMessageDecoder {
   private final int maxFrameLength;
   private final int lengthAdjustment;
   private final boolean failFast;
   private final Charset lengthFieldCharset;
   private final ByteBuf delimiter;
   private final boolean trimLengthString;
   private boolean discardingTooLongFrame;
   private long tooLongFrameLength;
   private long bytesToDiscard;
   private boolean consumingLength = true;
   private long frameLength = 0L;

   public DelimitedLengthFieldBasedFrameDecoder(int maxFrameLength, int lengthAdjustment, boolean failFast, ByteBuf delimiter, Charset lengthFieldCharset, boolean trimLengthString) {
      if (delimiter == null) {
         throw new NullPointerException("delimiter");
      } else if (!delimiter.isReadable()) {
         throw new IllegalArgumentException("empty delimiter");
      } else {
         this.delimiter = delimiter.slice(delimiter.readerIndex(), delimiter.readableBytes());
         this.lengthFieldCharset = lengthFieldCharset;
         this.maxFrameLength = maxFrameLength;
         this.lengthAdjustment = lengthAdjustment;
         this.failFast = failFast;
         this.trimLengthString = trimLengthString;
      }
   }

   protected final void decode(ChannelHandlerContext ctx, ByteBuf in, List out) throws Exception {
      Object decoded = this.decode(ctx, in);
      if (decoded != null) {
         out.add(decoded);
      }

   }

   protected Object decode(ChannelHandlerContext ctx, ByteBuf in) throws Exception {
      long discard;
      if (this.discardingTooLongFrame) {
         discard = this.bytesToDiscard;
         int localBytesToDiscard = (int)Math.min(discard, (long)in.readableBytes());
         in.skipBytes(localBytesToDiscard);
         discard -= (long)localBytesToDiscard;
         this.bytesToDiscard = discard;
         this.failIfNecessary(false);
         return null;
      } else {
         int delimIndex;
         if (this.consumingLength) {
            delimIndex = indexOf(in, this.delimiter);
            if (delimIndex < 0) {
               return null;
            }

            String lengthStr = in.toString(in.readerIndex(), delimIndex, this.lengthFieldCharset);

            try {
               this.frameLength = Long.parseLong(this.trimLengthString ? lengthStr.trim() : lengthStr);
            } catch (NumberFormatException var7) {
               throw new CorruptedFrameException(String.format("Invalid length field decoded (in %s charset): %s", this.lengthFieldCharset.name(), lengthStr), var7);
            }

            if (this.frameLength < 0L) {
               throw new CorruptedFrameException("negative pre-adjustment length field: " + this.frameLength);
            }

            this.frameLength += (long)this.lengthAdjustment;
            in.skipBytes(delimIndex + this.delimiter.capacity());
            this.consumingLength = false;
         }

         if (this.frameLength > (long)this.maxFrameLength) {
            discard = this.frameLength - (long)in.readableBytes();
            this.tooLongFrameLength = this.frameLength;
            if (discard < 0L) {
               in.skipBytes((int)this.frameLength);
            } else {
               this.discardingTooLongFrame = true;
               this.consumingLength = true;
               this.bytesToDiscard = discard;
               in.skipBytes(in.readableBytes());
            }

            this.failIfNecessary(true);
            return null;
         } else {
            delimIndex = (int)this.frameLength;
            if (in.readableBytes() < delimIndex) {
               return null;
            } else {
               this.consumingLength = true;
               this.frameLength = 0L;
               int readerIndex = in.readerIndex();
               ByteBuf frame = this.extractFrame(ctx, in, readerIndex, delimIndex);
               in.readerIndex(readerIndex + delimIndex);
               return frame;
            }
         }
      }
   }

   private void failIfNecessary(boolean firstDetectionOfTooLongFrame) {
      if (this.bytesToDiscard == 0L) {
         long prevTooLongFrameLength = this.tooLongFrameLength;
         this.tooLongFrameLength = 0L;
         this.discardingTooLongFrame = false;
         this.consumingLength = true;
         this.frameLength = 0L;
         if (!this.failFast || firstDetectionOfTooLongFrame) {
            this.fail(prevTooLongFrameLength);
         }
      } else if (this.failFast && firstDetectionOfTooLongFrame) {
         this.fail(this.tooLongFrameLength);
      }

   }

   protected ByteBuf extractFrame(ChannelHandlerContext ctx, ByteBuf buffer, int index, int length) {
      return buffer.slice(index, length).retain();
   }

   private void fail(long frameLength) {
      if (frameLength > 0L) {
         throw new TooLongFrameException("Adjusted frame length exceeds " + this.maxFrameLength + ": " + frameLength + " - discarded");
      } else {
         throw new TooLongFrameException("Adjusted frame length exceeds " + this.maxFrameLength + " - discarding");
      }
   }

   private static int indexOf(ByteBuf haystack, ByteBuf needle) {
      for(int i = haystack.readerIndex(); i < haystack.writerIndex(); ++i) {
         int haystackIndex = i;

         int needleIndex;
         for(needleIndex = 0; needleIndex < needle.capacity() && haystack.getByte(haystackIndex) == needle.getByte(needleIndex); ++needleIndex) {
            ++haystackIndex;
            if (haystackIndex == haystack.writerIndex() && needleIndex != needle.capacity() - 1) {
               return -1;
            }
         }

         if (needleIndex == needle.capacity()) {
            return i - haystack.readerIndex();
         }
      }

      return -1;
   }
}
