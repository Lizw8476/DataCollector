package com.streamsets.pipeline.stage.processor.xmlflattener;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.util.CommonError;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.Text;

public class XMLFlatteningProcessor extends SingleLaneRecordProcessor {
   private final String fieldPath;
   private final String recordDelimiter;
   private final boolean ignoreAttrs;
   private final boolean ignoreNamespace;
   private final String fieldDelimiter;
   private final String outputField;
   private final String attrDelimiter;
   private final boolean keepExistingFields;
   private final boolean newFieldsOverwrite;
   private final DocumentBuilderFactory factory;
   private ErrorRecordHandler errorRecordHandler;
   private int flattenerPerRecordCount = 0;

   public XMLFlatteningProcessor(String fieldPath, boolean keepExistingFields, boolean newFieldsOverwrite, String outputField, String recordDelimiter, String fieldDelimiter, String attrDelimiter, boolean ignoreAttrs, boolean ignoreNamespace) {
      this.fieldPath = fieldPath;
      this.keepExistingFields = keepExistingFields;
      this.newFieldsOverwrite = newFieldsOverwrite;
      this.outputField = outputField;
      this.recordDelimiter = recordDelimiter;
      this.fieldDelimiter = fieldDelimiter;
      this.attrDelimiter = attrDelimiter;
      this.ignoreAttrs = ignoreAttrs;
      this.ignoreNamespace = ignoreNamespace;
      this.factory = DocumentBuilderFactory.newInstance();
      this.factory.setNamespaceAware(true);
   }

