package com.streamsets.pipeline.stage.processor.xmlparser;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class XmlParserProcessor extends SingleLaneRecordProcessor {
   private final XmlParserConfig configs;
   private DataParserFactory parserFactory;

   public XmlParserProcessor(XmlParserConfig configs) {
      this.configs = configs;
   }

   protected List init() {
      List issues = super.init();
      if (this.configs.init(this.getContext(), issues)) {
         this.parserFactory = this.configs.getParserFactory(this.getContext());
      }

      return issues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Field field = record.get(this.configs.fieldPathToParse);
      if (field != null) {
         try {
            DataParser parser = this.parserFactory.getParser("", field.getValueAsString());
            Record xmlRecord = parser.parse();
            switch (this.configs.multipleValuesBehavior) {
               case FIRST_ONLY:
                  record.set(this.configs.parsedFieldPath, xmlRecord != null ? xmlRecord.get() : Field.create(field.getType(), null));
                  batchMaker.addRecord(record);
                  break;
               case ALL_AS_LIST:
                  LinkedList multipleFieldValues;
                  for(multipleFieldValues = new LinkedList(); xmlRecord != null; xmlRecord = parser.parse()) {
                     multipleFieldValues.add(xmlRecord.get());
                  }

                  record.set(this.configs.parsedFieldPath, Field.create(multipleFieldValues));
                  batchMaker.addRecord(record);
                  break;
               case SPLIT_INTO_MULTIPLE_RECORDS:
                  List splitRecords = new LinkedList();

                  for(int i = 0; xmlRecord != null; xmlRecord = parser.parse()) {
                     Record splitRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
                     splitRecord.set(this.configs.parsedFieldPath, xmlRecord.get());
                     splitRecords.add(splitRecord);
                  }

                  Iterator var12 = splitRecords.iterator();

                  while(var12.hasNext()) {
                     Record splitRecord = (Record)var12.next();
                     batchMaker.addRecord(splitRecord);
                  }
            }
         } catch (DataParserException | IOException var11) {
            throw new OnRecordErrorException(Errors.XMLP_01, new Object[]{this.configs.fieldPathToParse, record.getHeader().getSourceId(), var11.toString(), var11});
         }
      }

   }
}
