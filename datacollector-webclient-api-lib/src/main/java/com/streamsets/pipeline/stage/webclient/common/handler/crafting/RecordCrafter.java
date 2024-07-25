package com.streamsets.pipeline.stage.webclient.common.handler.crafting;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientData;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.io.IOException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RecordCrafter {
   protected static final Logger logger = LoggerFactory.getLogger(RecordCrafter.class);
   protected final WebClientRealm realm;
   protected RecordProcessor processor;

   public RecordCrafter(WebClientRealm realm) {
      this.realm = realm;
      this.processor = RecordProcessorFactory.build(realm);
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public void craft(WebClientData data, WebClientHeaders headers) {
      this.parse(null, data, headers);
   }

   public void craft(Optional inputRecord, WebClientData data, WebClientHeaders headers) {
      this.parse(inputRecord, data, headers);
   }

   protected void parse(Optional inputRecord, WebClientData data, WebClientHeaders headers) {
      DataParser parser = data.parser(this.getRealm());

      try {
         this.generate(parser, inputRecord, data, headers);
      } catch (IOException var13) {
         throw DataCollectorErrorResolver.getStageException(var13, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0028, new Object[]{var13.toString()}));
      } finally {
         try {
            if (parser != null) {
               parser.close();
            }
         } catch (Throwable var12) {
            logger.trace("Unexpected error closing parser", var12);
         }

      }

   }

   protected void generate(DataParser parser, Optional inputRecord, WebClientData data, WebClientHeaders headers) throws IOException {
      Record outputRecord;
      while((outputRecord = parser.parse()) != null) {
         this.processor.processRecord(inputRecord, outputRecord, headers);
      }

   }
}
