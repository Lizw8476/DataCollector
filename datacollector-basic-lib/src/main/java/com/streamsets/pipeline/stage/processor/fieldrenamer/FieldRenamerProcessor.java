package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.google.common.base.Joiner;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.CacheStats;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.lib.util.FieldRegexUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldRenamerProcessor extends SingleLaneRecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(FieldRenamerProcessor.class);
   private final FieldRenamerProcessorErrorHandler errorHandler;
   private final FieldRenamerPathComparator comparator;
   private Map fromPatternToFieldExpMapping;
   private final List renameMapping;
   private ELEval targetFieldEval;
   private LoadingCache cache;
   private int count = 0;

   public FieldRenamerProcessor(List renameMapping, FieldRenamerProcessorErrorHandler errorHandler) {
      this.renameMapping = (List)Utils.checkNotNull(renameMapping, "Rename mapping cannot be null");
      this.errorHandler = errorHandler;
      this.fromPatternToFieldExpMapping = new LinkedHashMap();
      this.comparator = new FieldRenamerPathComparator();
   }

   private static String escapeQuotedSubstring(String input) {
      String[] parts = input.split("'");
      StringBuilder output = new StringBuilder(input.length() * 2);

      for(int i = 0; i < parts.length; ++i) {
         if (i % 2 == 1) {
            output.append("'").append(parts[i].replace("|", "\\|")).append("'");
         } else {
            output.append(parts[i]);
         }
      }

      return output.toString();
   }

   public List init() {
      List issues = super.init();
      Iterator var2 = this.renameMapping.iterator();

      while(var2.hasNext()) {
         FieldRenamerConfig renameConfig = (FieldRenamerConfig)var2.next();
         String fromFieldPathRegex = FieldRegexUtil.patchUpFieldPathRegex(renameConfig.fromFieldExpression);
         fromFieldPathRegex = escapeQuotedSubstring(fromFieldPathRegex);

         try {
            Pattern pattern = Pattern.compile(fromFieldPathRegex);
            this.fromPatternToFieldExpMapping.put(pattern, renameConfig.toFieldExpression);
         } catch (PatternSyntaxException var6) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.RENAME.name(), "renameMapping", Errors.FIELD_RENAMER_02, new Object[]{renameConfig.fromFieldExpression}));
         }
      }

      this.targetFieldEval = ((Processor.Context)this.getContext()).createELEval("toFieldExpression");
      this.cache = CacheBuilder.newBuilder().maximumSize(500L).recordStats().build(new CacheLoader<Set, CachedResults>() {
         public CachedResults load(Set fieldPaths) throws Exception {
            return FieldRenamerProcessor.this.findFields(fieldPaths);
         }
      });
      return issues;
   }

   private void populateFromAndToFieldsMap(Pattern fromFieldPattern, String toFieldExpression, Set fieldPaths, Set fieldsThatDoNotExist, Map multipleRegexMatchingSameFields, Map matchedByRegularExpression, Map fromFieldToFieldMap) throws ELEvalException {
      boolean hasSourceFieldsMatching = false;
      Map tobeAdded = new TreeMap(this.comparator);
      Iterator var10 = fieldPaths.iterator();

      while(true) {
         String existingFieldPath;
         Matcher matcher;
         do {
            if (!var10.hasNext()) {
               fromFieldToFieldMap.putAll(tobeAdded);
               if (!hasSourceFieldsMatching) {
                  fieldsThatDoNotExist.add(fromFieldPattern.pattern());
               }

               return;
            }

            existingFieldPath = (String)var10.next();
            matcher = fromFieldPattern.matcher(existingFieldPath);
         } while(!matcher.matches());

         hasSourceFieldsMatching = true;
         String toFieldPath = toFieldExpression;

         for(int i = 0; i <= matcher.groupCount(); ++i) {
            toFieldPath = toFieldPath.replace("$" + i, matcher.group(i));
         }

         toFieldPath = (String)this.targetFieldEval.eval(((Processor.Context)this.getContext()).createELVars(), toFieldPath, String.class);
         if (fromFieldToFieldMap.containsKey(existingFieldPath)) {
            Set patterns = (Set)multipleRegexMatchingSameFields.get(existingFieldPath);
            if (patterns == null) {
               patterns = new LinkedHashSet();
            }

            ((Set)patterns).add(fromFieldPattern.pattern());
            ((Set)patterns).add((String)matchedByRegularExpression.get(existingFieldPath));
            multipleRegexMatchingSameFields.put(existingFieldPath, patterns);
         } else {
            tobeAdded.put(existingFieldPath, toFieldPath);
            matchedByRegularExpression.put(existingFieldPath, fromFieldPattern.pattern());
         }
      }
   }

   private CachedResults findFields(Set newPaths) throws ELEvalException {
      Set fieldsRequiringOverwrite = new HashSet();
      Set fieldsThatDoNotExist = new HashSet();
      Map multipleRegexMatchingSameFields = new HashMap();
      Map matchedByRegularExpression = new HashMap();
      Map fromFieldToFieldMap = new LinkedHashMap();
      Iterator var7 = this.fromPatternToFieldExpMapping.entrySet().iterator();

      while(var7.hasNext()) {
         Map.Entry fromPatternToFieldExpEntry = (Map.Entry)var7.next();
         this.populateFromAndToFieldsMap((Pattern)fromPatternToFieldExpEntry.getKey(), (String)fromPatternToFieldExpEntry.getValue(), newPaths, fieldsThatDoNotExist, multipleRegexMatchingSameFields, matchedByRegularExpression, fromFieldToFieldMap);
      }

      var7 = multipleRegexMatchingSameFields.keySet().iterator();

      while(var7.hasNext()) {
         String fieldsMatchedByMultipleExpression = (String)var7.next();
         fromFieldToFieldMap.remove(fieldsMatchedByMultipleExpression);
      }

      return new CachedResults(fieldsRequiringOverwrite, fieldsThatDoNotExist, multipleRegexMatchingSameFields, fromFieldToFieldMap);
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      CachedResults data;
      try {
         data = (CachedResults)this.cache.get(record.getEscapedFieldPaths());
         ++this.count;
         if (this.count == 50000) {
            this.count = 0;
            CacheStats stats = this.cache.stats();
            LOG.debug("cache_stats: hits {} misses {} rate {} ", new Object[]{stats.hitCount(), stats.missCount(), stats.hitRate()});
         }
      } catch (ExecutionException var17) {
         LOG.error(Errors.FIELD_RENAMER_05.getMessage(), var17.toString(), var17);
         throw new StageException(Errors.FIELD_RENAMER_05, new Object[]{var17.toString(), var17});
      }

      Map fromFieldToFieldMap = data.fromFieldToFieldMap;
      Set fieldsRequiringOverwrite = data.fieldsRequiringOverwrite;
      Set fieldsThatDoNotExist = data.fieldsThatDoNotExist;
      Map multipleRegexMatchingSameFields = data.multipleRegexMatchingSameFields;
      List fieldsToBeDeletedAfterRenaming = new ArrayList();
      Iterator var18 = fromFieldToFieldMap.entrySet().iterator();

      while(true) {
         String fromFieldName;
         String toFieldName;
         Field fromField;
         label88:
         while(true) {
            while(var18.hasNext()) {
               Map.Entry fromFieldToFieldEntry = (Map.Entry)var18.next();
               fromFieldName = (String)fromFieldToFieldEntry.getKey();
               toFieldName = (String)fromFieldToFieldEntry.getValue();
               fromField = record.get(fromFieldName);
               if (record.has(toFieldName)) {
                  switch (this.errorHandler.existingToFieldHandling) {
                     case TO_ERROR:
                        fieldsRequiringOverwrite.add(toFieldName);
                     case CONTINUE:
                     default:
                        break;
                     case APPEND_NUMBERS:
                        int i;
                        for(i = 1; record.has(toFieldName + i); ++i) {
                        }

                        toFieldName = toFieldName + i;
                     case REPLACE:
                        break label88;
                  }
               } else {
                  try {
                     record.set(toFieldName, fromField);
                  } catch (IllegalArgumentException var16) {
                     throw new OnRecordErrorException(record, Errors.FIELD_RENAMER_04, new Object[]{toFieldName, var16.toString()});
                  }

                  fieldsToBeDeletedAfterRenaming.add(fromFieldName);
               }
            }

            Collections.sort(fieldsToBeDeletedAfterRenaming, Comparator.reverseOrder());
            var18 = fieldsToBeDeletedAfterRenaming.iterator();

            while(var18.hasNext()) {
               String fieldToBeDeleted = (String)var18.next();
               record.delete(fieldToBeDeleted);
            }

            if (this.errorHandler.nonExistingFromFieldHandling == OnStagePreConditionFailure.TO_ERROR && !fieldsThatDoNotExist.isEmpty()) {
               throw new OnRecordErrorException(Errors.FIELD_RENAMER_00, new Object[]{record.getHeader().getSourceId(), Joiner.on(", ").join(fieldsThatDoNotExist)});
            }

            if (this.errorHandler.multipleFromFieldsMatching == OnStagePreConditionFailure.TO_ERROR && !multipleRegexMatchingSameFields.isEmpty()) {
               StringBuilder sb = new StringBuilder();
               Iterator var21 = multipleRegexMatchingSameFields.entrySet().iterator();

               while(var21.hasNext()) {
                  Map.Entry multipleRegexMatchingSameFieldEntry = (Map.Entry)var21.next();
                  sb.append(" Field: ").append((String)multipleRegexMatchingSameFieldEntry.getKey()).append(" Regex: ").append(Joiner.on(",").join((Iterable)multipleRegexMatchingSameFieldEntry.getValue()));
               }

               throw new OnRecordErrorException(record, Errors.FIELD_RENAMER_03, new Object[]{sb.toString()});
            }

            if (!fieldsRequiringOverwrite.isEmpty()) {
               throw new OnRecordErrorException(record, Errors.FIELD_RENAMER_01, new Object[]{Joiner.on(", ").join(fieldsRequiringOverwrite), record.getHeader().getSourceId()});
            }

            batchMaker.addRecord(record);
            return;
         }

         if (!toFieldName.equals(fromFieldName)) {
            Field toField = record.set(toFieldName, fromField);
            if (fromField != toField) {
               fieldsToBeDeletedAfterRenaming.add(fromFieldName);
            }
         }
      }
   }

   private class CachedResults {
      Set fieldsRequiringOverwrite;
      Set fieldsThatDoNotExist;
      Map multipleRegexMatchingSameFields;
      Map fromFieldToFieldMap;

      public CachedResults(Set fieldsRequiringOverwrite, Set fieldsThatDoNotExist, Map multipleRegexMatchingSameFields, Map fromFieldToFieldMap) {
         this.multipleRegexMatchingSameFields = multipleRegexMatchingSameFields;
         this.fieldsRequiringOverwrite = fieldsRequiringOverwrite;
         this.fieldsThatDoNotExist = fieldsThatDoNotExist;
         this.fromFieldToFieldMap = fromFieldToFieldMap;
      }
   }

   static class FieldRenamerPathComparator implements Comparator<String> {
      public int compare(String o1, String o2) {
         boolean isO1ArrayField = o1.contains("[") && o1.contains("]");
         boolean isO2ArrayField = o2.contains("[") && o2.contains("]");
         if (isO1ArrayField && isO2ArrayField) {
            int i;
            for(i = 0; i < o1.length() && i < o2.length() && o1.charAt(i) == o2.charAt(i); ++i) {
            }

            if (i != o1.length() && i != o2.length() && o1.charAt(i - 1) == '[') {
               int o1ArrayIndexEnd = i;

               int o2ArrayIndexEnd;
               for(o2ArrayIndexEnd = i; o1.charAt(o1ArrayIndexEnd) != ']'; ++o1ArrayIndexEnd) {
               }

               while(o2.charAt(o2ArrayIndexEnd) != ']') {
                  ++o2ArrayIndexEnd;
               }

               return Integer.valueOf(Integer.parseInt(o2.substring(i, o2ArrayIndexEnd))).compareTo(Integer.parseInt(o1.substring(i, o1ArrayIndexEnd)));
            }
         }

         return 1;
      }
   }
}
