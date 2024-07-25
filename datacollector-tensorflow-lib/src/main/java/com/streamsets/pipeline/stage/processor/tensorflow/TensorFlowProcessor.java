package com.streamsets.pipeline.stage.processor.tensorflow;

import com.google.common.base.Strings;
import com.google.common.collect.Iterators;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.tensorflow.typesupport.TensorDataTypeSupport;
import com.streamsets.pipeline.stage.processor.tensorflow.typesupport.TensorTypeSupporter;
import java.io.File;
import java.nio.Buffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.commons.lang3.tuple.Pair;
import org.tensorflow.SavedModelBundle;
import org.tensorflow.Session;
import org.tensorflow.Tensor;
import org.tensorflow.TensorFlowException;

public final class TensorFlowProcessor extends SingleLaneProcessor {
   private final TensorFlowConfigBean conf;
   private SavedModelBundle savedModel;
   private Session session;
   private Map inputConfigMap = new LinkedHashMap();
   private ErrorRecordHandler errorRecordHandler;
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   TensorFlowProcessor(TensorFlowConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      String[] modelTags = new String[this.conf.modelTags.size()];
      modelTags = (String[])this.conf.modelTags.toArray(modelTags);
      if (Strings.isNullOrEmpty(this.conf.modelPath)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.TENSOR_FLOW.name(), "conf.modelPath", Errors.TENSOR_FLOW_01, new Object[0]));
         return issues;
      } else {
         try {
            File exportedModelDir = new File(this.conf.modelPath);
            if (!exportedModelDir.isAbsolute()) {
               exportedModelDir = (new File(((Processor.Context)this.getContext()).getResourcesDirectory(), this.conf.modelPath)).getAbsoluteFile();
            }

            this.savedModel = SavedModelBundle.load(exportedModelDir.getAbsolutePath(), modelTags);
         } catch (TensorFlowException var4) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.TENSOR_FLOW.name(), "conf.modelPath", Errors.TENSOR_FLOW_02, new Object[]{var4}));
            return issues;
         }

         this.session = this.savedModel.session();
         this.conf.inputConfigs.forEach((inputConfig) -> {
            Pair key = Pair.of(inputConfig.operation, inputConfig.index);
            this.inputConfigMap.put(key, inputConfig);
         });
         this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("conf.inputConfigs");
         this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
         this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
         return issues;
      }
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      if (this.conf.useEntireBatch) {
         this.processUseEntireBatch(batch, singleLaneBatchMaker);
      } else {
         this.processUseRecordByRecord(batch, singleLaneBatchMaker);
      }

   }

   private void processUseEntireBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Session.Runner runner = this.session.runner();
      Iterator batchRecords = batch.getRecords();
      if (batchRecords.hasNext()) {
         Map inputs = this.convertBatch(batch, this.conf.inputConfigs);

         Iterator it;
         try {
            it = inputs.entrySet().iterator();

            while(true) {
               if (!it.hasNext()) {
                  it = this.conf.outputConfigs.iterator();

                  while(it.hasNext()) {
                     TensorConfig outputConfig = (TensorConfig)it.next();
                     runner.fetch(outputConfig.operation, outputConfig.index);
                  }

                  List tensorOutput = runner.run();
                  LinkedHashMap outputTensorFieldMap = this.createOutputFieldValue(tensorOutput);
                  EventRecord eventRecord = TensorFlowEvents.TENSOR_FLOW_OUTPUT_CREATOR.create((Processor.Context)this.getContext()).create();
                  eventRecord.set(Field.createListMap(outputTensorFieldMap));
                  ((Processor.Context)this.getContext()).toEvent(eventRecord);
                  break;
               }

               Map.Entry inputMapEntry = (Map.Entry)it.next();
               runner.feed((String)((Pair)inputMapEntry.getKey()).getLeft(), (Integer)((Pair)inputMapEntry.getKey()).getRight(), (Tensor)inputMapEntry.getValue());
            }
         } finally {
            inputs.values().forEach(Tensor::close);
         }

         it = batch.getRecords();

         while(it.hasNext()) {
            singleLaneBatchMaker.addRecord((Record)it.next());
         }
      }

   }

   public void processUseRecordByRecord(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         this.setInputConfigFields(record);
         Session.Runner runner = this.session.runner();
         Map inputs = null;

         try {
            inputs = this.convertRecord(record, this.conf.inputConfigs);
         } catch (OnRecordErrorException var12) {
            this.errorRecordHandler.onError(var12);
            continue;
         }

         try {
            Iterator var7 = inputs.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry inputMapEntry = (Map.Entry)var7.next();
               runner.feed((String)((Pair)inputMapEntry.getKey()).getLeft(), (Integer)((Pair)inputMapEntry.getKey()).getRight(), (Tensor)inputMapEntry.getValue());
            }

            var7 = this.conf.outputConfigs.iterator();

            while(var7.hasNext()) {
               TensorConfig outputConfig = (TensorConfig)var7.next();
               runner.fetch(outputConfig.operation, outputConfig.index);
            }

            List tensorOutput = runner.run();
            LinkedHashMap outputTensorFieldMap = this.createOutputFieldValue(tensorOutput);
            record.set(this.conf.outputField, Field.create(outputTensorFieldMap));
            singleLaneBatchMaker.addRecord(record);
         } finally {
            inputs.values().forEach(Tensor::close);
         }
      }

   }

   private void setInputConfigFields(Record record) {
      Set fieldPaths = record.getEscapedFieldPaths();
      Iterator var3 = this.conf.inputConfigs.iterator();

      while(var3.hasNext()) {
         TensorInputConfig inputConfig = (TensorInputConfig)var3.next();
         List inputConfigFields = new ArrayList();
         Iterator var6 = inputConfig.fields.iterator();

         while(var6.hasNext()) {
            String f = (String)var6.next();
            List matchingFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(f, this.fieldPathEval, this.fieldPathVars, record, fieldPaths);
            inputConfigFields.addAll(matchingFieldPaths);
         }

         inputConfig.setResolvedFields(inputConfigFields);
      }

   }

   private void writeRecord(Record r, List fields, Buffer b, TensorDataTypeSupport dtSupport) throws OnRecordErrorException {
      Iterator var5 = fields.iterator();

      while(var5.hasNext()) {
         String fieldName = (String)var5.next();
         if (!r.has(fieldName)) {
            throw new OnRecordErrorException(r, Errors.TENSOR_FLOW_03, new Object[]{r.getHeader().getSourceId(), fieldName});
         }

         dtSupport.writeField(b, r.get(fieldName));
      }

   }

   private Map convertBatch(Batch batch, List inputConfigs) throws StageException {
      Map inputBuffer = new LinkedHashMap();
      int numberOfRecords = Iterators.size(batch.getRecords());
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record r = (Record)batchIterator.next();
         this.setInputConfigFields(r);
         Iterator var7 = inputConfigs.iterator();

         while(var7.hasNext()) {
            TensorInputConfig inputConfig = (TensorInputConfig)var7.next();
            Pair key = Pair.of(inputConfig.operation, inputConfig.index);
            long[] inputSize = this.conf.useEntireBatch ? new long[]{1L, (long)numberOfRecords, (long)inputConfig.getFields().size()} : new long[]{(long)numberOfRecords, (long)inputConfig.getFields().size()};
            TensorDataTypeSupport dtSupport = TensorTypeSupporter.INSTANCE.getTensorDataTypeSupport(inputConfig.tensorDataType);
            Buffer b = (Buffer)inputBuffer.computeIfAbsent(key, (k) -> {
               return dtSupport.allocateBuffer(inputSize);
            });

            try {
               this.writeRecord(r, inputConfig.getFields(), b, dtSupport);
            } catch (OnRecordErrorException var14) {
               this.errorRecordHandler.onError(var14);
            }
         }
      }

      return this.createInputTensor(inputBuffer, numberOfRecords);
   }

   private Map createInputTensor(Map inputBuffer, int numberOfRecords) {
      Map inputs = new LinkedHashMap();
      inputBuffer.forEach((k, v) -> {
         TensorInputConfig inputConfig = (TensorInputConfig)this.inputConfigMap.get(k);
         TensorDataTypeSupport dtSupport = TensorTypeSupporter.INSTANCE.getTensorDataTypeSupport(inputConfig.tensorDataType);
         long[] inputSize = this.conf.useEntireBatch ? new long[]{1L, (long)numberOfRecords, (long)inputConfig.getFields().size()} : new long[]{(long)numberOfRecords, (long)inputConfig.getFields().size()};
         v.flip();
         inputs.put(k, dtSupport.createTensor(inputSize, v));
      });
      return inputs;
   }

   private Map convertRecord(Record r, List inputConfigs) throws OnRecordErrorException {
      Map inputBuffer = new LinkedHashMap();
      int numberOfRecords = 1;
      Iterator var5 = inputConfigs.iterator();

      while(var5.hasNext()) {
         TensorInputConfig inputConfig = (TensorInputConfig)var5.next();
         Pair key = Pair.of(inputConfig.operation, inputConfig.index);
         long[] inputSize = this.conf.useEntireBatch ? new long[]{1L, (long)numberOfRecords, (long)inputConfig.getFields().size()} : new long[]{(long)numberOfRecords, (long)inputConfig.getFields().size()};
         TensorDataTypeSupport dtSupport = TensorTypeSupporter.INSTANCE.getTensorDataTypeSupport(inputConfig.tensorDataType);
         Buffer b = (Buffer)inputBuffer.computeIfAbsent(key, (k) -> {
            return dtSupport.allocateBuffer(inputSize);
         });
         this.writeRecord(r, inputConfig.getFields(), b, dtSupport);
      }

      return this.createInputTensor(inputBuffer, numberOfRecords);
   }

   private LinkedHashMap createOutputFieldValue(List tensorOutput) {
      LinkedHashMap outputTensorFieldMap = new LinkedHashMap();
      AtomicInteger tensorIncrementor = new AtomicInteger(0);
      this.conf.outputConfigs.forEach((outputConfig) -> {
         Tensor t = (Tensor)tensorOutput.get(tensorIncrementor.getAndIncrement());

         try {
            TensorDataTypeSupport dtSupport = TensorTypeSupporter.INSTANCE.getTensorDataTypeSupport(t.dataType());
            Field field = dtSupport.createFieldFromTensor(t);
            outputTensorFieldMap.put(outputConfig.operation + "_" + outputConfig.index, field);
         } catch (Throwable var8) {
            if (t != null) {
               try {
                  t.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (t != null) {
            t.close();
         }

      });
      return outputTensorFieldMap;
   }

   public void destroy() {
      if (this.savedModel != null) {
         this.savedModel.close();
      }

   }
}
