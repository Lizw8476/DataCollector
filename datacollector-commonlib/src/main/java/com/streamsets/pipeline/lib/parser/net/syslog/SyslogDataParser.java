package com.streamsets.pipeline.lib.parser.net.syslog;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.io.CountingReader;
import com.streamsets.pipeline.lib.parser.net.BaseNetworkMessageDataParser;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;

public class SyslogDataParser extends BaseNetworkMessageDataParser {
   private final SyslogDecoder syslogDecoder;

   public SyslogDataParser(ProtoConfigurableEntity.Context context, String readerId, CountingReader reader, long readerOffset, int maxObjectLen, Charset charset) {
      super(context, readerId, reader, readerOffset, maxObjectLen, charset);
      this.syslogDecoder = new SyslogDecoder(charset);
   }

   protected String getTypeName() {
      return "syslog";
   }

   protected void performDecode(ByteBuf byteBuf) throws OnRecordErrorException {
      this.syslogDecoder.decodeStandaloneBuffer(byteBuf, this.decodedMessages, null, null);
   }
}
