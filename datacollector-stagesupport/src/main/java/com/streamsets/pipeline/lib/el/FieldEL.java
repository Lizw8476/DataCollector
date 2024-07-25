package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.EnumSet;

public class FieldEL {
   public static final String FIELD_EL_PREFIX = "f";
   private static final String FIELD_PATH_CONTEXT_VAR = "fieldPath";
   private static final String FIELD_CONTEXT_VAR = "field";
   private static final String FIELD_NAME_VAR = "name";
   private static final String PARENT_FIELD_PATH_CONTEXT_VAR = "parentFieldPath";
   private static final String PARENT_FIELD_CONTEXT_VAR = "parentField";
   private static final String INDEX_WITHIN_PARENT_CONTEXT_VAR = "indexWithinParent";

   public static String getFieldPathInContext() {
      return (String)ELEval.getVariablesInScope().getContextVariable("fieldPath");
   }

   public static String getFieldNameInContext() {
      return (String)ELEval.getVariablesInScope().getContextVariable("name");
   }

   public static Field getFieldInContext() {
      return (Field)ELEval.getVariablesInScope().getContextVariable("field");
   }

   public static String getParentFieldPathInContext() {
      return (String)ELEval.getVariablesInScope().getContextVariable("parentFieldPath");
   }

   public static Field getParentFieldInContext() {
      return (Field)ELEval.getVariablesInScope().getContextVariable("parentField");
   }

   public static int getIndexWithinParentInContext() {
      Object val = ELEval.getVariablesInScope().getContextVariable("indexWithinParent");
      return val == null ? -1 : (Integer)val;
   }

   @ElFunction(
      prefix = "f",
      name = "type",
      description = "Returns the type of the field in context"
   )
   public static Field.Type getType() {
      return getFieldInContext().getType();
   }

   @ElFunction(
      prefix = "f",
      name = "path",
      description = "Returns the value of the path to the field in context, with respect to its containing record"
   )
   public static String getPath() {
      return getFieldPathInContext();
   }

   @ElFunction(
      prefix = "f",
      name = "name",
      description = "Returns the value of the field name (last portion of path) to the field in context, with respect to its containing record"
   )
   public static String getName() {
      return getFieldNameInContext();
   }

   @ElFunction(
      prefix = "f",
      name = "value",
      description = "Returns the value of the field in context"
   )
   public static Object getValue() {
      return getFieldInContext().getValue();
   }

   @ElFunction(
      prefix = "f",
      name = "attribute",
      description = "Returns the specified attribute value of the field in context"
   )
   public static String getAttribute(@ElParam("attrName") String attrName) {
      return getFieldInContext().getAttribute(attrName);
   }

   @ElFunction(
      prefix = "f",
      name = "index",
      description = "Returns the index of the current field within a parent LIST, or -1 if not applicable"
   )
   public static int getIndex() {
      return getIndexWithinParentInContext();
   }

   @ElFunction(
      prefix = "f",
      name = "parentPath",
      description = "Returns the path to the parent field, if available"
   )
   public static String getParentPath() {
      return getParentFieldPathInContext();
   }

   @ElFunction(
      prefix = "f",
      name = "parent",
      description = "Returns the parent field, if available"
   )
   public static Field getParentField() {
      return getParentFieldInContext();
   }

   private static Field getSiblingWithName(Field parentField, String siblingName) {
      if (parentField == null) {
         return null;
      } else {
         return !EnumSet.of(Type.MAP, Type.LIST_MAP).contains(parentField.getType()) ? null : (Field)parentField.getValueAsMap().get(siblingName);
      }
   }

   @ElFunction(
      prefix = "f",
      name = "getSiblingWithName",
      description = "Returns the sibling field with the given name, if it exists"
   )
   public static Field getSiblingWithName(@ElParam("siblingName") String siblingName) {
      return getSiblingWithName(getParentFieldInContext(), siblingName);
   }

   @ElFunction(
      prefix = "f",
      name = "hasSiblingWithName",
      description = "Returns true if a sibling field exists with the given name"
   )
   public static boolean hasSiblingWithName(@ElParam("siblingName") String siblingName) {
      return getSiblingWithName(getParentFieldInContext(), siblingName) != null;
   }

   @ElFunction(
      prefix = "f",
      name = "hasSiblingWithValue",
      description = "Returns true if a sibling field exists with the given name and value"
   )
   public static boolean hasSiblingWithValue(@ElParam("siblingName") String siblingName, @ElParam("value") Object value) {
      Field siblingWithName = getSiblingWithName(getParentFieldInContext(), siblingName);
      if (siblingWithName == null) {
         return false;
      } else {
         Object siblingFieldValue = siblingWithName.getValue();
         return siblingFieldValue != null && siblingFieldValue.equals(value);
      }
   }

   public static void setFieldInContext(ELVars variables, String fieldPath, String fieldName, Field field) {
      setFieldInContext(variables, fieldPath, fieldName, field, null, null, -1);
   }

   public static void setFieldInContext(ELVars variables, String fieldPath, String fieldName, Field field, String parentFieldPath, Field parentField, int indexWithinParent) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("fieldPath", fieldPath);
      variables.addContextVariable("name", fieldName);
      variables.addContextVariable("field", field);
      variables.addContextVariable("parentFieldPath", parentFieldPath);
      variables.addContextVariable("parentField", parentField);
      variables.addContextVariable("indexWithinParent", indexWithinParent);
   }
}
