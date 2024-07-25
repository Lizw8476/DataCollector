package com.streamsets.pipeline.stage.processor.mleap;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ml.combust.mleap.core.types.BasicType;
import ml.combust.mleap.core.types.StructField;
import ml.combust.mleap.core.types.StructType;
import ml.combust.mleap.runtime.MleapContext;
import ml.combust.mleap.runtime.frame.DefaultLeapFrame;
import ml.combust.mleap.runtime.frame.Row;
import ml.combust.mleap.runtime.frame.Transformer;
import ml.combust.mleap.runtime.javadsl.BundleBuilder;
import ml.combust.mleap.runtime.javadsl.ContextBuilder;
import ml.combust.mleap.runtime.javadsl.LeapFrameBuilder;
import ml.combust.mleap.runtime.javadsl.LeapFrameSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MLeapProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(MLeapProcessor.class);
   private final MLeapProcessorConfigBean conf;
   private Map fieldNameMap = new HashMap();
   private Transformer mLeapPipeline;
   private LeapFrameBuilder leapFrameBuilder;
   private LeapFrameSupport leapFrameSupport;
   private ErrorRecordHandler errorRecordHandler;

   MLeapProcessor(MLeapProcessorConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List configIssues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      if (configIssues.isEmpty()) {
         try {
            File mLeapModel = new File(this.conf.modelPath);
            if (!mLeapModel.isAbsolute()) {
               mLeapModel = (new File(((Processor.Context)this.getContext()).getResourcesDirectory(), this.conf.modelPath)).getAbsoluteFile();
            }

            MleapContext mleapContext = (new ContextBuilder()).createMleapContext();
            BundleBuilder bundleBuilder = new BundleBuilder();
            this.mLeapPipeline = (Transformer)bundleBuilder.load(mLeapModel, mleapContext).root();
         } catch (Exception var8) {
            configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MLEAP.name(), "conf.modelPath", Errors.MLEAP_00, new Object[]{var8}));
            return configIssues;
         }

         this.leapFrameBuilder = new LeapFrameBuilder();
         this.leapFrameSupport = new LeapFrameSupport();
         Iterator var9 = this.conf.inputConfigs.iterator();

         while(var9.hasNext()) {
            InputConfig inputConfig = (InputConfig)var9.next();
            this.fieldNameMap.put(inputConfig.pmmlFieldName, inputConfig.fieldName);
         }

         StructType inputSchema = this.mLeapPipeline.inputSchema();
         List structFieldList = this.leapFrameSupport.getFields(inputSchema);
         List missingInputFieldNames = (List)structFieldList.stream().filter((structField) -> {
            return !this.fieldNameMap.containsKey(structField.name());
         }).map(StructField::name).collect(Collectors.toList());
         if (!missingInputFieldNames.isEmpty()) {
            configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MLEAP.name(), "conf.inputConfigs", Errors.MLEAP_01, new Object[]{missingInputFieldNames}));
         }

         if (this.conf.outputFieldNames.size() == 0) {
            configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MLEAP.name(), "conf.outputFieldNames", Errors.MLEAP_02, new Object[0]));
            return configIssues;
         }

         StructType outputSchema = this.mLeapPipeline.outputSchema();
         List outputStructFieldList = this.leapFrameSupport.getFields(outputSchema);
         List outputFieldNamesCopy = new ArrayList(this.conf.outputFieldNames);
         outputFieldNamesCopy.removeAll((Collection)outputStructFieldList.stream().map(StructField::name).collect(Collectors.toList()));
         if (outputFieldNamesCopy.size() > 0) {
            configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MLEAP.name(), "conf.outputFieldNames", Errors.MLEAP_03, new Object[]{outputFieldNamesCopy}));
         }
      }

      return configIssues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      List records = new ArrayList();
      Iterator var10000 = batch.getRecords();
      Objects.requireNonNull(records);
      var10000.forEachRemaining(records::add);
      DefaultLeapFrame inputLeapFrame = this.convertRecordsToLeapFrame(records);

      DefaultLeapFrame outputLeapFrame;
      try {
         outputLeapFrame = (DefaultLeapFrame)this.mLeapPipeline.transform(inputLeapFrame).get();
      } catch (Exception var7) {
         LOG.error(Utils.format(Errors.MLEAP_05.getMessage(), new Object[]{var7.getMessage()}), var7);
         this.errorRecordHandler.onError(records, new StageException(Errors.MLEAP_05, new Object[]{var7.toString()}));
         return;
      }

      this.processTransformOutput(records, batchMaker, outputLeapFrame);
   }

   private DefaultLeapFrame convertRecordsToLeapFrame(List records) throws StageException {
      StructType inputSchema = this.mLeapPipeline.inputSchema();
      List structFieldList = this.leapFrameSupport.getFields(inputSchema);
      List mLeapRows = new ArrayList();
      List errorRecords = new ArrayList();
      Iterator var6 = records.iterator();

      while(var6.hasNext()) {
         Record record = (Record)var6.next();
         List rowValues = new ArrayList();
         boolean foundError = false;
         Iterator var10 = structFieldList.iterator();

         while(var10.hasNext()) {
            StructField structField = (StructField)var10.next();
            Field input = record.get((String)this.fieldNameMap.get(structField.name()));
            if (input != null) {
               rowValues.add(input.getValue());
            } else {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.MLEAP_04, new Object[]{this.fieldNameMap.get(structField.name()), record.getHeader().getSourceId()}));
               errorRecords.add(record);
               foundError = true;
            }
         }

         if (!foundError) {
            mLeapRows.add(this.leapFrameBuilder.createRowFromIterable(rowValues));
         }
      }

      records.removeAll(errorRecords);
      return this.leapFrameBuilder.createFrame(this.mLeapPipeline.inputSchema(), mLeapRows);
   }

   private void processTransformOutput(List records, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, DefaultLeapFrame outputFrame) throws StageException {
      List outputRows = this.leapFrameSupport.collect(outputFrame);
      StructType outputSchema = outputFrame.schema();
      List structFieldList = this.leapFrameSupport.getFields(outputSchema);
      Iterator var7 = records.iterator();

      while(var7.hasNext()) {
         Record record = (Record)var7.next();
         LinkedHashMap outputFieldMap = new LinkedHashMap();
         Row mLeapOutputRow = (Row)outputRows.get(0);

         try {
            int i = 0;

            for(Iterator var12 = structFieldList.iterator(); var12.hasNext(); ++i) {
               StructField structField = (StructField)var12.next();
               if (this.conf.outputFieldNames.contains(structField.name())) {
                  outputFieldMap.put(structField.name(), this.convertToField(mLeapOutputRow, i, structField));
               }
            }

            record.set(this.conf.outputField, Field.createListMap(outputFieldMap));
            batchMaker.addRecord(record);
         } catch (OnRecordErrorException var14) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, var14.getErrorCode(), var14.getParams()));
         }
      }

   }

   private Field convertToField(Row mLeapOutputRow, int index, StructField structField) throws OnRecordErrorException {
      switch (structField.dataType().simpleString()) {
         case "list":
            List listValue = mLeapOutputRow.getList(index);
            List fieldList = new ArrayList();
            int i = 0;
            Iterator var10 = listValue.iterator();

            while(var10.hasNext()) {
               Row list = (Row)var10.next();
               Field field = this.getBasicTypeField(list, i++, structField);
               fieldList.add(field);
            }

            return Field.create(fieldList);
         case "scalar":
            return this.getBasicTypeField(mLeapOutputRow, index, structField);
         default:
            throw new OnRecordErrorException(Errors.MLEAP_06, new Object[]{structField.name(), structType});
      }
   }

   private Field getBasicTypeField(Row mLeapOutputRow, int index, StructField structField) throws OnRecordErrorException {
      BasicType basicType = structField.dataType().base();
      switch (basicType.toString()) {
         case "byte":
            return Field.create(mLeapOutputRow.getByte(index));
         case "short":
            return Field.create(mLeapOutputRow.getShort(index));
         case "int":
            return Field.create(mLeapOutputRow.getInt(index));
         case "long":
            return Field.create(mLeapOutputRow.getLong(index));
         case "float":
            return Field.create(mLeapOutputRow.getFloat(index));
         case "double":
            return Field.create(mLeapOutputRow.getDouble(index));
         case "boolean":
            return Field.create(mLeapOutputRow.getBool(index));
         case "string":
            return Field.create(mLeapOutputRow.getString(index));
         case "byte_string":
            return Field.create(Type.BYTE_ARRAY, mLeapOutputRow.getByteString(index));
         default:
            throw new OnRecordErrorException(Errors.MLEAP_06, new Object[]{structField.name(), basicType.toString()});
      }
   }

   public void destroy() {
      super.destroy();
      if (this.mLeapPipeline != null) {
         this.mLeapPipeline.close();
      }

   }
}
