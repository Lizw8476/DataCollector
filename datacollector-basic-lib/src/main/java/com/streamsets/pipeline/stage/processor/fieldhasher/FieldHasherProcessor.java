package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.hash.HashFunction;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.lib.hashing.HashingUtil;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import com.streamsets.pipeline.lib.util.FieldRegexUtil;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class FieldHasherProcessor extends SingleLaneRecordProcessor {
   private final HasherConfig hasherConfig;
   private final OnStagePreConditionFailure onStagePreConditionFailure;
   private static final Joiner JOINER = Joiner.on(".");
   public static final Set UNSUPPORTED_FIELD_TYPES;
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   public FieldHasherProcessor(HasherConfig hasherConfig, OnStagePreConditionFailure onStagePreConditionFailure) {
      this.hasherConfig = hasherConfig;
      this.onStagePreConditionFailure = onStagePreConditionFailure;
   }

   private void validateTargetFieldHeaderAttribute(String targetFieldOrHeaderAttr, String group, String configPrefix, String configName, List configIssues) {
      if (!targetFieldOrHeaderAttr.isEmpty() && FieldRegexUtil.hasWildCards(targetFieldOrHeaderAttr)) {
         configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(group, JOINER.join(configPrefix, configName, new Object[0]), Errors.HASH_02, new Object[]{configName}));
      }

   }

   private void validateTarget(String targetField, String headerAttribute, String group, String configPrefix, List configIssues) {
      if (targetField.isEmpty() && headerAttribute.isEmpty()) {
         configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(group, configPrefix, Errors.HASH_03, new Object[0]));
      }

      this.validateTargetFieldHeaderAttribute(targetField, group, configPrefix, "targetField", configIssues);
      this.validateTargetFieldHeaderAttribute(headerAttribute, group, configPrefix, "headerAttribute", configIssues);
   }

   protected List init() {
      List configIssues = super.init();
      if (!this.hasherConfig.recordHasherConfig.hashEntireRecord && this.hasherConfig.inPlaceFieldHasherConfigs.isEmpty() && this.hasherConfig.targetFieldHasherConfigs.isEmpty()) {
         configIssues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.FIELD_HASHING.name(), "hasherConfig.targetFieldHasherConfigs", Errors.HASH_04, new Object[0]));
      }

      if (this.hasherConfig.recordHasherConfig.hashEntireRecord) {
         this.validateTarget(this.hasherConfig.recordHasherConfig.targetField, this.hasherConfig.recordHasherConfig.headerAttribute, Groups.RECORD_HASHING.name(), "hasherConfig.recordHasherConfig", configIssues);
      }

      List targetFieldHasherConfigs = this.hasherConfig.targetFieldHasherConfigs;
      Iterator var3 = targetFieldHasherConfigs.iterator();

      while(var3.hasNext()) {
         TargetFieldHasherConfig targetFieldHasherConfig = (TargetFieldHasherConfig)var3.next();
         this.validateTarget(targetFieldHasherConfig.targetField, targetFieldHasherConfig.headerAttribute, Groups.FIELD_HASHING.name(), "hasherConfig.targetFieldHasherConfigs", configIssues);
      }

      this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("sourceFieldsToHash");
      this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
      return configIssues;
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set fieldsDontExist = new HashSet();
      Set fieldsWithListOrMapType = new HashSet();
      Set fieldsWithNull = new HashSet();
      List inPlaceFieldHasherConfigs = this.hasherConfig.inPlaceFieldHasherConfigs;
      this.processFieldHasherConfigs(record, fieldsDontExist, fieldsWithListOrMapType, fieldsWithNull, inPlaceFieldHasherConfigs);
      this.processFieldHasherConfigs(record, fieldsDontExist, fieldsWithListOrMapType, fieldsWithNull, Collections.unmodifiableList(this.hasherConfig.targetFieldHasherConfigs));
      RecordHasherConfig recordHasherConfig = this.hasherConfig.recordHasherConfig;
      if (recordHasherConfig.hashEntireRecord) {
         Set validFieldsToHashForThisConfig = this.validateAndExtractFieldsToHash(record, new HashSet(), new HashSet(), new HashSet(), record.getEscapedFieldPaths());
         this.handleHashingForTarget(record, recordHasherConfig.hashType, validFieldsToHashForThisConfig, fieldsDontExist, recordHasherConfig.targetField, recordHasherConfig.headerAttribute, recordHasherConfig.includeRecordHeaderForHashing, this.hasherConfig.recordHasherConfig.useSeparator, this.hasherConfig.separatorCharacter);
      }

      if (this.onStagePreConditionFailure != OnStagePreConditionFailure.TO_ERROR || fieldsDontExist.isEmpty() && fieldsWithListOrMapType.isEmpty() && fieldsWithNull.isEmpty()) {
         batchMaker.addRecord(record);
      } else {
         throw new OnRecordErrorException(Errors.HASH_01, new Object[]{record.getHeader().getSourceId(), Joiner.on(", ").join(fieldsDontExist), Joiner.on(", ").join(fieldsWithNull), Joiner.on(", ").join(fieldsWithListOrMapType)});
      }
   }

   private Set validateAndExtractFieldsToHash(Record record, Set fieldsDontExist, Set fieldsWithListOrMapType, Set fieldsWithNull, Collection matchingFieldsPath) {
      Set validFieldsToHashForThisConfig = new HashSet();
      Iterator var7 = matchingFieldsPath.iterator();

      while(var7.hasNext()) {
         String matchingFieldPath = (String)var7.next();
         if (record.has(matchingFieldPath)) {
            Field field = record.get(matchingFieldPath);
            if (UNSUPPORTED_FIELD_TYPES.contains(field.getType())) {
               fieldsWithListOrMapType.add(matchingFieldPath);
            } else if (field.getValue() == null) {
               fieldsWithNull.add(matchingFieldPath);
            } else {
               validFieldsToHashForThisConfig.add(matchingFieldPath);
            }
         } else {
            fieldsDontExist.add(matchingFieldPath);
         }
      }

      return validFieldsToHashForThisConfig;
   }

   private void processFieldHasherConfigs(Record record, Set fieldsDontExist, Set fieldsWithListOrMapType, Set fieldsWithNull, List fieldHasherConfigs) throws StageException {
      Iterator var6 = fieldHasherConfigs.iterator();

      while(var6.hasNext()) {
         FieldHasherConfig fieldHasherConfig = (FieldHasherConfig)var6.next();
         Set matchingFieldsForTheConfig = new HashSet();
         Iterator var9 = fieldHasherConfig.sourceFieldsToHash.iterator();

         while(var9.hasNext()) {
            String fieldToHash = (String)var9.next();
            List matchingFieldsPath = FieldPathExpressionUtil.evaluateMatchingFieldPaths(fieldToHash, this.fieldPathEval, this.fieldPathVars, record, record.getEscapedFieldPaths());
            matchingFieldsForTheConfig.addAll(matchingFieldsPath);
         }

         Set validFieldsToHashForThisConfig = this.validateAndExtractFieldsToHash(record, fieldsDontExist, fieldsWithListOrMapType, fieldsWithNull, matchingFieldsForTheConfig);
         this.performHashingForFields(record, fieldHasherConfig, validFieldsToHashForThisConfig, fieldsDontExist);
      }

   }

   private void performHashingForFields(Record record, FieldHasherConfig fieldHasherConfig, Set fieldsToHashForThisConfig, Set fieldsDontExist) throws StageException {
      if (fieldHasherConfig instanceof TargetFieldHasherConfig) {
         TargetFieldHasherConfig targetFieldHasherConfig = (TargetFieldHasherConfig)fieldHasherConfig;
         this.handleHashingForTarget(record, fieldHasherConfig.hashType, fieldsToHashForThisConfig, fieldsDontExist, targetFieldHasherConfig.targetField, targetFieldHasherConfig.headerAttribute, false, this.hasherConfig.useSeparator, this.hasherConfig.separatorCharacter);
      } else {
         Iterator var9 = fieldsToHashForThisConfig.iterator();

         while(var9.hasNext()) {
            String fieldToHashForThisConfig = (String)var9.next();
            String hashVal = this.generateHash(record, fieldHasherConfig.hashType, ImmutableList.of(fieldToHashForThisConfig), false, this.hasherConfig.useSeparator, this.hasherConfig.separatorCharacter);
            Field newField = Field.create(hashVal);
            record.set(fieldToHashForThisConfig, newField);
         }
      }

   }

   private void handleHashingForTarget(Record record, HashType hashType, Set fieldsToHashForThisConfig, Set fieldsDontExist, String targetField, String headerAttribute, boolean includeRecordHeader, boolean useSeparator, char separator) throws StageException {
      if (!fieldsToHashForThisConfig.isEmpty()) {
         String hashVal = this.generateHash(record, hashType, fieldsToHashForThisConfig, includeRecordHeader, useSeparator, separator);
         if (!targetField.isEmpty()) {
            Field newField = Field.create(hashVal);
            if (record.has(targetField)) {
               record.set(targetField, newField);
            } else {
               try {
                  record.set(targetField, newField);
               } catch (IllegalArgumentException var13) {
                  throw new OnRecordErrorException(Errors.HASH_05, new Object[]{newField.getType().name(), var13});
               }

               if (!record.has(targetField)) {
                  fieldsDontExist.add(targetField);
               }
            }
         }

         if (!headerAttribute.isEmpty()) {
            record.getHeader().setAttribute(headerAttribute, hashVal);
         }

      }
   }

   private String generateHash(Record record, HashType hashType, Collection fieldsToHash, boolean includeRecordHeader, boolean useSeparator, char separator) throws StageException {
      try {
         HashFunction hasher = HashingUtil.getHasher(hashType.getHashType());
         HashingUtil.RecordFunnel recordFunnel = HashingUtil.getRecordFunnel(fieldsToHash, includeRecordHeader, useSeparator, separator);
         return hasher.hashObject(record, recordFunnel).toString();
      } catch (IllegalArgumentException var9) {
         throw new OnRecordErrorException(Errors.HASH_00, new Object[]{hashType.getDigest(), var9.toString(), var9});
      }
   }

   static {
      UNSUPPORTED_FIELD_TYPES = ImmutableSet.of(Type.MAP, Type.LIST, Type.LIST_MAP);
   }
}
