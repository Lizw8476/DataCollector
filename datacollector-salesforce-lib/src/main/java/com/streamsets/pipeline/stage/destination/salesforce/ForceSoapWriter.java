package com.streamsets.pipeline.stage.destination.salesforce;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import com.sforce.soap.partner.DeleteResult;
import com.sforce.soap.partner.DescribeSObjectResult;
import com.sforce.soap.partner.Error;
import com.sforce.soap.partner.Field;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.soap.partner.SaveResult;
import com.sforce.soap.partner.UndeleteResult;
import com.sforce.soap.partner.UpsertResult;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.ConnectionException;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.regex.Pattern;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceSoapWriter extends ForceWriter {
   private static final int MAX_RECORDS_CREATE = 200;
   private static final Logger LOG = LoggerFactory.getLogger(ForceSoapWriter.class);
   private static final String POLYMORPHIC_REFERENCE_SYNTAX = "^[a-zA-Z_]\\w*:[a-zA-Z_]\\w*\\.[a-zA-Z_]\\w*$";
   private static final Pattern POLYMORPHIC_REFERENCE_PATTERN = Pattern.compile("^[a-zA-Z_]\\w*:[a-zA-Z_]\\w*\\.[a-zA-Z_]\\w*$");
   private DescribeSObjectResult describeResult = null;
   private Map relationshipMap = new HashMap();

   public ForceSoapWriter(PartnerConnection partnerConnection, String sObject, Map customMappings) throws ConnectionException {
      super(partnerConnection, sObject, customMappings);
   }

   private String getTypeForRelationship(String fieldName) throws StageException {
      this.getRelationshipNames();
      if (this.relationshipMap.containsKey(fieldName)) {
         return ((Field)this.relationshipMap.get(fieldName)).getReferenceTo()[0];
      } else {
         throw new StageException(Errors.FORCE_43, new Object[]{fieldName});
      }
   }

   private String getIdFieldForRelationship(String fieldName) throws StageException {
      this.getRelationshipNames();
      if (this.relationshipMap.containsKey(fieldName)) {
         return ((Field)this.relationshipMap.get(fieldName)).getName();
      } else {
         throw new StageException(Errors.FORCE_44, new Object[]{fieldName});
      }
   }

   private void getRelationshipNames() {
      if (this.describeResult == null) {
         try {
            this.describeResult = this.partnerConnection.describeSObject(this.sObject);
         } catch (ConnectionException var6) {
            throw new StageException(Errors.FORCE_08, new Object[]{ForceUtils.getExceptionCode(var6), var6});
         }

         Field[] var1 = this.describeResult.getFields();
         int var2 = var1.length;

         for(int var3 = 0; var3 < var2; ++var3) {
            Field field = var1[var3];
            String relName = field.getRelationshipName();
            if (relName != null) {
               this.relationshipMap.put(relName, field);
            }
         }
      }

   }

   private String[] sObjectsToIds(SObject[] sobjects) {
      String[] ids = new String[sobjects.length];

      for(int i = 0; i < sobjects.length; ++i) {
         ids[i] = sobjects[i].getId();
      }

      return ids;
   }

   private void handleErrorRecord(SObject sobject, Error[] errors, Map recordMap, List errorRecords) {
      Record record = (Record)recordMap.get(sobject);
      StringBuilder errorString = new StringBuilder();
      Error[] var7 = errors;
      int var8 = errors.length;

      for(int var9 = 0; var9 < var8; ++var9) {
         Error error = var7[var9];
         if (errorString.length() > 0) {
            errorString.append("\n");
         }

         errorString.append(error.getMessage());
      }

      errorRecords.add(new OnRecordErrorException(record, Errors.FORCE_11, new Object[]{record.getHeader().getSourceId(), errorString.toString()}));
   }

   private void create(SObject[] recordArray, Map recordMap, List errorRecords) throws ConnectionException {
      LOG.info("Writing {} records to Salesforce", recordArray.length);
      SaveResult[] saveResults = this.partnerConnection.create(recordArray);
      LOG.info("{} records written to Salesforce", saveResults.length);

      for(int i = 0; i < saveResults.length; ++i) {
         if (!saveResults[i].isSuccess()) {
            this.handleErrorRecord(recordArray[i], saveResults[i].getErrors(), recordMap, errorRecords);
         }
      }

   }

   private void update(SObject[] recordArray, Map recordMap, List errorRecords) throws ConnectionException {
      LOG.info("Updating {} records in Salesforce", recordArray.length);
      SaveResult[] saveResults = this.partnerConnection.update(recordArray);
      LOG.info("{} records updated in Salesforce", saveResults.length);

      for(int i = 0; i < saveResults.length; ++i) {
         if (!saveResults[i].isSuccess()) {
            this.handleErrorRecord(recordArray[i], saveResults[i].getErrors(), recordMap, errorRecords);
         }
      }

   }

   private void upsert(ForceTarget target, SObject[] recordArray, Map recordMap, List errorRecords) throws ConnectionException {
      Multimap partitions = ArrayListMultimap.create();
      SObject[] var6 = recordArray;
      int var7 = recordArray.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         SObject sobject = var6[var8];
         Record record = (Record)recordMap.get(sobject);
         RecordEL.setRecordInContext(target.externalIdFieldVars, record);

         try {
            String partitionName = (String)target.externalIdFieldEval.eval(target.externalIdFieldVars, target.conf.externalIdField, String.class);
            LOG.debug("Expression '{}' is evaluated to '{}' : ", target.conf.externalIdField, partitionName);
            partitions.put(partitionName, sobject);
         } catch (ELEvalException var12) {
            LOG.error("Failed to evaluate expression '{}' : {}", new Object[]{target.conf.externalIdField, var12.toString(), var12});
            errorRecords.add(new OnRecordErrorException(record, var12.getErrorCode(), var12.getParams()));
         }
      }

      Iterator var13 = partitions.keySet().iterator();

      while(var13.hasNext()) {
         String externalIdField = (String)var13.next();
         Collection sobjects = partitions.get(externalIdField);
         SObject[] recordsPerExternalId = (SObject[])sobjects.toArray(new SObject[0]);
         LOG.info("Upserting {} records in Salesforce", recordsPerExternalId.length);
         UpsertResult[] upsertResults = this.partnerConnection.upsert(externalIdField, recordsPerExternalId);
         LOG.info("{} records upserted in Salesforce", upsertResults.length);

         for(int i = 0; i < upsertResults.length; ++i) {
            if (!upsertResults[i].isSuccess()) {
               this.handleErrorRecord(recordArray[i], upsertResults[i].getErrors(), recordMap, errorRecords);
            }
         }
      }

   }

   private void delete(SObject[] recordArray, Map recordMap, List errorRecords) throws ConnectionException {
      LOG.info("Deleting {} records in Salesforce", recordArray.length);
      DeleteResult[] deleteResults = this.partnerConnection.delete(this.sObjectsToIds(recordArray));
      LOG.info("{} records deleted from Salesforce", deleteResults.length);

      for(int i = 0; i < deleteResults.length; ++i) {
         if (!deleteResults[i].isSuccess()) {
            this.handleErrorRecord(recordArray[i], deleteResults[i].getErrors(), recordMap, errorRecords);
         }
      }

   }

   private void undelete(SObject[] recordArray, Map recordMap, List errorRecords) throws ConnectionException {
      LOG.info("Undeleting {} records in Salesforce", recordArray.length);
      UndeleteResult[] undeleteResults = this.partnerConnection.undelete(this.sObjectsToIds(recordArray));
      LOG.info("{} records undeleted in Salesforce", undeleteResults.length);

      for(int i = 0; i < undeleteResults.length; ++i) {
         if (!undeleteResults[i].isSuccess()) {
            this.handleErrorRecord(recordArray[i], undeleteResults[i].getErrors(), recordMap, errorRecords);
         }
      }

   }

   public List writeBatch(String sObjectName, Collection records, ForceTarget target) throws StageException {
      Iterator batchIterator = records.iterator();
      List errorRecords = new LinkedList();

      while(batchIterator.hasNext()) {
         Map sRecordsByOp = new HashMap();
         Map recordMap = new HashMap();
         boolean done = false;

         List sRecords;
         while(batchIterator.hasNext() && !done) {
            Record record = (Record)batchIterator.next();
            int opCode = ForceUtils.getOperationFromRecord(record, target.conf.defaultOperation, target.conf.unsupportedAction, errorRecords);
            if (opCode > 0) {
               sRecords = (List)sRecordsByOp.computeIfAbsent(opCode, (k) -> {
                  return new ArrayList();
               });
               SObject so = this.writeRecord(sObjectName, record, opCode);
               sRecords.add(so);
               recordMap.put(so, record);
               done = sRecords.size() == 200;
            }
         }

         Iterator var15 = sRecordsByOp.entrySet().iterator();

         while(var15.hasNext()) {
            Map.Entry entry = (Map.Entry)var15.next();
            sRecords = (List)entry.getValue();
            SObject[] recordArray = (SObject[])sRecords.toArray(new SObject[0]);

            try {
               switch ((Integer)entry.getKey()) {
                  case 1:
                     this.create(recordArray, recordMap, errorRecords);
                     break;
                  case 2:
                     this.delete(recordArray, recordMap, errorRecords);
                     break;
                  case 3:
                     this.update(recordArray, recordMap, errorRecords);
                     break;
                  case 4:
                     this.upsert(target, recordArray, recordMap, errorRecords);
                  case 5:
                  default:
                     break;
                  case 6:
                     this.undelete(recordArray, recordMap, errorRecords);
               }
            } catch (ConnectionException var14) {
               throw new StageException(Errors.FORCE_59, new Object[]{ForceUtils.getExceptionCode(var14), ForceUtils.getExceptionMessage(var14), var14});
            }
         }
      }

      return errorRecords;
   }

   private @NotNull SObject writeRecord(String sObjectName, Record record, int opCode) {
      SObject so = new SObject();
      so.setType(sObjectName);
      SortedSet columnsPresent = Sets.newTreeSet(this.fieldMappings.keySet());
      List fieldsToNull = new ArrayList();
      Iterator var7 = this.fieldMappings.entrySet().iterator();

      while(true) {
         while(var7.hasNext()) {
            Map.Entry mapping = (Map.Entry)var7.next();
            String sFieldName = (String)mapping.getKey();
            String fieldPath = (String)mapping.getValue();
            if (!record.has(fieldPath)) {
               columnsPresent.remove(sFieldName);
            } else {
               com.streamsets.pipeline.api.Field field = record.get(fieldPath);
               Object value = field.getValue();
               if (this.fieldIsEmpty(value) && (opCode == 3 || opCode == 4)) {
                  if (sFieldName.contains(".")) {
                     String[] parts = this.splitFieldName(sFieldName);
                     sFieldName = this.getIdFieldForRelationship(parts[0]);
                  }

                  fieldsToNull.add(sFieldName);
               } else {
                  String parentType = null;
                  String[] parts;
                  if (POLYMORPHIC_REFERENCE_PATTERN.matcher(sFieldName).matches()) {
                     parts = sFieldName.split(":");
                     parentType = parts[0];
                     sFieldName = parts[1];
                  }

                  if (sFieldName.contains(".")) {
                     parts = this.splitFieldName(sFieldName);
                     SObject parent = new SObject();
                     parent.setType(parentType != null ? parentType : this.getTypeForRelationship(parts[0]));
                     parent.setField(parts[1], value);
                     so.setField(parts[0], parent);
                  } else {
                     com.streamsets.pipeline.api.Field.Type type = field.getType();
                     if ((type == Type.TIME || type == Type.DATETIME) && value != null) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTime((Date)value);
                        value = cal;
                     }

                     so.setField(sFieldName, value);
                  }
               }
            }
         }

         if (fieldsToNull.size() > 0) {
            so.setFieldsToNull((String[])fieldsToNull.toArray(new String[0]));
         }

         return so;
      }
   }

   private String[] splitFieldName(String sFieldName) throws StageException {
      String[] parts = sFieldName.split("\\.");
      if (parts.length > 2) {
         throw new StageException(Errors.FORCE_42, new Object[]{sFieldName});
      } else {
         return parts;
      }
   }

   private boolean fieldIsEmpty(Object value) {
      return value == null || value instanceof String && ((String)value).isEmpty();
   }
}
