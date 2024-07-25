package com.streamsets.pipeline.lib.util;

import com.streamsets.datacollector.record.PathElement;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FieldPathExpressionUtil {
   public static final Logger LOG = LoggerFactory.getLogger(FieldPathExpressionUtil.class);
   public static final String FIELD_PATH_EXPRESSION_PATTERN_STR = "^\\s*(\\$\\{.*\\})\\s*$";
   public static final Pattern FIELD_PATH_EXPRESSION_PATTERN = Pattern.compile("^\\s*(\\$\\{.*\\})\\s*$");

   public static List evaluateMatchingFieldPaths(String fieldExpression, ELEval elEval, ELVars elVars, Record record, Iterable recordEscapedFieldPaths) throws ELEvalException {
      return isFieldPathExpressionFast(fieldExpression) ? evaluateMatchingFieldPathsImpl(fieldExpression, elEval, elVars, record) : FieldRegexUtil.getMatchingFieldPaths(fieldExpression, recordEscapedFieldPaths);
   }

   private static List evaluateMatchingFieldPathsImpl(String fieldExpression, ELEval elEval, ELVars elVars, Record record) throws ELEvalException {
      return evaluateMatchingFieldPathsImpl(fieldExpression, elEval, elVars, record, record.getEscapedFieldPaths());
   }

   private static List evaluateMatchingFieldPathsImpl(String fieldExpression, ELEval elEval, ELVars elVars, Record record, Iterable recordEscapedFieldPaths) throws ELEvalException {
      RecordEL.setRecordInContext(elVars, record);
      List matchingPaths = new LinkedList();
      Iterator var6 = recordEscapedFieldPaths.iterator();

      while(var6.hasNext()) {
         String fieldPath = (String)var6.next();
         if (pathMatches(record, fieldPath, fieldExpression, elEval, elVars)) {
            matchingPaths.add(fieldPath);
         }
      }

      return matchingPaths;
   }

   private static boolean pathMatches(Record record, String fieldPath, String fieldExpression, ELEval elEval, ELVars elVars) throws ELEvalException {
      List actualPathElements = PathElement.parse(fieldPath, true);
      List matcherPathElements = PathElement.parse(fieldExpression, false, true);
      Iterator currentPathIter = actualPathElements.iterator();
      Iterator matcherPathIter = matcherPathElements.iterator();
      PathElement currentMatcher = null;
      PathElement currentPath = null;
      Field currentField = null;
      Field parentField = null;
      StringBuilder currentFieldPath = new StringBuilder();
      String parentFieldPath = null;
      int indexWithinParent = -1;

      boolean result;
      label70:
      do {
         while(matcherPathIter.hasNext()) {
            currentMatcher = (PathElement)matcherPathIter.next();
            switch (currentMatcher.getType()) {
               case MAP:
                  if (!currentPathIter.hasNext()) {
                     return false;
                  }

                  currentPath = (PathElement)currentPathIter.next();
                  String childName = currentPath.getName();
                  String patternName = currentMatcher.getName();
                  if (FieldRegexUtil.hasWildCards(patternName)) {
                     patternName = FieldRegexUtil.transformFieldPathRegex(patternName);
                  }

                  if (!childName.matches(patternName)) {
                     return false;
                  }

                  indexWithinParent = -1;
                  parentField = currentField;
                  parentFieldPath = currentFieldPath.toString();
                  currentField = (Field)currentField.getValueAsMap().get(childName);
                  currentFieldPath.append("/");
                  currentFieldPath.append(childName);
                  break;
               case LIST:
                  if (!currentPathIter.hasNext()) {
                     return false;
                  }

                  currentPath = (PathElement)currentPathIter.next();
                  int childIndex = currentPath.getIndex();
                  int matchInd = currentMatcher.getIndex();
                  if (matchInd != -1 && (matchInd != -2 || childIndex >= 10) && matchInd != childIndex) {
                     return false;
                  }

                  parentField = currentField;
                  parentFieldPath = currentFieldPath.toString();
                  currentField = (Field)currentField.getValueAsList().get(childIndex);
                  indexWithinParent = childIndex;
                  currentFieldPath.append("[");
                  currentFieldPath.append(childIndex);
                  currentFieldPath.append("]");
                  break;
               case ROOT:
                  if (!currentPathIter.hasNext()) {
                     return false;
                  }

                  currentPath = (PathElement)currentPathIter.next();
                  if (currentPath.getType() != PathElement.Type.ROOT) {
                     return false;
                  }

                  currentField = record.get();
                  break;
               case FIELD_EXPRESSION:
                  FieldEL.setFieldInContext(elVars, currentFieldPath.toString(), currentPath.getName(), currentField, parentFieldPath, parentField, indexWithinParent);
                  String expression = currentMatcher.getName();
                  result = (Boolean)elEval.eval(elVars, expression, Boolean.class);
                  if (LOG.isDebugEnabled()) {
                     LOG.debug("Result of evaluating expression {} on field {} with path {} was {}", new Object[]{expression, currentField, currentFieldPath, result});
                  }
                  continue label70;
            }
         }

         return !currentPathIter.hasNext();
      } while(result);

      return false;
   }

   public static boolean isFieldPathExpression(String expression) {
      return FIELD_PATH_EXPRESSION_PATTERN.matcher(expression).matches();
   }

   public static boolean isFieldPathExpressionFast(String expression) {
      return expression.contains("${");
   }
}
