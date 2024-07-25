package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.events.Attribute;
import javax.xml.stream.events.XMLEvent;

public class BulkRecordCreator extends SobjectRecordCreator {
   private static final String RECORDS = "records";
   private static final String TYPE = "type";
   private static final QName XSI_TYPE = new QName("http://www.w3.org/2001/XMLSchema-instance", "type");
   private static final String S_OBJECT = "sObject";

   public BulkRecordCreator(Stage.Context context, ForceInputConfigBean conf, String sobjectType) {
      super(context, conf, sobjectType);
   }

   public Record createRecord(String sourceId, Object source) throws StageException {
      LinkedHashMap fields = (LinkedHashMap)source;
      Record record = this.context.createRecord(sourceId);
      record.set(Field.createListMap(fields));
      record.getHeader().setAttribute("salesforce.sobjectType", this.sobjectType);
      return record;
   }

   public LinkedHashMap getFields(XMLEventReader reader) throws StageException, XMLStreamException {
      LinkedHashMap map = new LinkedHashMap();
      String type = null;

      while(true) {
         while(true) {
            while(true) {
               while(reader.hasNext()) {
                  XMLEvent event = reader.nextEvent();
                  if (event.isStartElement()) {
                     if (!event.asStartElement().getName().getLocalPart().equals("type")) {
                        String fieldName = event.asStartElement().getName().getLocalPart();
                        Attribute attr = event.asStartElement().getAttributeByName(XSI_TYPE);
                        if (attr == null || !attr.getValue().equals("sObject")) {
                           event = reader.nextEvent();
                           String fieldValue = null;
                           switch (event.getEventType()) {
                              case 1:
                                 while(!event.isStartElement() || !event.asStartElement().getName().getLocalPart().equals("records")) {
                                    event = reader.nextEvent();
                                 }

                                 ArrayList recordList;
                                 for(recordList = new ArrayList(); event.isStartElement() && event.asStartElement().getName().getLocalPart().equals("records"); event = reader.nextEvent()) {
                                    recordList.add(Field.createListMap(this.getFields(reader)));
                                 }

                                 map.put(fieldName, Field.create(recordList));
                                 break;
                              case 3:
                              default:
                                 throw new StageException(Errors.FORCE_41, new Object[]{event.getEventType()});
                              case 4:
                                 fieldValue = event.asCharacters().getData();
                                 reader.nextEvent();
                              case 2:
                                 if (type == null) {
                                    throw new StageException(Errors.FORCE_38, new Object[0]);
                                 }

                                 com.sforce.soap.partner.Field sfdcField = ((SobjectRecordCreator.ObjectMetadata)this.metadataCache.get(type)).getFieldFromRelationship(fieldName);
                                 if (sfdcField != null) {
                                    if (map.get(fieldName) != null) {
                                       sfdcField = null;
                                    }
                                 } else {
                                    sfdcField = this.getFieldMetadata(type, fieldName);
                                 }

                                 if (sfdcField != null) {
                                    Field field = this.createField(fieldValue, sfdcField);
                                    if (this.conf.createSalesforceNsHeaders) {
                                       this.setHeadersOnField(field, this.getFieldMetadata(type, fieldName));
                                    }

                                    map.put(fieldName, field);
                                 }
                           }
                        } else {
                           map.put(fieldName, Field.createListMap(this.getFields(reader)));
                        }
                     } else {
                        event = reader.nextEvent();
                        type = event.asCharacters().getData().toLowerCase();
                        reader.nextEvent();
                     }
                  } else if (event.isEndElement()) {
                     return map;
                  }
               }

               throw new StageException(Errors.FORCE_39, new Object[0]);
            }
         }
      }
   }
}
