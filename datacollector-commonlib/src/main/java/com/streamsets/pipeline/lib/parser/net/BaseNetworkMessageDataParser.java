package com.streamsets.pipeline.lib.parser.net;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.io.CountingReader;
import com.streamsets.pipeline.lib.io.CountingInputStream;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.net.syslog.Errors;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import org.apache.commons.io.IOUtils;

public abstract class BaseNetworkMessageDataParser implements DataParser {
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final int maxObjectLen;
   private final Long readerOffset;
   private final CountingInputStream inputStream;
   private final CountingReader reader;
   private final Charset charset;
   private boolean decoded;
   protected final List decodedMessages;
   private ListIterator decodedMessagesIter;
   private int messageCount;

   protected BaseNetworkMessageDataParser(ProtoConfigurableEntity.Context context, String readerId, InputStream inputStream, Long readerOffset, int maxObjectLen, Charset charset) {
      this(context, readerId, new CountingInputStream(inputStream), null, readerOffset, maxObjectLen, charset);
   }

   protected BaseNetworkMessageDataParser(ProtoConfigurableEntity.Context context, String readerId, CountingReader reader, Long readerOffset, int maxObjectLen, Charset charset) {
      this(context, readerId, null, reader, readerOffset, maxObjectLen, charset);
   }

   protected BaseNetworkMessageDataParser(ProtoConfigurableEntity.Context context, String readerId, CountingInputStream inputStream, CountingReader reader, Long readerOffset, int maxObjectLen, Charset charset) {
      this.decodedMessages = new LinkedList();
      this.context = context;
      this.readerId = readerId;
      this.maxObjectLen = maxObjectLen;
      this.readerOffset = readerOffset;
      this.inputStream = inputStream;
      this.reader = reader;
      this.charset = charset;
   }

   public Record parse() throws IOException, DataParserException {
      if (!this.decoded) {
         this.decodeMessages();
      }

      if (this.decodedMessagesIter.hasNext()) {
         MessageToRecord next = (MessageToRecord)this.decodedMessagesIter.next();
         Record record = this.context.createRecord(String.format("%s_%s_%d", this.readerId, this.getTypeName(), this.messageCount++));
         next.populateRecord(record);
         return record;
      } else {
         return null;
      }
   }

   private void decodeMessages() throws IOException, DataParserException {
      byte[] bytes;
      if (this.inputStream != null) {
         bytes = IOUtils.toByteArray(this.inputStream);
      } else {
         if (this.reader == null) {
            throw new IllegalStateException("Both inputStream and reader were null in BaseNetworkMessageDataParser#decodeMessages");
         }

         bytes = IOUtils.toByteArray(this.reader, this.charset);
      }

      ByteBuf buffer = Unpooled.copiedBuffer(bytes);
      if (this.maxObjectLen > 0) {
         buffer.capacity(this.maxObjectLen);
      }

      if (this.readerOffset != null && this.readerOffset > 0L) {
         buffer.readerIndex(this.readerOffset.intValue());
      }

      try {
         this.performDecode(buffer);
         this.decodedMessagesIter = this.decodedMessages.listIterator();
         this.decoded = true;
      } catch (OnRecordErrorException var4) {
         throw new DataParserException(Errors.SYSLOG_20, new Object[]{var4.getMessage(), var4});
      }
   }

   protected abstract String getTypeName();

   protected abstract void performDecode(ByteBuf var1) throws OnRecordErrorException;

   public String getOffset() throws DataParserException, IOException {
      return String.valueOf(this.inputStream.getPos());
   }

   public void setTruncated() {
   }

   public void close() throws IOException {
   }
}
