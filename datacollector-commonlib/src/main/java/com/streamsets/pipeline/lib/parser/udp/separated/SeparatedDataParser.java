package com.streamsets.pipeline.lib.parser.udp.separated;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.net.raw.RawDataMode;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class SeparatedDataParser extends AbstractParser {
   public static final String SENDER_HEADER_ATTR_NAME = "UDP_Sender";
   public static final String RECIPIENT_HEADER_ATTR_NAME = "UDP_Recipient";
   private final RawDataMode rawDataMode;
   private final Charset charset;
   private final String outputFieldPath;
   private final byte[] separatorBytes;
   private long recordId = 0L;

   public SeparatedDataParser(Stage.Context context, RawDataMode rawDataMode, Charset charset, String outputFieldPath, MultipleValuesBehavior multipleValuesBehavior, byte[] separatorBytes) {
      super(context);
      this.rawDataMode = rawDataMode;
      this.charset = charset;
      this.outputFieldPath = outputFieldPath;
      this.separatorBytes = separatorBytes;
   }

   public List parse(ByteBuf buf, InetSocketAddress recipient, InetSocketAddress sender) throws OnRecordErrorException {
      List records = new LinkedList();
      byte[] data = new byte[buf.readableBytes()];
      buf.getBytes(0, data);

      Record record;
      for(Iterator var6 = split(data, this.separatorBytes).iterator(); var6.hasNext(); records.add(record)) {
         byte[] chunk = (byte[])var6.next();
         record = this.context.createRecord(String.format("SeparatedDataParser_%d", Long.valueOf((long)(this.recordId++))));
         record.set(Field.create(Collections.emptyMap()));
         switch (this.rawDataMode) {
            case CHARACTER:
               record.set(this.outputFieldPath, Field.create(new String(chunk, this.charset)));
               break;
            case BINARY:
               record.set(this.outputFieldPath, Field.create(chunk));
               break;
            default:
               throw new IllegalStateException(String.format("Unrecognized rawDataMode: %s", this.rawDataMode.name()));
         }

         if (sender != null) {
            record.getHeader().setAttribute("UDP_Sender", sender.toString());
         }

         if (recipient != null) {
            record.getHeader().setAttribute("UDP_Recipient", recipient.toString());
         }
      }

      return records;
   }

   private static List split(byte[] array, byte[] delimiter) {
      List byteArrays = new LinkedList();
      if (delimiter.length == 0) {
         byteArrays.add(array);
         return byteArrays;
      } else {
         int begin = 0;

         for(int i = 0; i < array.length - delimiter.length + 1; ++i) {
            boolean skipOuterFor = false;

            for(int j = 0; j < delimiter.length; ++j) {
               if (array[i + j] != delimiter[j]) {
                  skipOuterFor = true;
                  break;
               }
            }

            if (!skipOuterFor) {
               if (begin != i) {
                  byteArrays.add(Arrays.copyOfRange(array, begin, i));
               }

               begin = i + delimiter.length;
            }
         }

         if (begin != array.length) {
            byteArrays.add(Arrays.copyOfRange(array, begin, array.length));
         }

         return byteArrays;
      }
   }
}