   protected List init() {
      super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      List issues = new ArrayList();
      String invalidCharsRegex = ".*[\\]\\[\\'\\\"\\/]+.*";
      if (this.fieldDelimiter.matches(invalidCharsRegex)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.XML.name(), "fieldDelimiter", Errors.XMLF_02, new Object[]{this.fieldDelimiter}));
      }

      if (this.attrDelimiter.matches(invalidCharsRegex)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.XML.name(), "attrDelimiter", Errors.XMLF_01, new Object[]{this.attrDelimiter}));
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         this.process((Record)records.next(), singleLaneBatchMaker);
      }

   }

   public void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      if (this.keepExistingFields && !record.get().getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         String errorValue;
         if (record.get().getType() == Type.LIST) {
            errorValue = record.get().getValueAsList().toString();
         } else {
            errorValue = record.get().toString();
         }

         throw new OnRecordErrorException(CommonError.CMN_0100, new Object[]{record.get().getType().toString(), errorValue, record.toString()});
      } else {
         Field original = record.get(this.fieldPath);
         String xmlData = null;
         if (original != null) {
            try {
               if (original.getType() != Type.STRING) {
                  throw new OnRecordErrorException(CommonError.CMN_0100, new Object[]{original.getType().toString(), original.getValue().toString(), record.toString()});
               }

               xmlData = record.get(this.fieldPath).getValueAsString().trim();
               Document doc = this.factory.newDocumentBuilder().parse(new ByteArrayInputStream(xmlData.getBytes()));
               doc.getDocumentElement().normalize();
               Element root = doc.getDocumentElement();
               boolean currentlyInRecord = false;
               Record newR = null;
               String prefix = null;
               List results = new LinkedList();
               if (this.recordDelimiter == null || this.recordDelimiter.isEmpty() || root.getNodeName().equals(this.recordDelimiter)) {
                  currentlyInRecord = true;
                  ++this.flattenerPerRecordCount;
                  if (this.keepExistingFields) {
                     newR = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(this.flattenerPerRecordCount));
                  } else {
                     newR = ((Processor.Context)this.getContext()).createRecord(record, String.valueOf(this.flattenerPerRecordCount));
                     newR.set(Field.create(new HashMap()));
                  }

                  this.ensureOutputFieldExists(newR);
                  prefix = root.getTagName();
                  this.addAttrs(newR, root, prefix);
                  results.add(newR);
               }

               this.processXML(newR, currentlyInRecord, new XMLNode(root, prefix), results, record);
               Iterator var11 = results.iterator();

               while(var11.hasNext()) {
                  Record result = (Record)var11.next();
                  singleLaneBatchMaker.addRecord(result);
               }
            } catch (OnRecordErrorException var17) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, var17.getErrorCode(), var17.getParams()));
            } catch (Exception var18) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, DataFormatErrors.DATA_FORMAT_303, new Object[]{xmlData, var18}));
            } finally {
               this.flattenerPerRecordCount = 0;
            }
         }

      }
   }

   private void processXML(Record record, boolean currentlyInRecord, XMLNode current, List recordList, Record originalRecord) throws DOMException {
      NodeList nodeList = current.element.getChildNodes();
      if (currentlyInRecord) {
         Set nodes = new HashSet();

         for(int i = 0; i < nodeList.getLength(); ++i) {
            Node next = nodeList.item(i);
            if (next.getNodeType() == 1) {
               Element e = (Element)next;
               if (nodes.contains(e.getTagName()) && !current.nodeCounters.containsKey(e.getTagName())) {
                  current.nodeCounters.put(e.getTagName(), 0);
               } else {
                  nodes.add(e.getTagName());
               }
            }
         }
      }

      for(int i = 0; i < nodeList.getLength(); ++i) {
         Node next = nodeList.item(i);
         if (currentlyInRecord && next.getNodeType() == 3) {
            String text = ((Text)next).getWholeText();
            if (!text.trim().isEmpty() && (!this.keepExistingFields || !record.has(this.getPathPrefix() + current.prefix) || this.newFieldsOverwrite)) {
               this.ensureOutputFieldExists(record);
               record.set(this.getPathPrefix() + current.prefix, Field.create(text));
            }
         } else if (next.getNodeType() == 1) {
            Element element = (Element)next;
            String tagName = element.getTagName();
            if (!currentlyInRecord && element.getNodeName().equals(this.recordDelimiter)) {
               ++this.flattenerPerRecordCount;
               Record newR;
               if (this.keepExistingFields) {
                  newR = ((Processor.Context)this.getContext()).cloneRecord(originalRecord, String.valueOf(this.flattenerPerRecordCount));
               } else {
                  newR = ((Processor.Context)this.getContext()).createRecord(originalRecord, String.valueOf(this.flattenerPerRecordCount));
                  newR.set(Field.create(new HashMap()));
               }

               this.ensureOutputFieldExists(newR);
               recordList.add(newR);
               this.addAttrs(newR, element, tagName);
               this.processXML(newR, true, new XMLNode(element, tagName), recordList, record);
            } else {
               String elementPrefix = current.prefix + this.fieldDelimiter + tagName;
               if (current.nodeCounters.containsKey(tagName) && !this.newFieldsOverwrite) {
                  Integer nextCount = (Integer)current.nodeCounters.get(tagName);
                  elementPrefix = elementPrefix + "(" + nextCount.toString() + ")";
                  current.nodeCounters.put(tagName, nextCount + 1);
               }

               if (currentlyInRecord) {
                  this.addAttrs(record, element, elementPrefix);
               }

               XMLNode nextNode = new XMLNode(element, elementPrefix);
               this.processXML(record, currentlyInRecord, nextNode, recordList, record);
            }
         }
      }

   }

   private void addAttrs(Record record, Element element, String elementPrefix) {
      if (!this.ignoreAttrs) {
         NamedNodeMap attrs = element.getAttributes();

         for(int j = 0; j < attrs.getLength(); ++j) {
            Node attr = attrs.item(j);
            String attrName = attr.getNodeName();
            if (!attrName.equals("xmlns")) {
               record.set(this.getPathPrefix() + elementPrefix + this.attrDelimiter + attr.getNodeName(), Field.create(attr.getNodeValue()));
            }
         }
      }

      if (!this.ignoreNamespace) {
         String namespaceURI = element.getNamespaceURI();
         if (namespaceURI != null) {
            record.set(this.getPathPrefix() + elementPrefix + this.attrDelimiter + "xmlns", Field.create(namespaceURI));
         }
      }

   }

   private void ensureOutputFieldExists(Record record) {
      if (!StringUtils.isEmpty(this.outputField) && this.keepExistingFields) {
         if (!record.has("/" + this.outputField)) {
            record.set("/" + this.outputField, Field.create(Type.MAP, Collections.emptyMap()));
         }

      }
   }

   private String getPathPrefix() {
      return !StringUtils.isEmpty(this.outputField) && this.keepExistingFields ? "/" + this.outputField + "/" : "/";
   }

   private class XMLNode {
      final Element element;
      final String prefix;
      Map nodeCounters = new HashMap();

      public XMLNode(Element element, String prefix) {
         this.element = element;
         this.prefix = prefix;
      }
   }
}
