package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.FieldUtils;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AggregationEL {
   private static final String PREVIOUS_PATHS_TO_FIELDS_CONTEXT_VAR = "fieldsToPreviousPaths";

   @ElFunction(
      name = "sum",
      description = "Sums the values in the given list of fields."
   )
   public static Field sum(@ElParam("input") List<Field> inputs) {
      NumericResultUpdater sumUpdater = new NumericResultUpdater() {
         public long updateLongResult(long currentValue, long newInput) {
            return currentValue + newInput;
         }

         public double updateDoubleResult(double currentValue, double newInput) {
            return currentValue + newInput;
         }

         public BigDecimal updateDecimalResult(BigDecimal currentValue, BigDecimal newInput) {
            return currentValue.add(newInput == null ? new BigDecimal(0) : newInput);
         }
      };
      return numericAggregationHelper(inputs, sumUpdater, 0L, 0.0, new BigDecimal(0));
   }

   @ElFunction(
      name = "min",
      description = "Returns the minimum value amongst the given list of fields."
   )
   public static Field min(@ElParam("input") List<Field> inputs) {
      return numericAggregationHelper(inputs, new MinMaxResultUpdater(false), Long.MAX_VALUE, Double.MAX_VALUE, null);
   }

   @ElFunction(
      name = "max",
      description = "Returns the minimum value amongst the given list of fields."
   )
   public static Field max(@ElParam("input") List<Field> inputs) {
      return numericAggregationHelper(inputs, new MinMaxResultUpdater(true), Long.MIN_VALUE, Double.MIN_VALUE, null);
   }

   public static Field numericAggregationHelper(@ElParam("input") List inputs, NumericResultUpdater updater, long initialLongValue, double initialDoubleValue, BigDecimal initialDecimalValue) {
      if (inputs != null && !inputs.isEmpty()) {
         Field.Type type = null;
         long integralResult = initialLongValue;
         double floatingPointResult = initialDoubleValue;
         BigDecimal decimalResult = initialDecimalValue;
         Iterator var13 = inputs.iterator();

         while(var13.hasNext()) {
            Field input = (Field)var13.next();
            if (type == null) {
               type = input.getType();
            } else if (type != input.getType()) {
               throw new IllegalStateException(String.format("Mixed types were detected in input list; encountered %s with value %s, previously saw %s", input.getType().name(), input.getValue(), type.name()));
            }

            switch (type) {
               case INTEGER:
                  integralResult = updater.updateLongResult(integralResult, (long)input.getValueAsInteger());
                  break;
               case LONG:
                  integralResult = updater.updateLongResult(integralResult, input.getValueAsLong());
                  break;
               case FLOAT:
                  floatingPointResult = updater.updateDoubleResult(floatingPointResult, (double)input.getValueAsFloat());
                  break;
               case DOUBLE:
                  floatingPointResult = updater.updateDoubleResult(floatingPointResult, input.getValueAsDouble());
                  break;
               case DECIMAL:
                  decimalResult = updater.updateDecimalResult(decimalResult, input.getValueAsDecimal());
                  break;
               default:
                  throw new IllegalStateException(String.format("Unsupported type detected in input list; encountered %s with value %s, which is not summable", input.getType().name(), input.getValue()));
            }
         }

         switch (type) {
            case INTEGER:
            case LONG:
               return Field.create(integralResult);
            case FLOAT:
            case DOUBLE:
               return Field.create(floatingPointResult);
            case DECIMAL:
               return Field.create(decimalResult);
            default:
               throw new IllegalStateException(String.format("Should not reach here (unsupported type for return: %s", type.name()));
         }
      } else {
         return Field.create(0L);
      }
   }

   @ElFunction(
      name = "asFields",
      description = "Maps a list of values to the equivalent list of fields."
   )
   public static List asFields(@ElParam("values") List<Field> values) {
      return (List)(values != null && !values.isEmpty() ? (List)values.stream().filter((value) -> {
         return value != null;
      }).map((value) -> {
         Field.Type fieldType = FieldUtils.getTypeFromObject(value);
         return Field.create(fieldType, value);
      }).collect(Collectors.toList()) : new LinkedList());
   }

   @ElFunction(
      name = "map",
      description = "Maps a function to each element of the input list."
   )
   public static List map(@ElParam("inputs") List inputs, @ElParam("mapFunction") Function function) {
      return (List)(inputs != null && !inputs.isEmpty() ? (List)inputs.stream().map((field) -> {
         return function.apply(field);
      }).collect(Collectors.toList()) : new LinkedList());
   }

   @ElFunction(
      name = "previousPath",
      description = "Returns the previous field path, before its path was changed via the mapper."
   )
   public static Function previousFieldPath() {
      return (field) -> {
         String previousFieldPath = null;
         Map fieldsToPreviousPaths = getPreviousPathsToFieldsInContext();
         Iterator var3 = fieldsToPreviousPaths.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry fieldEntry = (Map.Entry)var3.next();
            if (fieldEntry.getValue() == field) {
               previousFieldPath = (String)fieldEntry.getKey();
               break;
            }
         }

         return previousFieldPath;
      };
   }

   @ElFunction(
      name = "fieldByPreviousPath",
      description = "For a mapped field, returns a new field of type MAP whose key is the previous path, and the value is the field itself. "
   )
   public static Function previousFieldPathToField() {
      return (field) -> {
         Map fieldsToPreviousPaths = getPreviousPathsToFieldsInContext();
         String previousPath = null;
         Iterator var3 = fieldsToPreviousPaths.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry fieldEntry = (Map.Entry)var3.next();
            if (fieldEntry.getValue() == field) {
               previousPath = (String)fieldEntry.getKey();
               break;
            }
         }

         if (previousPath == null) {
            throw new IllegalStateException(String.format("Previous path for field %s not found; all previous paths: %s", field, fieldsToPreviousPaths));
         } else {
            return Field.create((BigDecimal) Collections.singletonMap(previousPath, field));
         }
      };
   }

   static Map getPreviousPathsToFieldsInContext() {
      return (Map)ELEval.getVariablesInScope().getContextVariable("fieldsToPreviousPaths");
   }

   public static void setPreviousPathsToFieldsInContext(ELVars variables, Map previousPathsToFields) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("fieldsToPreviousPaths", previousPathsToFields);
   }

   interface NumericResultUpdater {
      long updateLongResult(long var1, long var3);

      double updateDoubleResult(double var1, double var3);

      BigDecimal updateDecimalResult(BigDecimal var1, BigDecimal var2);
   }

   static class MinMaxResultUpdater implements NumericResultUpdater {
      private final boolean max;

      MinMaxResultUpdater(boolean max) {
         this.max = max;
      }

      private Number minMaxHelper(Number currentValue, Number newInput, boolean newLarger) {
         if (currentValue == null) {
            return newInput;
         } else if (this.max) {
            return newLarger ? newInput : currentValue;
         } else {
            return newLarger ? currentValue : newInput;
         }
      }

      public long updateLongResult(long currentValue, long newInput) {
         return (Long)this.minMaxHelper(currentValue, newInput, newInput > currentValue);
      }

      public double updateDoubleResult(double currentValue, double newInput) {
         return (Double)this.minMaxHelper(currentValue, newInput, newInput > currentValue);
      }

      public BigDecimal updateDecimalResult(BigDecimal currentValue, BigDecimal newInput) {
         return (BigDecimal)this.minMaxHelper(currentValue, newInput, currentValue == null || newInput != null && newInput.compareTo(currentValue) >= 1);
      }
   }
}
