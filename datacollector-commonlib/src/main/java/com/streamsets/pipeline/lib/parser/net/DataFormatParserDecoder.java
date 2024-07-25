package com.streamsets.pipeline.lib.parser.net;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.Errors;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import java.time.Clock;
import java.util.List;

public class DataFormatParserDecoder extends ByteToMessageDecoder {
   private final DataParserFactory parserFactory;
   private final Stage.Context context;
   private long lastChannelStart;
   private long totalRecordCount;

   public DataFormatParserDecoder(DataParserFactory parserFactory, Stage.Context context) {
      this.parserFactory = parserFactory;
      this.context = context;
   }

   public void channelActive(ChannelHandlerContext ctx) throws Exception {
      super.channelActive(ctx);
      this.lastChannelStart = Clock.systemUTC().millis();
   }

   protected void decode(ChannelHandlerContext ctx, ByteBuf in, List out) throws Exception {
      int numBytes = in.readableBytes();
      byte[] bytes = new byte[numBytes];
      in.readBytes(bytes);
      DataParser parser = this.parserFactory.getParser(this.generateRecordId(), bytes);

      try {
         Record record;
         try {
            while((record = parser.parse()) != null) {
               out.add(record);
            }
         } catch (RecoverableDataParserException var13) {
         } catch (Exception var14) {
            ExceptionUtils.throwUndeclared(new OnRecordErrorException(Errors.DATA_PARSER_04, new Object[]{var14.getMessage(), var14}));
         }
      } finally {
         parser.close();
      }

   }

   private String generateRecordId() {
      return String.format("DataFormatParserDecoder_%s_%d-%d", this.context.getPipelineId(), this.lastChannelStart, Long.valueOf((long)(this.totalRecordCount++)));
   }
}
