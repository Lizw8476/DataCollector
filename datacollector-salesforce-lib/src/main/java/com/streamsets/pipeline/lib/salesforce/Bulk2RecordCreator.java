package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2RecordCreator extends SobjectRecordCreator {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2RecordCreator.class);

   public Bulk2RecordCreator(Stage.Context context, ForceInputConfigBean conf, String sobjectType) {
      super(context, conf, sobjectType);
   }

   public Record createRecord(String sourceId, Object source) {
      Record record = this.context.createRecord(sourceId);
      record.set(Field.createListMap((LinkedHashMap)source));
      record.getHeader().setAttribute("salesforce.sobjectType", this.sobjectType);
      return record;
   }

   private DataType getDataType(Map columnsToTypes, String key) {
      DataType dataType = columnsToTypes != null ? (DataType)columnsToTypes.get(key.toLowerCase()) : DataType.USE_SALESFORCE_TYPE;
      if (dataType == null) {
         dataType = DataType.USE_SALESFORCE_TYPE;
      }

      return dataType;
   }

   private String getRelationshipReferencedType(String parentType, String relationship) {
      com.sforce.soap.partner.Field sfdcField = ((SobjectRecordCreator.ObjectMetadata)this.metadataCache.get(parentType.toLowerCase())).getFieldFromRelationship(relationship);
      String[] references = sfdcField.getReferenceTo();
      if (references.length == 0) {
         throw new StageException(Errors.FORCE_67, new Object[]{relationship, parentType});
      } else if (references.length > 1) {
         throw new StageException(Errors.FORCE_68, new Object[]{relationship, parentType});
      } else {
         return references[0];
      }
   }

   private void addFieldMapEntry(Map map, String key, String val, String objectType, Map columnsToTypes) {
      String[] types = key.split("\\.");
      if (types.length > 1) {
         String queryType = types[0];
         String referencedType = this.getRelationshipReferencedType(objectType, queryType);
         LinkedHashMap nestedTypeFields = new LinkedHashMap();
         if (map.containsKey(queryType)) {
            nestedTypeFields = ((Field)map.get(queryType)).getValueAsListMap();
         }

         this.addFieldMapEntry(nestedTypeFields, String.join(".", (CharSequence[])Arrays.copyOfRange(types, 1, types.length)), val, referencedType, columnsToTypes);
         map.put(queryType, Field.createListMap(nestedTypeFields));
      } else {
         com.sforce.soap.partner.Field sfdcField = this.getFieldMetadata(objectType, key);
         Field field = this.createField((SoapRecordCreator.XmlType)null, val, this.getDataType(columnsToTypes, key), sfdcField);
         if (this.conf.createSalesforceNsHeaders) {
            this.setHeadersOnField(field, sfdcField);
         }

         map.put(key, field);
      }

   }

   public Map addFields(Map stringFields, Map columnsToTypes) {
      Map map = new LinkedHashMap();
      Iterator var6 = stringFields.entrySet().iterator();

      while(true) {
         while(var6.hasNext()) {
            Map.Entry entry = (Map.Entry)var6.next();
            String key = (String)entry.getKey();
            String val = (String)entry.getValue();
            if ("Id".equalsIgnoreCase(key) && null == val) {
               LOG.debug("Null Id in record. It wasn't included in the query");
            } else {
               this.addFieldMapEntry(map, key, val, this.sobjectType, columnsToTypes);
            }
         }

         return map;
      }
   }
}
