package com.streamsets.pipeline.lib.parser.net.netflow;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.net.BaseNetworkMessageDataParser;
import io.netty.buffer.ByteBuf;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;

public class NetflowDataParser extends BaseNetworkMessageDataParser {
   private final NetflowCommonDecoder netflowDecoder;

   public NetflowDataParser(ProtoConfigurableEntity.Context context, String readerId, InputStream inputStream, Long readerOffset, int maxObjectLen, Charset charset, OutputValuesMode outputValuesMode, int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      super(context, readerId, inputStream, readerOffset, maxObjectLen, charset);
      this.netflowDecoder = new NetflowCommonDecoder(outputValuesMode, maxTemplateCacheSize, templateCacheTimeoutMs);
   }

   protected String getTypeName() {
      return "netflow";
   }

   protected void performDecode(ByteBuf byteBuf) throws OnRecordErrorException {
      this.netflowDecoder.decodeStandaloneBuffer(byteBuf, this.decodedMessages, null, null);
   }
}
