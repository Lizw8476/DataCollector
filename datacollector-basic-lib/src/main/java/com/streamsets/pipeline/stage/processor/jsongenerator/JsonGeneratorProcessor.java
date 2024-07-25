package com.streamsets.pipeline.stage.processor.jsongenerator;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.generator.json.JsonCharDataGenerator;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.List;

public class JsonGeneratorProcessor extends SingleLaneRecordProcessor {
   private static final List supportedFieldTypes;
   private final String fieldPathToSerialize;
   private final String outputFieldPath;

   public JsonGeneratorProcessor(String fieldPathToSerialize, String outputFieldPath) {
      this.fieldPathToSerialize = fieldPathToSerialize;
      this.outputFieldPath = outputFieldPath;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (!record.has(this.fieldPathToSerialize)) {
         throw new OnRecordErrorException(Errors.JSON_00, new Object[]{this.fieldPathToSerialize, record.getHeader().getSourceId()});
      } else {
         Field field = record.get(this.fieldPathToSerialize);
         if (field.getValue() == null) {
            throw new OnRecordErrorException(Errors.JSON_01, new Object[]{this.fieldPathToSerialize});
         } else if (!supportedFieldTypes.contains(field.getType())) {
            throw new OnRecordErrorException(Errors.JSON_02, new Object[]{this.fieldPathToSerialize, field.getType()});
         } else {
            Record tempRecord = ((Processor.Context)this.getContext()).createRecord(record.getHeader().getSourceId());
            tempRecord.set(field);
            Writer writer = new StringWriter();

            try {
               JsonCharDataGenerator generator = new JsonCharDataGenerator(this.getContext(), writer, Mode.MULTIPLE_OBJECTS);

               try {
                  generator.write(tempRecord);
               } catch (Throwable var10) {
                  try {
                     generator.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }

                  throw var10;
               }

               generator.close();
            } catch (IOException var11) {
               throw new OnRecordErrorException(Errors.JSON_03, new Object[]{var11.toString(), var11});
            }

            record.set(this.outputFieldPath, Field.create(writer.toString().trim()));
            batchMaker.addRecord(record);
         }
      }
   }

   static {
      supportedFieldTypes = ImmutableList.of(Type.MAP, Type.LIST_MAP, Type.LIST);
   }
}
