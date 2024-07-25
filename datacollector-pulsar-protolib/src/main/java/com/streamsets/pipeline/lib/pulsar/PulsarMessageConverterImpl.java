package com.streamsets.pipeline.lib.pulsar;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;
import com.streamsets.pipeline.support.service.ServicesUtil;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.pulsar.client.api.Message;

public class PulsarMessageConverterImpl implements PulsarMessageConverter {
   public static final String PULSAR_TOPIC_HEADER = "pulsar.topic";
   private final MessageConfig messageConfig;

   public PulsarMessageConverterImpl(MessageConfig messageConfig) {
      this.messageConfig = messageConfig;
   }

   public List init(Source.Context context) {
      return Collections.emptyList();
   }

   public int convert(BatchMaker batchMaker, Source.Context context, String messageId, Message message) {
      byte[] payload = message.getData();
      int count = 0;
      if (payload.length > 0) {
         try {
            List listOfRecords = ServicesUtil.parseAll(context, context, this.messageConfig.produceSingleRecordPerMessage, messageId, payload);

            for(Iterator var8 = listOfRecords.iterator(); var8.hasNext(); ++count) {
               Record record = (Record)var8.next();
               Map messageProperties = message.getProperties();
               messageProperties.forEach((key, value) -> {
                  record.getHeader().setAttribute(key, value == null ? "" : value);
               });
               record.getHeader().setAttribute("pulsar.topic", message.getTopicName());
               batchMaker.addRecord(record, new String[0]);
            }
         } catch (StageException var11) {
            this.handleException(context, messageId, var11);
         }
      }

      return count;
   }

   private void handleException(Source.Context context, String messageId, Exception e) {
      switch (context.getOnErrorRecord()) {
         case TO_ERROR:
            context.reportError(PulsarErrors.PULSAR_09, new Object[]{messageId, e.toString(), e});
         case DISCARD:
            return;
         case STOP_PIPELINE:
            if (e instanceof StageException) {
               throw (StageException)e;
            }

            throw new StageException(PulsarErrors.PULSAR_09, new Object[]{messageId, e.toString(), e});
         default:
            throw new IllegalStateException(Utils.format("Unknown On Error Value '{}'", new Object[]{context.getOnErrorRecord(), e}));
      }
   }
}
