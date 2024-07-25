package com.streamsets.pipeline.lib.salesforce;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.bind.XmlObject;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SoapRecordCreator extends SobjectRecordCreator {
   private static final String AGGREGATE_RESULT = "aggregateresult";
   private static final String QUERY_RESULT = "QueryResult";
   private static final String RECORDS = "records";

   public SoapRecordCreator(Stage.Context context, ForceInputConfigBean conf, String sobjectType) {
      super(context, conf, sobjectType);
   }

   public Record createRecord(String sourceId, Object source) throws StageException {
      SObject record = (SObject)source;
      Record rec = this.context.createRecord(sourceId);
      rec.set(Field.createListMap(this.addFields(record, null)));
      rec.getHeader().setAttribute("salesforce.sobjectType", this.sobjectType);
      return rec;
   }

   public LinkedHashMap addFields(XmlObject parent, Map columnsToTypes) throws StageException {
      LinkedHashMap map = new LinkedHashMap();
      Iterator iter = parent.getChildren();
      String type = null;

      while(true) {
         while(iter.hasNext()) {
            XmlObject obj = (XmlObject)iter.next();
            String key = obj.getName().getLocalPart();
            if ("type".equals(key)) {
               type = obj.getValue().toString().toLowerCase();
            } else if (!obj.hasChildren()) {
               Object val = obj.getValue();
               if (!"Id".equalsIgnoreCase(key) || null != val) {
                  if (type == null) {
                     throw new StageException(Errors.FORCE_04, new Object[]{"No type information for " + obj.getName().getLocalPart() + ". Specify component fields of compound fields, e.g. Location__Latitude__s or BillingStreet"});
                  }

                  DataType dataType = columnsToTypes != null ? (DataType)columnsToTypes.get(key.toLowerCase()) : DataType.USE_SALESFORCE_TYPE;
                  if (dataType == null) {
                     dataType = DataType.USE_SALESFORCE_TYPE;
                  }

                  XmlType xmlType = obj.getXmlType() != null ? SoapRecordCreator.XmlType.fromString(obj.getXmlType().getLocalPart()) : null;
                  Field field;
                  if ("aggregateresult".equals(type)) {
                     field = this.getField(xmlType, val, dataType);
                  } else {
                     com.sforce.soap.partner.Field sfdcField = this.getFieldMetadata(type, key);
                     if (sfdcField == null) {
                        field = Field.createListMap(new LinkedHashMap());
                     } else {
                        field = this.createField(xmlType, val, dataType, sfdcField);
                     }

                     if (this.conf.createSalesforceNsHeaders) {
                        this.setHeadersOnField(field, sfdcField);
                     }
                  }

                  map.put(key, field);
               }
            } else if (!"QueryResult".equals(obj.getXmlType().getLocalPart())) {
               map.put(key, Field.createListMap(this.addFields(obj, columnsToTypes)));
            } else {
               Iterator records = obj.getChildren("records");
               List recordList = new ArrayList();

               while(records.hasNext()) {
                  XmlObject record = (XmlObject)records.next();
                  recordList.add(Field.createListMap(this.addFields(record, columnsToTypes)));
               }

               map.put(key, Field.create(recordList));
            }
         }

         return map;
      }
   }

   static enum XmlType {
      DATE_TIME("dateTime", Type.DATETIME),
      DATE("date", Type.DATE),
      INT("int", Type.INTEGER),
      DOUBLE("double", Type.DOUBLE);

      private final String xmlType;
      private final Field.Type fieldType;
      private static ImmutableMap reverseLookup = Maps.uniqueIndex(Arrays.asList(values()), XmlType::getXmlType);

      private XmlType(String xmlType, Field.Type fieldType) {
         this.xmlType = xmlType;
         this.fieldType = fieldType;
      }

      public String getXmlType() {
         return this.xmlType;
      }

      public Field.Type getFieldType() {
         return this.fieldType;
      }

      public static XmlType fromString(String xmlType) {
         return (XmlType)reverseLookup.get(xmlType);
      }

      // $FF: synthetic method
      private static XmlType[] $values() {
         return new XmlType[]{DATE_TIME, DATE, INT, DOUBLE};
      }
   }
}
