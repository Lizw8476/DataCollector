package com.streamsets.datacollector.rules;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

public class DriftRuleEL {
   public static final String DRIFT_EL_PREFIX = "drift";
   private static final DriftDetector SIZE_DRIFT_DETECTOR = new DriftDetector<Integer>() {
      public Set supportedTypes() {
         return Sets.newHashSet(new Field.Type[]{Type.LIST, Type.MAP, Type.LIST_MAP});
      }

      protected String getContextPrefix() {
         return super.getContextPrefix() + ":size";
      }

      protected Integer getValue(Field field) {
         Integer size;
         switch (field.getType()) {
            case LIST:
               size = field.getValueAsList().size();
               break;
            case MAP:
               size = field.getValueAsMap().size();
               break;
            case LIST_MAP:
               size = field.getValueAsListMap().size();
               break;
            default:
               size = null;
         }

         return size;
      }

      protected String composeAlert(String fieldPath, Integer stored, Integer inRecord) {
         return Utils.format("The number of fields in field path '{}' changed from '{}' to '{}'.", new Object[]{fieldPath, stored, inRecord});
      }
   };
   private static final DriftDetector NAME_DRIFT_DETECTOR = new DriftDetector<Set>() {
      public Set supportedTypes() {
         return Sets.newHashSet(new Field.Type[]{Type.MAP, Type.LIST_MAP});
      }

      protected String getContextPrefix() {
         return super.getContextPrefix() + ":names";
      }

      protected Set getValue(Field field) {
         HashSet names;
         switch (field.getType()) {
            case MAP:
            case LIST_MAP:
               names = new HashSet(field.getValueAsMap().keySet());
               break;
            default:
               names = null;
         }

         return names;
      }

      protected String composeAlert(String fieldPath, Set stored, Set inRecord) {
         return Utils.format("The field names for field path '{}' changed from '{}' to '{}'.", new Object[]{fieldPath, stored, inRecord});
      }
   };
   private static final DriftDetector ORDER_DRIFT_DETECTOR = new DriftDetector<List>() {
      public Set supportedTypes() {
         return Sets.newHashSet(new Field.Type[]{Type.LIST_MAP});
      }

      protected String getContextPrefix() {
         return super.getContextPrefix() + ":order";
      }

      protected List getValue(Field field) {
         ArrayList names;
         switch (field.getType()) {
            case LIST_MAP:
               names = new ArrayList(field.getValueAsMap().keySet());
               break;
            default:
               names = null;
         }

         return names;
      }

      protected String composeAlert(String fieldPath, List stored, List inRecord) {
         return Utils.format("The order of fields in field path '{}' changed from '{}' to '{}'.", new Object[]{fieldPath, stored, inRecord});
      }
   };
   private static final DriftDetector TYPE_DRIFT_DETECTOR = new DriftDetector<Field.Type>() {
      public Set supportedTypes() {
         return null;
      }

      protected String getContextPrefix() {
         return super.getContextPrefix() + ":type";
      }

      protected Field.Type getValue(Field field) {
         return field.getType();
      }

      protected String composeAlert(String fieldPath, Field.Type stored, Field.Type inRecord) {
         return Utils.format("The data type for the '{}' field changed from '{}' to '{}'.", new Object[]{fieldPath, stored, inRecord});
      }
   };

   private DriftRuleEL() {
   }

   @ElFunction(
      prefix = "drift",
      name = "size",
      description = "Triggers an alert if the number of entries in the specified LIST, MAP or LIST_MAP field changes"
   )
   public static boolean size(@ElParam("fieldPath") String fieldPath, @ElParam("ignoreWhenMissing") boolean ignoreWhenMissing) {
      return SIZE_DRIFT_DETECTOR.detect(fieldPath, ignoreWhenMissing);
   }

   @ElFunction(
      prefix = "drift",
      name = "names",
      description = "Triggers an alert if the keys of the entries in the specified MAP or LIST_MAP field changes"
   )
   public static boolean names(@ElParam("fieldPath") String fieldPath, @ElParam("ignoreWhenMissing") boolean ignoreWhenMissing) {
      return NAME_DRIFT_DETECTOR.detect(fieldPath, ignoreWhenMissing);
   }

   @ElFunction(
      prefix = "drift",
      name = "order",
      description = "Triggers an alert if the order of the entries in the specified LIST_MAP field changes"
   )
   public static boolean order(@ElParam("fieldPath") String fieldPath, @ElParam("ignoreWhenMissing") boolean ignoreWhenMissing) {
      return ORDER_DRIFT_DETECTOR.detect(fieldPath, ignoreWhenMissing);
   }

   @ElFunction(
      prefix = "drift",
      name = "type",
      description = "Triggers an alert if the type of the specified field changes"
   )
   public static boolean type(@ElParam("fieldPath") String fieldPath, @ElParam("ignoreWhenMissing") boolean ignoreWhenMissing) {
      return TYPE_DRIFT_DETECTOR.detect(fieldPath, ignoreWhenMissing);
   }

   abstract static class DriftDetector<T> {
      @VisibleForTesting
      Record getRecord() {
         return RecordEL.getRecordInContext();
      }

      @VisibleForTesting
      Map getContext() {
         return (Map)ELEval.getVariablesInScope().getContextVariable("PIPELINE");
      }

      public abstract Set supportedTypes();

      public boolean detect(String fieldPath, boolean ignoreWhenMissing) {
         boolean drifted = false;
         T valueInRecord = null;
         boolean missing = false;
         Field field = this.getRecord().get(fieldPath);
         if (field != null) {
            if (this.supportedTypes() != null && !this.supportedTypes().contains(field.getType())) {
               AlertInfoEL.setInfo(this.composeTypeAlert(fieldPath, field.getType(), this.supportedTypes()));
               return drifted;
            }

            if (field.getValue() != null) {
               valueInRecord = this.getValue(field);
            } else {
               missing = true;
            }
         } else {
            missing = true;
         }

         String key = this.getContextPrefix() + ":" + fieldPath;
         Map<String, T> pipelineContext = this.getContext();
         boolean stored = pipelineContext.containsKey(key);
         T storedValue = pipelineContext.get(key);
         if (missing) {
            if (!ignoreWhenMissing) {
               drifted = stored && storedValue != null;
            }
         } else if (stored) {
            drifted = storedValue == null && valueInRecord != null || !storedValue.equals(valueInRecord);
         }

         if (drifted) {
            pipelineContext.put(key, valueInRecord);
            AlertInfoEL.setInfo(this.composeAlert(fieldPath, storedValue, valueInRecord));
         }

         if (!stored) {
            if (ignoreWhenMissing) {
               if (!missing) {
                  pipelineContext.put(key, valueInRecord);
               }
            } else {
               pipelineContext.put(key, valueInRecord);
            }
         }

         return drifted;
      }

      protected String getContextPrefix() {
         return (String)this.getContext().get("RULE_ID");
      }

      protected abstract T getValue(Field var1);

      protected abstract String composeAlert(String var1, T var2, T var3);

      String composeTypeAlert(String fieldPath, Field.Type givenType, Set supportedTypes) {
         return Utils.format("Field {} have unsupported type of {}. Supported types are {}", new Object[]{fieldPath, givenType.toString(), StringUtils.join(supportedTypes, ",")});
      }
   }
}
