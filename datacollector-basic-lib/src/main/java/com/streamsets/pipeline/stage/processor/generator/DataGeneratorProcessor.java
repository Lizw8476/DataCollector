package com.streamsets.pipeline.stage.processor.generator;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.DataGeneratorException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class DataGeneratorProcessor extends SingleLaneRecordProcessor {
   private final DataGeneratorConfig config;

   public DataGeneratorProcessor(DataGeneratorConfig config) {
      this.config = config;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      try {
         ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
         DataGenerator generator = ((DataFormatGeneratorService)((Processor.Context)this.getContext()).getService(DataFormatGeneratorService.class)).getGenerator(outputStream);
         generator.write(record);
         generator.close();
         byte[] output = outputStream.toByteArray();
         switch (this.config.outputType) {
            case STRING:
               record.set(this.config.targetField, Field.create(Type.STRING, new String(output)));
               break;
            case BYTE_ARRAY:
               record.set(this.config.targetField, Field.create(Type.BYTE_ARRAY, output));
               break;
            default:
               throw new IllegalArgumentException("Unknown OutputType: " + this.config.outputType);
         }

         batchMaker.addRecord(record);
      } catch (DataGeneratorException | IOException var6) {
         throw new OnRecordErrorException(record, Errors.GENERATOR_001, new Object[]{var6.toString(), var6});
      }
   }
}
