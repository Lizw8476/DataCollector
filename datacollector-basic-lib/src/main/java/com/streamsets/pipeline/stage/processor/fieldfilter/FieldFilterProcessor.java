package com.streamsets.pipeline.stage.processor.fieldfilter;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import com.streamsets.pipeline.lib.util.FieldRegexUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class FieldFilterProcessor extends SingleLaneRecordProcessor {
   private final FilterOperation filterOperation;
   private final List fields;
   private final String constant;
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   public FieldFilterProcessor(FilterOperation filterOperation, List fields, String constant) {
      this.filterOperation = filterOperation;
      this.fields = fields;
      this.constant = constant;
   }

   protected List init() {
      this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("fields");
      this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
      return super.init();
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      LinkedHashSet fieldsToRemove;
      Iterator itr;
      List allFieldPaths = record.getEscapedFieldPathsOrdered();
      String field;
      List parentFieldPaths;
      Iterator var8;
      String fieldPath;
      label175:
      switch (this.filterOperation) {
         case REMOVE:
            fieldsToRemove = new LinkedHashSet();
            itr = this.fields.iterator();

            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               fieldsToRemove.addAll(parentFieldPaths);
            }
         case REMOVE_NULL:
            fieldsToRemove = new LinkedHashSet();
            itr = this.fields.iterator();

            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               var8 = parentFieldPaths.iterator();

               while(var8.hasNext()) {
                  fieldPath = (String)var8.next();
                  if (record.has(fieldPath) && record.get(fieldPath).getValue() == null) {
                     fieldsToRemove.add(fieldPath);
                  }
               }
            }
         case REMOVE_EMPTY:
            fieldsToRemove = new LinkedHashSet();
            itr = this.fields.iterator();

            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               var8 = parentFieldPaths.iterator();

               while(var8.hasNext()) {
                  fieldPath = (String)var8.next();
                  if (record.has(fieldPath) && record.get(fieldPath).getValue() != null && record.get(fieldPath).getValue().equals("")) {
                     fieldsToRemove.add(fieldPath);
                  }
               }
            }
         case REMOVE_NULL_EMPTY:
            fieldsToRemove = new LinkedHashSet();
            itr = this.fields.iterator();

            label148:
            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               var8 = parentFieldPaths.iterator();

               while(true) {
                  do {
                     do {
                        if (!var8.hasNext()) {
                           continue label148;
                        }

                        fieldPath = (String)var8.next();
                     } while(!record.has(fieldPath));
                  } while(record.get(fieldPath).getValue() != null && !record.get(fieldPath).getValue().equals(""));

                  fieldsToRemove.add(fieldPath);
               }
            }
         case REMOVE_CONSTANT:
            fieldsToRemove = new LinkedHashSet();
            itr = this.fields.iterator();

            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               var8 = parentFieldPaths.iterator();

               while(var8.hasNext()) {
                  fieldPath = (String)var8.next();
                  if (record.has(fieldPath) && record.get(fieldPath).getValue() != null && record.get(fieldPath).getValue().equals(this.constant)) {
                     fieldsToRemove.add(fieldPath);
                  }
               }
            }
         case KEEP:
            fieldsToRemove = new LinkedHashSet(allFieldPaths);
            itr = this.fields.iterator();

            while(true) {
               if (!itr.hasNext()) {
                  break label175;
               }

               field = (String)itr.next();
               parentFieldPaths = this.getParentFields(field);
               var8 = parentFieldPaths.iterator();

               while(var8.hasNext()) {
                  fieldPath = (String)var8.next();
                  List matchingFieldPaths = FieldRegexUtil.getMatchingFieldPaths(fieldPath, allFieldPaths);
                  fieldsToRemove.removeAll(matchingFieldPaths);
               }

               List matchingFieldPaths = FieldPathExpressionUtil.evaluateMatchingFieldPaths(field, this.fieldPathEval, this.fieldPathVars, record, allFieldPaths);
               fieldsToRemove.removeAll(matchingFieldPaths);
               Set childrenToKeep = new HashSet();
               Iterator var16 = matchingFieldPaths.iterator();

               label115:
               while(var16.hasNext()) {
                  String matchingFieldPath = (String)var16.next();
                  Iterator var12 = fieldsToRemove.iterator();

                  while(true) {
                     while(true) {
                        if (!var12.hasNext()) {
                           continue label115;
                        }

                        String fieldToRemove = (String)var12.next();
                        if (StringUtils.countMatches(fieldToRemove, "/") == StringUtils.countMatches(matchingFieldPath, "/") && StringUtils.countMatches(fieldToRemove, "[") == StringUtils.countMatches(matchingFieldPath, "[")) {
                           if (fieldToRemove.equals(matchingFieldPath)) {
                              childrenToKeep.add(fieldToRemove);
                           }
                        } else if (fieldToRemove.startsWith(matchingFieldPath)) {
                           childrenToKeep.add(fieldToRemove);
                        }
                     }
                  }
               }

               fieldsToRemove.removeAll(childrenToKeep);
            }
         default:
            throw new IllegalStateException(Utils.format("Unexpected Filter Operation '{}'", new Object[]{this.filterOperation.name()}));
      }

      itr = (new LinkedList(fieldsToRemove)).descendingIterator();

      while(itr.hasNext()) {
         record.delete((String)itr.next());
      }

      batchMaker.addRecord(record);
   }

   private List getParentFields(String fieldPath) {
      List parentFields = new ArrayList();
      int index = 0;

      while(index < fieldPath.length()) {
         char c = fieldPath.charAt(index);
         switch (c) {
            case '/':
            case '[':
               parentFields.add(fieldPath.substring(0, index));
            default:
               ++index;
         }
      }

      return parentFields;
   }
}
