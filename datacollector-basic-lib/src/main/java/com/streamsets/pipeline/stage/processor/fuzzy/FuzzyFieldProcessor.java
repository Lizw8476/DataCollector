package com.streamsets.pipeline.stage.processor.fuzzy;

import com.google.api.client.util.Lists;
import com.google.common.base.Function;
import com.google.common.collect.Iterables;
import com.google.common.collect.SortedSetMultimap;
import com.google.common.collect.TreeMultimap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.lib.fuzzy.FuzzyMatch;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Set;
import javax.annotation.Nullable;

public class FuzzyFieldProcessor extends SingleLaneRecordProcessor {
   private static final String HEADER = "header";
   private static final String VALUE = "value";
   private static final String SCORE = "score";
   private final List rootFieldPaths;
   private final List outputFieldNames;
   private final int matchThreshold;
   private final boolean allCandidates;
   private final boolean inPlace;
   private final boolean preserveUnmatchedFields;

   public FuzzyFieldProcessor(List rootFieldPaths, List outputFieldNames, int matchThreshold, boolean allCandidates, boolean inPlace, boolean preserveUnmatchedFields) {
      this.rootFieldPaths = rootFieldPaths;
      this.outputFieldNames = outputFieldNames;
      this.matchThreshold = matchThreshold;
      this.allCandidates = allCandidates;
      this.inPlace = inPlace;
      this.preserveUnmatchedFields = preserveUnmatchedFields;
   }

   public void destroy() {
      super.destroy();
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      String rootFieldPath;
      HashMap newFields;
      for(Iterator var3 = this.rootFieldPaths.iterator(); var3.hasNext(); record.set(rootFieldPath, Field.create(newFields))) {
         rootFieldPath = (String)var3.next();
         Field rootField = record.get(rootFieldPath);
         Map rootFieldMap = this.flattenRootField(rootField);
         final Set originalFieldNames = rootFieldMap.keySet();
         SortedSetMultimap candidates = this.findCandidatesFor(rootFieldMap);
         newFields = new HashMap();
         Iterator var10 = candidates.asMap().entrySet().iterator();

         Map.Entry entry;
         while(var10.hasNext()) {
            entry = (Map.Entry)var10.next();
            Collection candidatesForKey = (Collection)entry.getValue();
            Iterable fieldIterable = Iterables.transform(candidatesForKey, new Function<MatchCandidate, Field>() {
               @Nullable
               public Field apply(MatchCandidate input) {
                  originalFieldNames.remove(input.getFieldPath());
                  Field field;
                  if (FuzzyFieldProcessor.this.inPlace) {
                     field = input.getField();
                  } else {
                     Map map = new HashMap();
                     map.put("header", Field.create(input.getFieldPath()));
                     map.put("value", input.getField());
                     map.put("score", Field.create(input.getScore()));
                     field = Field.create(map);
                  }

                  return field;
               }
            });
            List fieldCandidates = Lists.newArrayList(fieldIterable);
            if (this.allCandidates) {
               newFields.put((String)entry.getKey(), Field.create(fieldCandidates));
            } else {
               newFields.put((String)entry.getKey(), (Field)fieldCandidates.get(0));
            }
         }

         if (this.preserveUnmatchedFields) {
            var10 = rootFieldMap.entrySet().iterator();

            while(var10.hasNext()) {
               entry = (Map.Entry)var10.next();
               newFields.put((String)entry.getKey(), (Field)entry.getValue());
            }
         }
      }

      batchMaker.addRecord(record);
   }

   private boolean greaterScore(NavigableSet matchCandidates, int score) {
      boolean isMaxScore = false;
      if (matchCandidates.isEmpty()) {
         isMaxScore = true;
      } else if (((MatchCandidate)matchCandidates.last()).getScore() < score) {
         isMaxScore = true;
      }

      return isMaxScore;
   }

   private Map flattenRootField(Field rootField) throws StageException {
      Object fields;
      switch (rootField.getType()) {
         case LIST:
            List fieldList = rootField.getValueAsList();
            fields = new HashMap();
            Iterator var4 = fieldList.iterator();

            while(var4.hasNext()) {
               Field field = (Field)var4.next();
               Map fieldWithHeader = field.getValueAsMap();
               if (!fieldWithHeader.containsKey("header") || !fieldWithHeader.containsKey("value")) {
                  throw new StageException(Errors.FUZZY_00, new Object[]{rootField.getType()});
               }

               ((Map)fields).put(((Field)fieldWithHeader.get("header")).getValueAsString(), (Field)fieldWithHeader.get("value"));
            }

            return (Map)fields;
         case MAP:
            fields = rootField.getValueAsMap();
            return (Map)fields;
         default:
            throw new StageException(Errors.FUZZY_00, new Object[]{rootField.getType()});
      }
   }

   private TreeMultimap findCandidatesFor(Map fields) throws StageException {
      TreeMultimap candidates = TreeMultimap.create();
      Iterator var3 = this.outputFieldNames.iterator();

      label36:
      while(var3.hasNext()) {
         String outputField = (String)var3.next();
         Iterator var5 = fields.entrySet().iterator();

         while(true) {
            String fieldPath;
            Field field;
            int score;
            do {
               do {
                  if (!var5.hasNext()) {
                     continue label36;
                  }

                  Map.Entry entry = (Map.Entry)var5.next();
                  fieldPath = (String)entry.getKey();
                  field = (Field)entry.getValue();
                  score = FuzzyMatch.getRatio(outputField, fieldPath, true);
               } while(score < this.matchThreshold);
            } while(!this.greaterScore(candidates.get(outputField), score) && !this.allCandidates);

            if (!this.allCandidates) {
               candidates.get(outputField).clear();
            }

            candidates.put(outputField, new MatchCandidate(outputField, score, fieldPath, field));
         }
      }

      return candidates;
   }
}
