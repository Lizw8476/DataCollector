package com.streamsets.pipeline.stage.processor.fieldmask;

import com.google.common.annotations.VisibleForTesting;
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
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldMaskProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldMaskProcessor.class);
   private static final String FIXED_LENGTH_MASK = "xxxxxxxxxx";
   private static final char NON_MASK_CHAR = '#';
   private static final char MASK_CHAR = 'x';
   private final List allFieldMaskConfigs;
   private final List activeFieldMaskConfigs;
   private Map regexToGroupsToShowMap = new HashMap();
   private Map regExToPatternMap = new HashMap();
   private ELEval fieldPathEval;
   private ELVars fieldPathVars;

   public FieldMaskProcessor(List fieldMaskConfigs) {
      this.allFieldMaskConfigs = fieldMaskConfigs;
      this.activeFieldMaskConfigs = new LinkedList();
   }

   protected List init() {
      List issues = super.init();
      this.activeFieldMaskConfigs.clear();
      Iterator var2 = this.allFieldMaskConfigs.iterator();

      while(true) {
         while(true) {
            FieldMaskConfig fieldMaskConfig;
            do {
               if (!var2.hasNext()) {
                  this.fieldPathEval = ((Processor.Context)this.getContext()).createELEval("fields");
                  this.fieldPathVars = ((Processor.Context)this.getContext()).createELVars();
                  return issues;
               }

               fieldMaskConfig = (FieldMaskConfig)var2.next();
               if (!fieldMaskConfig.fields.isEmpty()) {
                  this.activeFieldMaskConfigs.add(fieldMaskConfig);
               }
            } while(fieldMaskConfig.maskType != MaskType.REGEX);

            Pattern p = Pattern.compile(fieldMaskConfig.regex);
            int maxGroupCount = p.matcher("").groupCount();
            if (maxGroupCount != 0) {
               this.regExToPatternMap.put(fieldMaskConfig.regex, p);
               if (fieldMaskConfig.groupsToShow == null || fieldMaskConfig.groupsToShow.trim().isEmpty()) {
                  issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MASKING.name(), "groupsToShow", Errors.MASK_02, new Object[0]));
                  return issues;
               }

               String[] groupsToShowString = fieldMaskConfig.groupsToShow.split(",");
               Set groups = new HashSet();
               String[] var8 = groupsToShowString;
               int var9 = groupsToShowString.length;

               for(int var10 = 0; var10 < var9; ++var10) {
                  String groupString = var8[var10];

                  try {
                     int groupToShow = Integer.parseInt(groupString.trim());
                     if (groupToShow <= 0 || groupToShow > maxGroupCount) {
                        issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MASKING.name(), "groupsToShow", Errors.MASK_01, new Object[]{groupToShow, fieldMaskConfig.regex, maxGroupCount}));
                     }

                     groups.add(groupToShow);
                  } catch (NumberFormatException var13) {
                     issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MASKING.name(), "groupsToShow", Errors.MASK_01, new Object[]{groupString, fieldMaskConfig.regex, maxGroupCount, var13.toString(), var13}));
                  }
               }

               this.regexToGroupsToShowMap.put(fieldMaskConfig.regex, groups);
            } else {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.MASKING.name(), "groupsToShow", Errors.MASK_03, new Object[]{fieldMaskConfig.regex}));
            }
         }
      }
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Set fieldPaths = record.getEscapedFieldPaths();
      List nonStringFields = new ArrayList();
      Iterator var5 = this.activeFieldMaskConfigs.iterator();

      while(var5.hasNext()) {
         FieldMaskConfig fieldMaskConfig = (FieldMaskConfig)var5.next();
         Iterator var7 = fieldMaskConfig.fields.iterator();

         while(var7.hasNext()) {
            String toMask = (String)var7.next();
            Iterator var9 = FieldPathExpressionUtil.evaluateMatchingFieldPaths(toMask, this.fieldPathEval, this.fieldPathVars, record, fieldPaths).iterator();

            while(var9.hasNext()) {
               String matchingFieldPath = (String)var9.next();
               if (record.has(matchingFieldPath)) {
                  Field field = record.get(matchingFieldPath);
                  if (field.getType() != Type.STRING) {
                     nonStringFields.add(matchingFieldPath);
                  } else if (field.getValue() != null) {
                     Field newField = Field.create(this.maskField(field, fieldMaskConfig));
                     record.set(matchingFieldPath, newField);
                  }
               }
            }
         }
      }

      if (nonStringFields.isEmpty()) {
         batchMaker.addRecord(record);
      } else {
         throw new OnRecordErrorException(Errors.MASK_00, new Object[]{StringUtils.join(nonStringFields, ", "), record.getHeader().getSourceId()});
      }
   }

   private String maskField(Field field, FieldMaskConfig fieldMaskConfig) {
      if (fieldMaskConfig.maskType == MaskType.FIXED_LENGTH) {
         return this.fixedLengthMask();
      } else if (fieldMaskConfig.maskType == MaskType.VARIABLE_LENGTH) {
         return this.variableLengthMask(field.getValueAsString());
      } else if (fieldMaskConfig.maskType == MaskType.CUSTOM) {
         return this.mask(field.getValueAsString(), fieldMaskConfig.mask);
      } else {
         return fieldMaskConfig.maskType == MaskType.REGEX ? this.regExMask(field, fieldMaskConfig) : null;
      }
   }

   @VisibleForTesting
   String regExMask(Field field, FieldMaskConfig fieldMaskConfig) {
      String value = field.getValueAsString();
      Matcher matcher = ((Pattern)this.regExToPatternMap.get(fieldMaskConfig.regex)).matcher(value);
      if (!matcher.matches()) {
         return field.getValueAsString();
      } else {
         int groupCount = matcher.groupCount();
         StringBuilder resultString = new StringBuilder();

         for(int i = 0; i < value.length(); ++i) {
            resultString.append('x');
         }

         Set groupsToShow = (Set)this.regexToGroupsToShowMap.get(fieldMaskConfig.regex);
         if (groupsToShow != null && !groupsToShow.isEmpty()) {
            for(int i = 1; i <= groupCount; ++i) {
               if (groupsToShow.contains(i)) {
                  resultString.replace(matcher.start(i), matcher.end(i), matcher.group(i));
               }
            }
         }

         return resultString.toString();
      }
   }

   @VisibleForTesting
   String mask(String toMask, String mask) {
      int index = 0;
      StringBuilder masked = new StringBuilder();

      for(int i = 0; i < mask.length() && index < toMask.length(); ++i) {
         char c = mask.charAt(i);
         if (c == '#') {
            masked.append(toMask.charAt(index));
            ++index;
         } else {
            masked.append(c);
            ++index;
         }
      }

      return masked.toString();
   }

   @VisibleForTesting
   String fixedLengthMask() {
      return "xxxxxxxxxx";
   }

   @VisibleForTesting
   String variableLengthMask(String toMask) {
      StringBuilder masked = new StringBuilder();

      for(int i = 0; i < toMask.length(); ++i) {
         masked.append('x');
      }

      return masked.toString();
   }
}
