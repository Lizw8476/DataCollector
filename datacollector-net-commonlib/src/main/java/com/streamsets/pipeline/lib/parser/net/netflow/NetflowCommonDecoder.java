package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.net.netflow.v5.NetflowV5Decoder;
import com.streamsets.pipeline.lib.parser.net.netflow.v9.NetflowV9Decoder;
import com.streamsets.pipeline.lib.parser.net.netflow.v9.NetflowV9TemplateCacheProvider;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ReplayingDecoder;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NetflowCommonDecoder extends ReplayingDecoder {
   private static final Logger LOG = LoggerFactory.getLogger(NetflowCommonDecoder.class);
   private int version;
   private boolean readVersion;
   private NetflowV5Decoder netflowV5Decoder;
   private NetflowV9Decoder netflowV9Decoder;
   private final OutputValuesMode outputValuesMode;
   private final NetflowV9TemplateCacheProvider templateCacheProvider;

   public NetflowCommonDecoder(OutputValuesMode outputValuesMode, int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      this(outputValuesMode, () -> {
         return NetflowV9Decoder.buildTemplateCache(maxTemplateCacheSize, templateCacheTimeoutMs);
      });
   }

   public NetflowCommonDecoder(OutputValuesMode outputValuesMode, NetflowV9TemplateCacheProvider templateCacheProvider) {
      this.version = 0;
      this.readVersion = false;
      this.outputValuesMode = outputValuesMode;
      this.templateCacheProvider = templateCacheProvider;
   }

   public void decodeStandaloneBuffer(ByteBuf buf, List resultMessages, InetSocketAddress sender, InetSocketAddress recipient) throws OnRecordErrorException {
      List results = new LinkedList();

      try {
         this.decode(null, buf, results, sender, recipient, true);
         Iterator var6 = results.iterator();

         while(var6.hasNext()) {
            Object result = var6.next();
            if (result == null) {
               LOG.warn("null result found from decoding standalone Netflow buffer; skipping");
            } else {
               if (!(result instanceof BaseNetflowMessage)) {
                  throw new IllegalStateException(String.format("Found unexpected object type in results: %s", result.getClass().getName()));
               }

               resultMessages.add((BaseNetflowMessage)result);
            }
         }
      } finally {
         this.resetStateVariables();
      }

   }

   protected void decode(ChannelHandlerContext ctx, ByteBuf buf, List out) throws Exception {
      this.decode(ctx, buf, out, null, null, false);
   }

   protected void decode(ChannelHandlerContext ctx, ByteBuf buf, List out, InetSocketAddress sender, InetSocketAddress recipient, boolean packetLengthCheck) throws OnRecordErrorException {
      int packetLength = buf.readableBytes();
      if (!this.readVersion) {
         this.version = buf.readUnsignedShort();
         this.readVersion = true;
         this.checkpoint();
      }

      if (ctx != null) {
         SocketAddress socketAddress;
         if (sender == null) {
            socketAddress = ctx.channel().remoteAddress();
            if (socketAddress instanceof InetSocketAddress) {
               sender = (InetSocketAddress)socketAddress;
            }
         }

         if (recipient == null) {
            socketAddress = ctx.channel().localAddress();
            if (socketAddress instanceof InetSocketAddress) {
               recipient = (InetSocketAddress)socketAddress;
            }
         }
      }

      Object versionSpecificNetflowDecoder;
      switch (this.version) {
         case 5:
            if (this.netflowV5Decoder == null) {
               this.netflowV5Decoder = new NetflowV5Decoder(this);
            }

            versionSpecificNetflowDecoder = this.netflowV5Decoder;
            break;
         case 9:
            if (this.netflowV9Decoder == null) {
               this.netflowV9Decoder = new NetflowV9Decoder(this, this.outputValuesMode, this.templateCacheProvider);
            }

            versionSpecificNetflowDecoder = this.netflowV9Decoder;
            break;
         default:
            this.resetStateVariables();
            throw new OnRecordErrorException(Errors.NETFLOW_00, new Object[]{this.version});
      }

      try {
         out.addAll(((VersionSpecificNetflowDecoder)versionSpecificNetflowDecoder).parse(this.version, packetLength, packetLengthCheck, buf, sender, recipient));
         this.resetStateVariables();
      } catch (Exception var10) {
         this.resetStateVariables();
         throw var10;
      }
   }

   public static String ipV4ToString(int ip) {
      return String.format("%d.%d.%d.%d", ip >> 24 & 255, ip >> 16 & 255, ip >> 8 & 255, ip & 255);
   }

   public static @NotNull String getIpV4Address(byte[] rawBytes) throws OnRecordErrorException {
      try {
         String ipV4Addr = InetAddress.getByAddress(rawBytes).getHostAddress();
         return ipV4Addr;
      } catch (UnknownHostException var2) {
         throw new OnRecordErrorException(Errors.NETFLOW_14, new Object[]{Arrays.toString(rawBytes), var2.getMessage(), var2});
      }
   }

   private void resetStateVariables() {
      this.version = 0;
      this.readVersion = false;
      if (this.netflowV5Decoder != null) {
         this.netflowV5Decoder.resetState();
      }

      if (this.netflowV9Decoder != null) {
         this.netflowV9Decoder.resetState();
      }

   }

   public void doCheckpoint() {
      this.checkpoint();
   }
}
